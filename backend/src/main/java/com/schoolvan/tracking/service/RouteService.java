package com.schoolvan.tracking.service;

import com.schoolvan.tracking.dto.RouteDtos.*;
import com.schoolvan.tracking.entity.*;
import com.schoolvan.tracking.entity.Enums.*;
import com.schoolvan.tracking.exception.ApiException;
import com.schoolvan.tracking.repository.*;
import com.schoolvan.tracking.service.GoogleMapsService.OptimizationOutcome;
import com.schoolvan.tracking.service.GoogleMapsService.OptimizedLeg;
import com.schoolvan.tracking.service.GoogleMapsService.WaypointInput;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RouteService {

    private final RouteRepository routeRepository;
    private final RouteStopRepository stopRepository;
    private final StudentRepository studentRepository;
    private final StudentRouteRepository studentRouteRepository;
    private final VanRepository vanRepository;
    private final DriverRepository driverRepository;
    private final UserRepository userRepository;
    private final GoogleMapsService googleMapsService;
    private final NotificationService notificationService;
    private final AuditService auditService;

    public RouteService(
            RouteRepository routeRepository,
            RouteStopRepository stopRepository,
            StudentRepository studentRepository,
            StudentRouteRepository studentRouteRepository,
            VanRepository vanRepository,
            DriverRepository driverRepository,
            UserRepository userRepository,
            GoogleMapsService googleMapsService,
            NotificationService notificationService,
            AuditService auditService
    ) {
        this.routeRepository = routeRepository;
        this.stopRepository = stopRepository;
        this.studentRepository = studentRepository;
        this.studentRouteRepository = studentRouteRepository;
        this.vanRepository = vanRepository;
        this.driverRepository = driverRepository;
        this.userRepository = userRepository;
        this.googleMapsService = googleMapsService;
        this.notificationService = notificationService;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public List<RouteResponse> listRoutes() {
        return routeRepository.findAllWithAssignments().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public RouteResponse getRoute(Long routeId) {
        Route r = routeRepository.findById(routeId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Route not found"));
        return toResponse(r);
    }

    @Transactional
    public RouteResponse createRoute(CreateRouteRequest req, Long adminUserId, String ip) {
        String code = req.routeCode().trim().toUpperCase();
        if (routeRepository.existsByRouteCodeIgnoreCase(code)) {
            throw new ApiException(HttpStatus.CONFLICT, "Route code already exists.");
        }
        Route r = new Route();
        r.setRouteCode(code);
        r.setName(req.name().trim());
        r.setRouteType(req.routeType());
        r.setOriginLabel(req.originLabel().trim());
        r.setOriginAddress(req.originAddress().trim());
        r.setOriginLat(req.originLat());
        r.setOriginLng(req.originLng());
        r.setDestinationLabel(req.destinationLabel().trim());
        r.setDestinationAddress(req.destinationAddress().trim());
        r.setDestinationLat(req.destinationLat());
        r.setDestinationLng(req.destinationLng());
        r.setScheduledStartTime(req.scheduledStartTime());
        r.setApprovalStatus(ApprovalStatus.DRAFT);
        r.setActive(true);

        if ((r.getOriginLat() == null || r.getOriginLng() == null) && googleMapsService.isConfigured()) {
            try {
                GeocodeResult geo = googleMapsService.geocodeAddress(r.getOriginAddress());
                r.setOriginLat(geo.latitude());
                r.setOriginLng(geo.longitude());
            } catch (Exception ignored) {}
        }
        if ((r.getDestinationLat() == null || r.getDestinationLng() == null) && googleMapsService.isConfigured()) {
            try {
                GeocodeResult geo = googleMapsService.geocodeAddress(r.getDestinationAddress());
                r.setDestinationLat(geo.latitude());
                r.setDestinationLng(geo.longitude());
            } catch (Exception ignored) {}
        }

        r = routeRepository.save(r);
        auditService.record(adminUserId, "ROUTE_CREATED", "ROUTE", r.getId(),
                "Created route " + r.getRouteCode() + " - " + r.getName(), ip);
        return toResponse(r);
    }

    @Transactional
    public RouteResponse addStop(Long routeId, RouteStopRequest req, Long adminUserId, String ip) {
        Route r = routeRepository.findById(routeId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Route not found"));
        RouteStop stop = new RouteStop();
        stop.setRoute(r);
        stop.setStopOrder(req.stopOrder());
        stop.setStopName(req.stopName().trim());
        stop.setStopType(req.stopType());
        stop.setAddress(req.address().trim());
        stop.setLatitude(req.latitude());
        stop.setLongitude(req.longitude());
        stop.setPlannedArrivalTime(req.plannedArrivalTime());
        stop.setGeofenceRadiusMeters(req.geofenceRadiusMeters() == null ? 100 : Math.max(20, req.geofenceRadiusMeters()));
        stopRepository.save(stop);
        auditService.record(adminUserId, "ROUTE_STOP_ADDED", "ROUTE", r.getId(),
                "Added stop " + stop.getStopName() + " to route " + r.getRouteCode(), ip);
        return toResponse(r);
    }

    @Transactional
    public RouteResponse deleteStop(Long routeId, Long stopId, Long adminUserId, String ip) {
        Route r = routeRepository.findById(routeId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Route not found"));
        RouteStop stop = stopRepository.findById(stopId)
                .filter(s -> s.getRoute().getId().equals(routeId))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Stop not found on this route"));
        stopRepository.delete(stop);
        auditService.record(adminUserId, "ROUTE_STOP_DELETED", "ROUTE", r.getId(),
                "Removed stop " + stop.getStopName() + " from route " + r.getRouteCode(), ip);
        return toResponse(r);
    }

    @Transactional
    public RouteResponse assignStudents(Long routeId, AssignStudentsRequest req, Long adminUserId, String ip) {
        Route r = routeRepository.findById(routeId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Route not found"));
        RouteType direction = req.direction() == null ? r.getRouteType() : req.direction();
        User admin = userRepository.findById(adminUserId).orElse(null);

        long existingCount = studentRouteRepository.countByRouteIdAndActiveTrue(routeId);
        List<Long> newIds = req.studentIds().stream().distinct().toList();
        if (r.getVan() != null && existingCount + newIds.size() > r.getVan().getCapacity()) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Assigning these students exceeds the assigned van capacity (" + r.getVan().getCapacity() + ").");
        }

        for (Long studentId : newIds) {
            Student s = studentRepository.findById(studentId)
                    .filter(Student::isActive)
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Active student not found: " + studentId));
            StudentRoute sr = studentRouteRepository.findByStudentIdAndRouteIdAndDirection(studentId, routeId, direction)
                    .orElseGet(StudentRoute::new);
            sr.setStudent(s);
            sr.setRoute(r);
            sr.setDirection(direction);
            sr.setActive(true);
            sr.setAssignedByAdmin(admin);
            studentRouteRepository.save(sr);
        }

        auditService.record(admin, "ROUTE_STUDENTS_ASSIGNED", "ROUTE", r.getId(),
                "Assigned " + newIds.size() + " student(s) to route " + r.getRouteCode(), ip);
        return toResponse(r);
    }

    @Transactional
    public RouteResponse optimizeRoute(OptimizeRouteRequest req, Long adminUserId, String ip) {
        if (req.routeId() == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "routeId is required for route optimization.");
        }
        Route r = routeRepository.findById(req.routeId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Route not found"));

        if (r.getOriginLat() == null || r.getOriginLng() == null || r.getDestinationLat() == null || r.getDestinationLng() == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Origin and destination coordinates are required before optimizing. Set them manually or configure GOOGLE_MAPS_SERVER_API_KEY to geocode.");
        }

        List<StudentRoute> assignments = studentRouteRepository.findActiveByRouteId(r.getId());
        if (req.studentIds() != null && !req.studentIds().isEmpty()) {
            Set<Long> filter = new HashSet<>(req.studentIds());
            assignments = assignments.stream().filter(sr -> filter.contains(sr.getStudent().getId())).toList();
        }
        if (assignments.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Assign at least one student with coordinates before optimizing.");
        }

        List<WaypointInput> waypoints = new ArrayList<>();
        Map<Long, StudentRoute> assignmentByStudent = new HashMap<>();
        for (StudentRoute sr : assignments) {
            Student s = sr.getStudent();
            if (s.getPickupLat() == null || s.getPickupLng() == null) {
                if (googleMapsService.isConfigured()) {
                    GeocodeResult geo = googleMapsService.geocodeAddress(s.getPickupAddress());
                    s.setPickupLat(geo.latitude());
                    s.setPickupLng(geo.longitude());
                    s.setGeocodeStatus(GeocodeStatus.GEOCODED);
                    studentRepository.save(s);
                } else {
                    throw new ApiException(HttpStatus.BAD_REQUEST,
                            "Student " + s.getStudentCode() + " (" + s.getFullName() + ") is missing pickup latitude/longitude. Enter coordinates or configure GOOGLE_MAPS_SERVER_API_KEY.");
                }
            }
            waypoints.add(new WaypointInput(
                    s.getId(), s.getFullName() + " Stop", s.getPickupAddress(),
                    s.getPickupLat().doubleValue(), s.getPickupLng().doubleValue()
            ));
            assignmentByStudent.put(s.getId(), sr);
        }

        OptimizationOutcome outcome = googleMapsService.optimizeWaypoints(
                r.getOriginLat().doubleValue(), r.getOriginLng().doubleValue(),
                r.getDestinationLat().doubleValue(), r.getDestinationLng().doubleValue(),
                waypoints, req.trafficAware()
        );

        // Detach student stop pointers before rebuilding stops so FK ON DELETE SET NULL stays clean
        for (StudentRoute sr : studentRouteRepository.findActiveByRouteId(r.getId())) {
            sr.setPickupStop(null);
            studentRouteRepository.save(sr);
        }
        stopRepository.deleteByRouteId(r.getId());
        stopRepository.flush();

        int order = 1;
        RouteStop origin = new RouteStop();
        origin.setRoute(r);
        origin.setStopOrder(order++);
        origin.setStopName(r.getOriginLabel());
        origin.setStopType(StopType.ORIGIN);
        origin.setAddress(r.getOriginAddress());
        origin.setLatitude(r.getOriginLat());
        origin.setLongitude(r.getOriginLng());
        origin.setDistanceFromPrevMeters(0);
        origin.setDurationFromPrevSeconds(0);
        stopRepository.save(origin);

        for (OptimizedLeg leg : outcome.orderedLegs()) {
            RouteStop stop = new RouteStop();
            stop.setRoute(r);
            stop.setStopOrder(order++);
            stop.setStopName(leg.waypoint().label());
            stop.setStopType(r.getRouteType() == RouteType.AFTERNOON_DROPOFF ? StopType.DROPOFF : StopType.PICKUP);
            stop.setAddress(leg.waypoint().address());
            stop.setLatitude(BigDecimal.valueOf(leg.waypoint().lat()));
            stop.setLongitude(BigDecimal.valueOf(leg.waypoint().lng()));
            stop.setDistanceFromPrevMeters(leg.distanceMeters());
            stop.setDurationFromPrevSeconds(leg.durationSeconds());
            stop = stopRepository.save(stop);

            StudentRoute sr = assignmentByStudent.get(leg.waypoint().key());
            if (sr != null) {
                sr.setPickupStop(stop);
                studentRouteRepository.save(sr);
            }
        }

        RouteStop school = new RouteStop();
        school.setRoute(r);
        school.setStopOrder(order);
        school.setStopName(r.getDestinationLabel());
        school.setStopType(StopType.SCHOOL);
        school.setAddress(r.getDestinationAddress());
        school.setLatitude(r.getDestinationLat());
        school.setLongitude(r.getDestinationLng());
        school.setDistanceFromPrevMeters(outcome.finalLegDistanceMeters());
        school.setDurationFromPrevSeconds(outcome.finalLegDurationSeconds());
        stopRepository.save(school);

        r.setTotalDistanceMeters(outcome.totalDistanceMeters());
        r.setEstimatedDurationSeconds(outcome.totalDurationSeconds());
        r.setEncodedPolyline(outcome.encodedPolyline());
        r.setTrafficAware(outcome.trafficAware());
        r.setOptimizedAt(Instant.now());
        r.setOptimizationNotes(outcome.notes());
        r.setApprovalStatus(ApprovalStatus.OPTIMIZED_PENDING_APPROVAL);
        routeRepository.save(r);

        auditService.record(adminUserId, "ROUTE_OPTIMIZED", "ROUTE", r.getId(),
                "Optimized route " + r.getRouteCode() + " (" + outcome.source() + ", "
                        + outcome.totalDistanceMeters() + "m, " + outcome.totalDurationSeconds() + "s)", ip);
        return toResponse(r);
    }

    @Transactional
    public RouteResponse approveRoute(Long routeId, Long adminUserId, String ip) {
        Route r = routeRepository.findById(routeId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Route not found"));
        if (stopRepository.findByRouteIdOrderByStopOrderAsc(routeId).isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Route must contain stops before approval.");
        }
        User admin = userRepository.findById(adminUserId).orElse(null);
        r.setApprovalStatus(ApprovalStatus.APPROVED);
        r.setApprovedByAdmin(admin);
        r.setApprovedAt(Instant.now());
        routeRepository.save(r);
        auditService.record(admin, "ROUTE_APPROVED", "ROUTE", r.getId(),
                "Approved route " + r.getRouteCode(), ip);
        return toResponse(r);
    }

    @Transactional
    public RouteResponse assignResources(Long routeId, AssignRouteResourcesRequest req, Long adminUserId, String ip) {
        Route r = routeRepository.findById(routeId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Route not found"));
        Van van = vanRepository.findById(req.vanId())
                .filter(Van::isActive)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Active van not found"));
        Driver driver = driverRepository.findById(req.driverId())
                .filter(Driver::isActive)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Active driver not found"));

        long assignedStudents = studentRouteRepository.countByRouteIdAndActiveTrue(routeId);
        if (assignedStudents > van.getCapacity()) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Selected van capacity (" + van.getCapacity() + ") is smaller than assigned students (" + assignedStudents + ").");
        }
        r.setVan(van);
        r.setDriver(driver);
        routeRepository.save(r);
        auditService.record(adminUserId, "ROUTE_ASSIGNED", "ROUTE", r.getId(),
                "Assigned van " + van.getRegistrationNumber() + " and driver " + driver.getUser().getFullName() + " to " + r.getRouteCode(), ip);
        return toResponse(r);
    }

    @Transactional
    public void sendDelayAlert(Long routeId, String message, Long adminUserId, String ip) {
        Route r = routeRepository.findById(routeId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Route not found"));
        for (StudentRoute sr : studentRouteRepository.findActiveByRouteId(routeId)) {
            notificationService.notifyParentsOfStudent(
                    sr.getStudent(), null, NotificationType.ROUTE_DELAY_OR_CHANGE,
                    "Route Update: " + r.getName(), message, null
            );
        }
        auditService.record(adminUserId, "ROUTE_DELAY_ALERT", "ROUTE", r.getId(),
                "Broadcast route alert on " + r.getRouteCode(), ip);
    }

    public RouteResponse toResponse(Route r) {
        List<StudentRoute> activeAssignments = studentRouteRepository.findActiveByRouteId(r.getId());
        Map<Long, List<String>> studentsByStop = new HashMap<>();
        for (StudentRoute sr : activeAssignments) {
            if (sr.getPickupStop() != null) {
                String label = sr.getStudent().getFullName() + " (" + sr.getStudent().getStudentCode() + ")";
                studentsByStop.computeIfAbsent(sr.getPickupStop().getId(), k -> new ArrayList<>()).add(label);
            }
        }

        List<RouteStopResponse> stops = stopRepository.findByRouteIdOrderByStopOrderAsc(r.getId()).stream()
                .map(s -> new RouteStopResponse(
                        s.getId(), s.getStopOrder(), s.getStopName(), s.getStopType(), s.getAddress(),
                        s.getLatitude(), s.getLongitude(), s.getDistanceFromPrevMeters(),
                        s.getDurationFromPrevSeconds(), s.getPlannedArrivalTime(), s.getGeofenceRadiusMeters(),
                        studentsByStop.getOrDefault(s.getId(), List.of())
                )).toList();

        List<RouteStudentBrief> students = activeAssignments.stream()
                .map(sr -> new RouteStudentBrief(
                        sr.getId(), sr.getStudent().getId(), sr.getStudent().getStudentCode(),
                        sr.getStudent().getFullName(), sr.getStudent().getClassName(), sr.getStudent().getSection(),
                        sr.getStudent().getPickupAddress(), sr.getStudent().getPickupLat(), sr.getStudent().getPickupLng(),
                        sr.getPickupStop() == null ? null : sr.getPickupStop().getId(),
                        sr.getPickupStop() == null ? null : sr.getPickupStop().getStopName()
                )).toList();

        return new RouteResponse(
                r.getId(), r.getRouteCode(), r.getName(), r.getRouteType(),
                r.getOriginLabel(), r.getOriginAddress(), r.getOriginLat(), r.getOriginLng(),
                r.getDestinationLabel(), r.getDestinationAddress(), r.getDestinationLat(), r.getDestinationLng(),
                r.getVan() == null ? null : r.getVan().getId(),
                r.getVan() == null ? null : r.getVan().getRegistrationNumber(),
                r.getVan() == null ? null : r.getVan().getCapacity(),
                r.getDriver() == null ? null : r.getDriver().getId(),
                r.getDriver() == null ? null : r.getDriver().getUser().getFullName(),
                r.getApprovalStatus(), r.getTotalDistanceMeters(), r.getEstimatedDurationSeconds(),
                r.getEncodedPolyline(), r.isTrafficAware(), r.getOptimizedAt(), r.getOptimizationNotes(),
                r.getApprovedAt(), r.getScheduledStartTime(), r.isActive(), stops, students
        );
    }
}
