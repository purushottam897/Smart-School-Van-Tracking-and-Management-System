package com.schoolvan.tracking.service;

import com.schoolvan.tracking.dto.AuthDtos.MessageResponse;
import com.schoolvan.tracking.dto.OperationsDtos.*;
import com.schoolvan.tracking.dto.RouteDtos.RouteStopResponse;
import com.schoolvan.tracking.entity.*;
import com.schoolvan.tracking.entity.Enums.*;
import com.schoolvan.tracking.exception.ApiException;
import com.schoolvan.tracking.repository.*;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ParentService {

    private final ParentRepository parentRepository;
    private final ParentStudentRepository parentStudentRepository;
    private final StudentRepository studentRepository;
    private final StudentRouteRepository studentRouteRepository;
    private final RouteStopRepository stopRepository;
    private final AttendanceRepository attendanceRepository;
    private final RideRepository rideRepository;
    private final RideEtaRepository rideEtaRepository;
    private final NotificationRepository notificationRepository;
    private final AttendanceService attendanceService;
    private final RatingService ratingService;
    private final RideService rideService;

    public ParentService(
            ParentRepository parentRepository,
            ParentStudentRepository parentStudentRepository,
            StudentRepository studentRepository,
            StudentRouteRepository studentRouteRepository,
            RouteStopRepository stopRepository,
            AttendanceRepository attendanceRepository,
            RideRepository rideRepository,
            RideEtaRepository rideEtaRepository,
            NotificationRepository notificationRepository,
            AttendanceService attendanceService,
            RatingService ratingService,
            RideService rideService
    ) {
        this.parentRepository = parentRepository;
        this.parentStudentRepository = parentStudentRepository;
        this.studentRepository = studentRepository;
        this.studentRouteRepository = studentRouteRepository;
        this.stopRepository = stopRepository;
        this.attendanceRepository = attendanceRepository;
        this.rideRepository = rideRepository;
        this.rideEtaRepository = rideEtaRepository;
        this.notificationRepository = notificationRepository;
        this.attendanceService = attendanceService;
        this.ratingService = ratingService;
        this.rideService = rideService;
    }

    @Transactional(readOnly = true)
    public ParentDashboardResponse getDashboard(Long userId) {
        Parent parent = requireParent(userId);
        List<ParentChildSummary> children = getChildren(userId);
        long unread = notificationRepository.countByRecipientUserIdAndReadFalse(userId);
        return new ParentDashboardResponse(
                parent.getId(),
                parent.getUser().getFullName(),
                parent.getUser().getEmail(),
                parent.getUser().getMobileNumber(),
                parent.getAddress(),
                parent.isNotificationsEnabled(),
                parent.getFcmToken() != null && !parent.getFcmToken().isBlank(),
                unread,
                children
        );
    }

    @Transactional(readOnly = true)
    public List<ParentChildSummary> getChildren(Long userId) {
        Parent parent = requireParent(userId);
        LocalDate today = LocalDate.now();
        return parentStudentRepository.findActiveByParentId(parent.getId()).stream().map(link -> {
            Student s = link.getStudent();
            StudentRoute sr = studentRouteRepository.findActiveByStudentId(s.getId()).stream().findFirst().orElse(null);
            Route route = sr == null ? null : sr.getRoute();
            Attendance att = attendanceRepository.findByStudentIdAndAttendanceDate(s.getId(), today).orElse(null);
            Ride activeRide = route == null ? null
                    : rideRepository.findFirstByRouteIdAndStatusOrderByStartedAtDesc(route.getId(), RideStatus.ACTIVE).orElse(null);

            return new ParentChildSummary(
                    s.getId(), s.getStudentCode(), s.getFullName(), s.getClassName(), s.getSection(),
                    s.getPickupAddress(), s.getDropoffAddress(),
                    route == null ? null : route.getId(),
                    route == null ? null : route.getName(),
                    route == null || route.getVan() == null ? null : route.getVan().getRegistrationNumber(),
                    route == null || route.getDriver() == null ? null : route.getDriver().getUser().getFullName(),
                    route == null || route.getDriver() == null ? null : route.getDriver().getAverageRating(),
                    att == null ? SchoolAttendanceStatus.UNMARKED : att.getSchoolStatus(),
                    att == null ? PickupStatus.WAITING : att.getPickupStatus(),
                    activeRide == null ? null : activeRide.getStatus(),
                    activeRide == null ? null : activeRide.getId()
            );
        }).toList();
    }

    @Transactional(readOnly = true)
    public ParentTrackingResponse getChildTracking(Long userId, Long studentId) {
        Student student = requireAuthorizedChild(userId, studentId);
        StudentRoute sr = studentRouteRepository.findActiveByStudentId(studentId).stream().findFirst().orElse(null);
        if (sr == null) {
            return new ParentTrackingResponse(student.getId(), student.getStudentCode(), student.getFullName(),
                    false, null, null, List.of(), null, null, List.of(), null, null,
                    "Student is not yet assigned to a school van route.");
        }

        Route route = sr.getRoute();
        Ride activeRide = rideRepository.findFirstByRouteIdAndStatusOrderByStartedAtDesc(route.getId(), RideStatus.ACTIVE)
                .orElse(null);
        Long childStopId = sr.getPickupStop() == null ? null : sr.getPickupStop().getId();
        String ownChildLabel = student.getFullName() + " (" + student.getStudentCode() + ")";
        List<RouteStopResponse> stops = stopRepository.findByRouteIdOrderByStopOrderAsc(route.getId()).stream()
                .map(s -> new RouteStopResponse(
                        s.getId(), s.getStopOrder(), s.getStopName(), s.getStopType(), s.getAddress(),
                        s.getLatitude(), s.getLongitude(), s.getDistanceFromPrevMeters(),
                        s.getDurationFromPrevSeconds(), s.getPlannedArrivalTime(), s.getGeofenceRadiusMeters(),
                        // Privacy guard: parents see only their own child's assignment, never other children
                        childStopId != null && childStopId.equals(s.getId()) ? List.of(ownChildLabel) : List.of()
                )).toList();
        if (activeRide == null) {
            // Never expose live tracking when no ACTIVE ride exists (e.g. completed rides)
            return new ParentTrackingResponse(
                    student.getId(), student.getStudentCode(), student.getFullName(),
                    false, null, route.getEncodedPolyline(), stops, childStopId, null, List.of(),
                    route.getDriver() == null ? null : route.getDriver().getUser().getFullName(),
                    route.getVan() == null ? null : route.getVan().getRegistrationNumber(),
                    "Live tracking is inactive until the driver starts the ride."
            );
        }

        List<StopEtaDto> allEtas = rideEtaRepository.findByRideIdWithStop(activeRide.getId()).stream()
                .map(rideService::toEtaDto).toList();
        StopEtaDto childEta = allEtas.stream()
                .filter(e -> childStopId != null && childStopId.equals(e.routeStopId()))
                .findFirst().orElse(allEtas.isEmpty() ? null : allEtas.get(allEtas.size() - 1));

        return new ParentTrackingResponse(
                student.getId(), student.getStudentCode(), student.getFullName(),
                true, rideService.toSummary(activeRide), route.getEncodedPolyline(), stops,
                childStopId, childEta, allEtas,
                activeRide.getDriver().getUser().getFullName(),
                activeRide.getVan().getRegistrationNumber(),
                RideService.ETA_DISCLAIMER
        );
    }

    @Transactional(readOnly = true)
    public List<AttendanceResponse> getChildAttendance(Long userId, Long studentId) {
        requireAuthorizedChild(userId, studentId);
        return attendanceService.listByStudent(studentId);
    }

    @Transactional(readOnly = true)
    public List<RideSummaryDto> getChildRides(Long userId, Long studentId) {
        requireAuthorizedChild(userId, studentId);
        StudentRoute sr = studentRouteRepository.findActiveByStudentId(studentId).stream().findFirst().orElse(null);
        if (sr == null) return List.of();
        return rideRepository.findByRouteIdOrderByCreatedAtDesc(sr.getRoute().getId()).stream()
                .map(rideService::toSummary).toList();
    }

    @Transactional(readOnly = true)
    public ParentDriverProfile getChildDriver(Long userId, Long studentId) {
        requireAuthorizedChild(userId, studentId);
        StudentRoute sr = studentRouteRepository.findActiveByStudentId(studentId).stream().findFirst()
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "No route assigned for this student yet."));
        Driver driver = sr.getRoute().getDriver();
        if (driver == null) {
            throw new ApiException(HttpStatus.NOT_FOUND, "No driver is currently assigned to this student's route.");
        }
        Van van = sr.getRoute().getVan();
        boolean showContact = driver.isPublicContactApproved();
        return new ParentDriverProfile(
                driver.getId(),
                driver.getUser().getFullName(),
                driver.getProfilePhotoUrl(),
                driver.getExperienceYears(),
                showContact,
                showContact ? driver.getUser().getMobileNumber() : null,
                showContact ? driver.getUser().getEmail() : null,
                van == null ? null : van.getRegistrationNumber(),
                van == null ? null : van.getModel(),
                van == null ? null : van.getCapacity(),
                driver.getAverageRating(),
                driver.getRatingCount(),
                ratingService.listVisibleForDriver(driver.getId())
        );
    }

    @Transactional
    public MessageResponse requestAdditionalChildLink(Long userId, ParentAddChildRequest req, String ip) {
        Parent parent = requireParent(userId);
        String email = req.email().trim().toLowerCase();
        if (!email.equalsIgnoreCase(parent.getUser().getEmail())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Email must match your signed-in parent account.");
        }
        Student student = studentRepository.findByStudentCodeIgnoreCase(req.studentCode().trim())
                .filter(Student::isActive)
                .orElse(null);
        if (student == null || !AuthService.matchesAuthorizedParent(student, email, AuthService.normalizePhone(req.mobileNumber()))) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Verification failed. Student ID and registered parent contact details do not match.");
        }

        Optional<ParentStudent> existingLink = parentStudentRepository.findByParentIdAndStudentId(parent.getId(), student.getId());
        if (existingLink.isPresent() && existingLink.get().getStatus() == LinkStatus.ACTIVE) {
            throw new ApiException(HttpStatus.CONFLICT, "This student is already linked to your account.");
        }
        long activeCount = parentStudentRepository.countByStudentIdAndStatus(student.getId(), LinkStatus.ACTIVE);
        if (activeCount >= 2) {
            throw new ApiException(HttpStatus.CONFLICT, "Maximum of two authorized parent accounts are already linked to this student.");
        }

        ParentStudent ps = existingLink.orElseGet(ParentStudent::new);
        ps.setParent(parent);
        ps.setStudent(student);
        ps.setRelationshipType(RelationshipType.GUARDIAN);
        ps.setPrimary(activeCount == 0);
        ps.setStatus(LinkStatus.ACTIVE);
        ps.setLinkedVia(LinkedVia.OTP_VERIFICATION);
        ps.setRevokedAt(null);
        parentStudentRepository.save(ps);
        return new MessageResponse("Child " + student.getStudentCode() + " linked to your account successfully.");
    }

    @Transactional
    public MessageResponse saveFcmToken(Long userId, FcmTokenRequest req) {
        Parent parent = requireParent(userId);
        parent.setFcmToken(req.fcmToken().trim());
        parent.setFcmTokenUpdatedAt(Instant.now());
        if (req.notificationsEnabled() != null) {
            parent.setNotificationsEnabled(req.notificationsEnabled());
        }
        parentRepository.save(parent);
        return new MessageResponse("Notification preferences saved.");
    }

    private Parent requireParent(Long userId) {
        return parentRepository.findByUserId(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.FORBIDDEN, "Parent profile not found."));
    }

    private Student requireAuthorizedChild(Long userId, Long studentId) {
        if (!parentStudentRepository.existsByParentUserIdAndStudentIdAndStatus(userId, studentId, LinkStatus.ACTIVE)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You are not authorized to access this student's records.");
        }
        return studentRepository.findById(studentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Student not found"));
    }
}
