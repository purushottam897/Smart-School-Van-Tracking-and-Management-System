package com.schoolvan.tracking.service;

import com.schoolvan.tracking.config.AppProperties;
import com.schoolvan.tracking.dto.OperationsDtos.*;
import com.schoolvan.tracking.entity.*;
import com.schoolvan.tracking.entity.Enums.*;
import com.schoolvan.tracking.exception.ApiException;
import com.schoolvan.tracking.repository.*;
import com.schoolvan.tracking.service.GoogleMapsService.EtaEstimate;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RideService {

    public static final String ETA_DISCLAIMER =
            "ETA is an estimate and may change due to traffic, signals, or route delays.";

    private final DriverRepository driverRepository;
    private final VanRepository vanRepository;
    private final RouteRepository routeRepository;
    private final RouteStopRepository stopRepository;
    private final StudentRouteRepository studentRouteRepository;
    private final AttendanceRepository attendanceRepository;
    private final RideRepository rideRepository;
    private final RideLocationRepository rideLocationRepository;
    private final RideEtaRepository rideEtaRepository;
    private final ParentStudentRepository parentStudentRepository;
    private final RouteService routeService;
    private final GoogleMapsService googleMapsService;
    private final NotificationService notificationService;
    private final SimpMessagingTemplate messagingTemplate;
    private final AppProperties properties;

    public RideService(
            DriverRepository driverRepository,
            VanRepository vanRepository,
            RouteRepository routeRepository,
            RouteStopRepository stopRepository,
            StudentRouteRepository studentRouteRepository,
            AttendanceRepository attendanceRepository,
            RideRepository rideRepository,
            RideLocationRepository rideLocationRepository,
            RideEtaRepository rideEtaRepository,
            ParentStudentRepository parentStudentRepository,
            RouteService routeService,
            GoogleMapsService googleMapsService,
            NotificationService notificationService,
            SimpMessagingTemplate messagingTemplate,
            AppProperties properties
    ) {
        this.driverRepository = driverRepository;
        this.vanRepository = vanRepository;
        this.routeRepository = routeRepository;
        this.stopRepository = stopRepository;
        this.studentRouteRepository = studentRouteRepository;
        this.attendanceRepository = attendanceRepository;
        this.rideRepository = rideRepository;
        this.rideLocationRepository = rideLocationRepository;
        this.rideEtaRepository = rideEtaRepository;
        this.parentStudentRepository = parentStudentRepository;
        this.routeService = routeService;
        this.googleMapsService = googleMapsService;
        this.notificationService = notificationService;
        this.messagingTemplate = messagingTemplate;
        this.properties = properties;
    }

    @Transactional(readOnly = true)
    public DriverDashboardResponse getDriverDashboard(Long userId) {
        Driver driver = requireDriver(userId);
        Van assignedVan = vanRepository.findByAssignedDriverId(driver.getId()).orElse(null);
        List<Route> assignedRoutes = routeRepository.findByDriverIdAndActiveTrue(driver.getId());
        Route primaryRoute = assignedRoutes.stream()
                .filter(r -> r.getApprovalStatus() == ApprovalStatus.APPROVED)
                .findFirst()
                .orElse(assignedRoutes.isEmpty() ? null : assignedRoutes.get(0));

        Ride activeRide = rideRepository.findFirstByDriverIdAndStatusOrderByStartedAtDesc(driver.getId(), RideStatus.ACTIVE)
                .orElse(null);
        List<StopEtaDto> activeEtas = activeRide == null ? List.of()
                : rideEtaRepository.findByRideIdWithStop(activeRide.getId()).stream().map(this::toEtaDto).toList();

        List<DriverStudentItem> students = primaryRoute == null ? List.of() : getDriverStudentsForRoute(primaryRoute.getId());
        return new DriverDashboardResponse(
                driver.getId(),
                driver.getUser().getFullName(),
                driver.getUser().getEmail(),
                driver.getUser().getMobileNumber(),
                driver.getExperienceYears(),
                driver.getAverageRating(),
                driver.getRatingCount(),
                driver.isPublicContactApproved(),
                assignedVan != null ? assignedVan.getRegistrationNumber()
                        : (primaryRoute != null && primaryRoute.getVan() != null ? primaryRoute.getVan().getRegistrationNumber() : null),
                assignedVan != null ? assignedVan.getModel()
                        : (primaryRoute != null && primaryRoute.getVan() != null ? primaryRoute.getVan().getModel() : null),
                assignedVan != null ? assignedVan.getCapacity()
                        : (primaryRoute != null && primaryRoute.getVan() != null ? primaryRoute.getVan().getCapacity() : null),
                primaryRoute == null ? null : routeService.toResponse(primaryRoute),
                activeRide == null ? null : toSummary(activeRide),
                activeEtas,
                ETA_DISCLAIMER,
                students
        );
    }

    @Transactional(readOnly = true)
    public List<RideSummaryDto> getDriverRides(Long userId) {
        Driver driver = requireDriver(userId);
        return rideRepository.findByDriverIdOrderByCreatedAtDesc(driver.getId()).stream()
                .map(this::toSummary).toList();
    }

    @Transactional(readOnly = true)
    public List<DriverStudentItem> getDriverStudents(Long userId) {
        Driver driver = requireDriver(userId);
        Route route = routeRepository.findByDriverIdAndActiveTrue(driver.getId()).stream()
                .findFirst().orElse(null);
        return route == null ? List.of() : getDriverStudentsForRoute(route.getId());
    }

    @Transactional
    public RideSummaryDto startRide(Long userId, StartRideRequest req) {
        Driver driver = requireDriver(userId);
        if (!driver.isActive()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Driver account is deactivated.");
        }

        if (rideRepository.findFirstByDriverIdAndStatusOrderByStartedAtDesc(driver.getId(), RideStatus.ACTIVE).isPresent()) {
            throw new ApiException(HttpStatus.CONFLICT, "You already have an ACTIVE ride. End it before starting another.");
        }

        Route route;
        if (req != null && req.routeId() != null) {
            route = routeRepository.findById(req.routeId())
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Route not found"));
            if (route.getDriver() == null || !route.getDriver().getId().equals(driver.getId())) {
                throw new ApiException(HttpStatus.FORBIDDEN, "You are not assigned to this route.");
            }
        } else {
            route = routeRepository.findByDriverIdAndActiveTrue(driver.getId()).stream()
                    .filter(r -> r.getApprovalStatus() == ApprovalStatus.APPROVED)
                    .findFirst()
                    .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST,
                            "No approved route is assigned to you. Contact the school admin."));
        }
        if (route.getApprovalStatus() != ApprovalStatus.APPROVED) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Route must be approved by Admin before starting a ride.");
        }

        Van van = route.getVan() != null ? route.getVan()
                : vanRepository.findByAssignedDriverId(driver.getId()).orElse(null);
        if (van == null || !van.isActive()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "No active van is assigned to you or this route.");
        }

        Ride ride = new Ride();
        ride.setRoute(route);
        ride.setVan(van);
        ride.setDriver(driver);
        ride.setRideDate(LocalDate.now());
        ride.setDirection(req != null && req.direction() != null ? req.direction()
                : (route.getRouteType() == RouteType.AFTERNOON_DROPOFF ? RideDirection.AFTERNOON_DROPOFF : RideDirection.MORNING_PICKUP));
        ride.setStatus(RideStatus.ACTIVE);
        ride.setStartedAt(Instant.now());
        ride.setCurrentStopOrder(1);
        ride.setNotes(req == null ? null : req.notes());
        ride = rideRepository.save(ride);

        // Notify linked parents
        for (StudentRoute sr : studentRouteRepository.findActiveByRouteId(route.getId())) {
            notificationService.notifyParentsOfStudent(
                    sr.getStudent(), ride, NotificationType.RIDE_STARTED,
                    "School Van Started",
                    "Your child's school van (" + van.getRegistrationNumber() + ") has started its journey. Track live location and estimated arrival time in the app.",
                    "start"
            );
        }

        RideSummaryDto summary = toSummary(ride);
        messagingTemplate.convertAndSend("/topic/admin/rides", summary);
        messagingTemplate.convertAndSend("/topic/rides/" + ride.getId(), new LiveTrackingEvent(
                ride.getId(), RideStatus.ACTIVE, null, null, Instant.now(), List.of(), ETA_DISCLAIMER
        ));
        return summary;
    }

    /**
     * Ingests a live GPS ping. Hard-rejects pings for COMPLETED or non-ACTIVE rides on the backend.
     */
    @Transactional
    public LiveTrackingEvent recordLocation(Long userId, LocationUpdateRequest req) {
        Driver driver = requireDriver(userId);
        Ride ride = rideRepository.findByIdWithDetails(req.rideId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Ride not found"));

        if (!ride.getDriver().getId().equals(driver.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You are not the assigned driver for this ride.");
        }
        if (ride.getStatus() != RideStatus.ACTIVE) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "RIDE_NOT_ACTIVE",
                    "Location updates are rejected because this ride is " + ride.getStatus().name() + "."
            );
        }

        Instant recordedAt = req.recordedAt() == null ? Instant.now() : req.recordedAt();
        RideLocation loc = new RideLocation();
        loc.setRide(ride);
        loc.setLatitude(req.latitude());
        loc.setLongitude(req.longitude());
        loc.setSpeedMps(req.speedMps());
        loc.setHeadingDeg(req.headingDeg());
        loc.setAccuracyMeters(req.accuracyMeters());
        loc.setRecordedAt(recordedAt);
        rideLocationRepository.save(loc);

        ride.setLastLatitude(req.latitude());
        ride.setLastLongitude(req.longitude());
        ride.setLastLocationAt(recordedAt);

        List<RouteStop> stops = stopRepository.findByRouteIdOrderByStopOrderAsc(ride.getRoute().getId());
        List<StudentRoute> routeStudents = studentRouteRepository.findActiveByRouteId(ride.getRoute().getId());
        Map<Long, List<Student>> studentsByStop = new HashMap<>();
        for (StudentRoute sr : routeStudents) {
            if (sr.getPickupStop() != null) {
                studentsByStop.computeIfAbsent(sr.getPickupStop().getId(), k -> new ArrayList<>()).add(sr.getStudent());
            }
        }

        List<StopEtaDto> etaDtos = new ArrayList<>();
        boolean shouldCallExternal = shouldRefreshGoogleEta(ride.getId());
        double curLat = req.latitude().doubleValue();
        double curLng = req.longitude().doubleValue();

        for (RouteStop stop : stops) {
            RideEta eta = rideEtaRepository.findByRideIdAndRouteStopId(ride.getId(), stop.getId()).orElseGet(() -> {
                RideEta e = new RideEta();
                e.setRide(ride);
                e.setRouteStop(stop);
                return e;
            });

            double distMeters = GoogleMapsService.haversineMeters(
                    curLat, curLng, stop.getLatitude().doubleValue(), stop.getLongitude().doubleValue());

            EtaEstimate est;
            if (shouldCallExternal && stop.getStopType() != StopType.ORIGIN && eta.getStopStatus() != StopStatus.ARRIVED) {
                est = googleMapsService.estimatePointToPoint(
                        curLat, curLng, stop.getLatitude().doubleValue(), stop.getLongitude().doubleValue());
            } else {
                int d = (int) Math.round(distMeters);
                int dur = (int) Math.max(20, Math.round(d / 7.5));
                est = new EtaEstimate(d, dur, null, EtaSource.HAVERSINE_FALLBACK);
            }

            eta.setRemainingDistanceMeters(est.distanceMeters());
            eta.setEstimatedDurationSeconds(est.durationSeconds());
            eta.setEstimatedArrivalAt(Instant.now().plusSeconds(est.durationSeconds()));
            eta.setSource(est.source());
            eta.setTrafficDelaySeconds(est.trafficDelaySeconds());
            eta.setCalculatedAt(Instant.now());

            // Geofence arrival & approaching thresholds
            int minutesAway = (int) Math.ceil(est.durationSeconds() / 60.0);
            List<Student> stopStudents = studentsByStop.getOrDefault(stop.getId(), List.of());
            if (distMeters <= stop.getGeofenceRadiusMeters()) {
                eta.setStopStatus(StopStatus.ARRIVED);
                ride.setCurrentStopOrder(stop.getStopOrder());
                if (stop.getStopType() == StopType.SCHOOL && ride.getSchoolArrivedAt() == null) {
                    ride.setSchoolArrivedAt(Instant.now());
                    for (StudentRoute sr : routeStudents) {
                        notificationService.notifyParentsOfStudent(
                                sr.getStudent(), ride, NotificationType.SCHOOL_ARRIVED,
                                "Van Reached School",
                                "The school van has arrived at " + stop.getStopName() + ".",
                                "school"
                        );
                    }
                } else {
                    for (Student s : stopStudents) {
                        notificationService.notifyParentsOfStudent(
                                s, ride, NotificationType.VAN_ARRIVED_STOP,
                                "Van Arrived at Pickup Point",
                                "Your child's school van has reached the pickup point (" + stop.getStopName() + ").",
                                "arrived-" + stop.getId()
                        );
                    }
                }
            } else if (minutesAway <= 5 && stop.getStopType() != StopType.ORIGIN) {
                eta.setStopStatus(StopStatus.APPROACHING);
                for (Student s : stopStudents) {
                    notificationService.notifyParentsOfStudent(
                            s, ride, NotificationType.VAN_5_MIN_AWAY,
                            "Van Approaching (5 min)",
                            "Your child's van is approaching the pickup location. Estimated arrival: ~" + Math.max(1, minutesAway) + " minute(s).",
                            "5min-" + stop.getId()
                    );
                }
            } else if (minutesAway <= 10 && stop.getStopType() != StopType.ORIGIN) {
                eta.setStopStatus(StopStatus.APPROACHING);
                for (Student s : stopStudents) {
                    notificationService.notifyParentsOfStudent(
                            s, ride, NotificationType.VAN_10_MIN_AWAY,
                            "Van Approaching (10 min)",
                            "Your child's van is approximately " + minutesAway + " minutes away from the pickup point.",
                            "10min-" + stop.getId()
                    );
                }
            }
            rideEtaRepository.save(eta);
            etaDtos.add(toEtaDto(eta));
        }
        rideRepository.save(ride);

        LiveTrackingEvent event = new LiveTrackingEvent(
                ride.getId(), ride.getStatus(), req.latitude(), req.longitude(), recordedAt, etaDtos, ETA_DISCLAIMER
        );
        messagingTemplate.convertAndSend("/topic/rides/" + ride.getId(), event);
        messagingTemplate.convertAndSend("/topic/admin/rides", toSummary(ride));
        return event;
    }

    @Transactional
    public RideSummaryDto endRide(Long userId, EndRideRequest req) {
        Driver driver = requireDriver(userId);
        Ride ride = rideRepository.findByIdWithDetails(req.rideId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Ride not found"));
        if (!ride.getDriver().getId().equals(driver.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You are not the assigned driver for this ride.");
        }
        if (ride.getStatus() != RideStatus.ACTIVE) {
            throw new ApiException(HttpStatus.CONFLICT, "Ride is already " + ride.getStatus().name() + ".");
        }

        ride.setStatus(RideStatus.COMPLETED);
        ride.setEndedAt(Instant.now());
        if (req.notes() != null && !req.notes().isBlank()) {
            ride.setNotes(req.notes().trim());
        }
        ride = rideRepository.save(ride);

        for (StudentRoute sr : studentRouteRepository.findActiveByRouteId(ride.getRoute().getId())) {
            notificationService.notifyParentsOfStudent(
                    sr.getStudent(), ride, NotificationType.RIDE_COMPLETED,
                    "School Van Ride Completed",
                    "Your child's school van ride has been completed. Live tracking has ended; you can now rate the driver.",
                    "completed"
            );
        }

        RideSummaryDto summary = toSummary(ride);
        messagingTemplate.convertAndSend("/topic/rides/" + ride.getId(), new LiveTrackingEvent(
                ride.getId(), RideStatus.COMPLETED, null, null, Instant.now(), List.of(), "Ride completed — live tracking stopped."
        ));
        messagingTemplate.convertAndSend("/topic/admin/rides", summary);
        return summary;
    }

    @Transactional
    public RideSummaryDto markSchoolArrived(Long userId, Long rideId) {
        Driver driver = requireDriver(userId);
        Ride ride = rideRepository.findByIdWithDetails(rideId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Ride not found"));
        if (!ride.getDriver().getId().equals(driver.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Unauthorized");
        }
        if (ride.getStatus() != RideStatus.ACTIVE) {
            throw new ApiException(HttpStatus.CONFLICT, "Ride is not active.");
        }
        ride.setSchoolArrivedAt(Instant.now());
        rideRepository.save(ride);
        for (StudentRoute sr : studentRouteRepository.findActiveByRouteId(ride.getRoute().getId())) {
            notificationService.notifyParentsOfStudent(
                    sr.getStudent(), ride, NotificationType.SCHOOL_ARRIVED,
                    "Van Reached School",
                    "Your child's school van has safely reached " + ride.getRoute().getDestinationLabel() + ".",
                    "school-manual"
            );
        }
        return toSummary(ride);
    }

    @Transactional(readOnly = true)
    public RideSummaryDto getAuthorizedRideSummary(Long userId, Role role, Long rideId) {
        Ride ride = rideRepository.findByIdWithDetails(rideId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Ride not found"));
        if (role == Role.DRIVER && !ride.getDriver().getUser().getId().equals(userId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Access denied");
        }
        if (role == Role.PARENT && !parentStudentRepository.isParentAuthorizedForRoute(userId, ride.getRoute().getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Access denied");
        }
        return toSummary(ride);
    }

    private boolean shouldRefreshGoogleEta(Long rideId) {
        if (!googleMapsService.isConfigured()) return false;
        List<RideEta> existing = rideEtaRepository.findByRideIdWithStop(rideId);
        if (existing.isEmpty()) return true;
        Instant latest = existing.stream().map(RideEta::getCalculatedAt).max(Instant::compareTo).orElse(Instant.EPOCH);
        return Duration.between(latest, Instant.now()).getSeconds() >= Math.max(5, properties.googleMaps().etaThrottleSeconds());
    }

    private List<DriverStudentItem> getDriverStudentsForRoute(Long routeId) {
        LocalDate today = LocalDate.now();
        return studentRouteRepository.findActiveByRouteId(routeId).stream().map(sr -> {
            Student s = sr.getStudent();
            Attendance att = attendanceRepository.findByStudentIdAndAttendanceDate(s.getId(), today).orElse(null);
            return new DriverStudentItem(
                    s.getId(), s.getStudentCode(), s.getFullName(), s.getClassName(), s.getSection(),
                    s.getPickupAddress(), s.getDropoffAddress(),
                    sr.getPickupStop() == null ? null : sr.getPickupStop().getId(),
                    sr.getPickupStop() == null ? null : sr.getPickupStop().getStopName(),
                    att == null ? SchoolAttendanceStatus.UNMARKED : att.getSchoolStatus(),
                    att == null ? PickupStatus.WAITING : att.getPickupStatus()
            );
        }).toList();
    }

    private Driver requireDriver(Long userId) {
        return driverRepository.findByUserId(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.FORBIDDEN, "Driver profile not found for this account."));
    }

    public RideSummaryDto toSummary(Ride r) {
        return new RideSummaryDto(
                r.getId(), r.getRoute().getId(), r.getRoute().getRouteCode(), r.getRoute().getName(),
                r.getVan().getId(), r.getVan().getRegistrationNumber(),
                r.getDriver().getId(), r.getDriver().getUser().getFullName(),
                r.getRideDate(), r.getDirection(), r.getStatus(),
                r.getStartedAt(), r.getEndedAt(), r.getSchoolArrivedAt(),
                r.getLastLatitude(), r.getLastLongitude(), r.getLastLocationAt(),
                r.getCurrentStopOrder(), r.getNotes()
        );
    }

    public StopEtaDto toEtaDto(RideEta e) {
        RouteStop s = e.getRouteStop();
        return new StopEtaDto(
                s.getId(), s.getStopOrder(), s.getStopName(), s.getStopType(),
                s.getLatitude(), s.getLongitude(), e.getRemainingDistanceMeters(),
                e.getEstimatedDurationSeconds(), e.getEstimatedArrivalAt(),
                e.getSource(), e.getTrafficDelaySeconds(), e.getStopStatus(), e.getCalculatedAt()
        );
    }
}
