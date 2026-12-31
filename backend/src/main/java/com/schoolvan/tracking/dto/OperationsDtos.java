package com.schoolvan.tracking.dto;

import com.schoolvan.tracking.entity.Enums.*;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class OperationsDtos {
    private OperationsDtos() {}

    // Rides & GPS
    public record StartRideRequest(
            Long routeId,
            RideDirection direction,
            String notes
    ) {}

    public record EndRideRequest(
            @NotNull Long rideId,
            @Size(max = 500) String notes
    ) {}

    public record LocationUpdateRequest(
            @NotNull Long rideId,
            @NotNull @DecimalMin("-90.0") @DecimalMax("90.0") BigDecimal latitude,
            @NotNull @DecimalMin("-180.0") @DecimalMax("180.0") BigDecimal longitude,
            BigDecimal speedMps,
            BigDecimal headingDeg,
            BigDecimal accuracyMeters,
            Instant recordedAt
    ) {}

    public record StopEtaDto(
            Long routeStopId,
            int stopOrder,
            String stopName,
            StopType stopType,
            BigDecimal latitude,
            BigDecimal longitude,
            int remainingDistanceMeters,
            int estimatedDurationSeconds,
            Instant estimatedArrivalAt,
            EtaSource source,
            Integer trafficDelaySeconds,
            StopStatus stopStatus,
            Instant calculatedAt
    ) {}

    public record RideSummaryDto(
            Long id,
            Long routeId,
            String routeCode,
            String routeName,
            Long vanId,
            String vanRegistration,
            Long driverId,
            String driverName,
            LocalDate rideDate,
            RideDirection direction,
            RideStatus status,
            Instant startedAt,
            Instant endedAt,
            Instant schoolArrivedAt,
            BigDecimal lastLatitude,
            BigDecimal lastLongitude,
            Instant lastLocationAt,
            Integer currentStopOrder,
            String notes
    ) {}

    public record LiveTrackingEvent(
            Long rideId,
            RideStatus status,
            BigDecimal latitude,
            BigDecimal longitude,
            Instant recordedAt,
            List<StopEtaDto> stopEtas,
            String disclaimer
    ) {}

    // Driver Dashboard
    public record DriverStudentItem(
            Long studentId,
            String studentCode,
            String fullName,
            String className,
            String section,
            String pickupAddress,
            String dropoffAddress,
            Long pickupStopId,
            String pickupStopName,
            SchoolAttendanceStatus schoolStatus,
            PickupStatus pickupStatus
    ) {}

    public record DriverDashboardResponse(
            Long driverId,
            String driverName,
            String email,
            String mobileNumber,
            BigDecimal experienceYears,
            BigDecimal averageRating,
            int ratingCount,
            boolean publicContactApproved,
            String assignedVanReg,
            String assignedVanModel,
            Integer assignedVanCapacity,
            RouteDtos.RouteResponse assignedRoute,
            RideSummaryDto activeRide,
            List<StopEtaDto> activeRideEtas,
            String etaDisclaimer,
            List<DriverStudentItem> students
    ) {}

    // Attendance
    public record AttendanceMarkRequest(
            @NotNull Long studentId,
            Long rideId,
            LocalDate attendanceDate,
            SchoolAttendanceStatus schoolStatus,
            PickupStatus pickupStatus,
            @Size(max = 300) String remarks
    ) {}

    public record AttendanceResponse(
            Long id,
            Long studentId,
            String studentCode,
            String studentName,
            String className,
            String section,
            Long rideId,
            LocalDate attendanceDate,
            SchoolAttendanceStatus schoolStatus,
            PickupStatus pickupStatus,
            Instant pickedUpAt,
            Instant droppedOffAt,
            String markedByName,
            String remarks
    ) {}

    // Notifications
    public record NotificationDto(
            Long id,
            Long rideId,
            Long studentId,
            NotificationType notificationType,
            String title,
            String message,
            boolean read,
            Instant readAt,
            Instant createdAt
    ) {}

    public record FcmTokenRequest(
            @NotBlank @Size(max = 512) String fcmToken,
            Boolean notificationsEnabled
    ) {}

    // Ratings
    public record SubmitRatingRequest(
            @NotNull Long rideId,
            @NotNull @Min(1) @Max(5) Integer rating,
            @Size(max = 1000) String feedback
    ) {}

    public record ModerateRatingRequest(
            @NotNull ModerationStatus moderationStatus,
            boolean flagged
    ) {}

    public record DriverRatingResponse(
            Long id,
            Long rideId,
            LocalDate rideDate,
            String routeName,
            Long driverId,
            String driverName,
            Long parentId,
            String parentName,
            int rating,
            String feedback,
            boolean flagged,
            ModerationStatus moderationStatus,
            Instant createdAt
    ) {}

    // Parent Views
    public record ParentChildSummary(
            Long studentId,
            String studentCode,
            String fullName,
            String className,
            String section,
            String pickupAddress,
            String dropoffAddress,
            Long routeId,
            String routeName,
            String vanRegistration,
            String driverName,
            BigDecimal driverRating,
            SchoolAttendanceStatus todaySchoolStatus,
            PickupStatus todayPickupStatus,
            RideStatus currentRideStatus,
            Long activeRideId
    ) {}

    public record ParentDriverProfile(
            Long driverId,
            String fullName,
            String profilePhotoUrl,
            BigDecimal experienceYears,
            boolean contactApproved,
            String mobileNumber,
            String email,
            String vanRegistration,
            String vanModel,
            Integer vanCapacity,
            BigDecimal averageRating,
            int ratingCount,
            List<DriverRatingResponse> recentReviews
    ) {}

    public record ParentTrackingResponse(
            Long studentId,
            String studentCode,
            String studentName,
            boolean trackingActive,
            RideSummaryDto ride,
            String encodedPolyline,
            List<RouteDtos.RouteStopResponse> stops,
            Long childPickupStopId,
            StopEtaDto childStopEta,
            List<StopEtaDto> allStopEtas,
            String driverName,
            String vanRegistration,
            String etaDisclaimer
    ) {}

    public record ParentAddChildRequest(
            @NotBlank String studentCode,
            @NotBlank @Email String email,
            @NotBlank String mobileNumber
    ) {}

    public record ParentDashboardResponse(
            Long parentId,
            String fullName,
            String email,
            String mobileNumber,
            String address,
            boolean notificationsEnabled,
            boolean hasFcmToken,
            long unreadNotifications,
            List<ParentChildSummary> children
    ) {}

    // Reports
    public record DriverReportRow(
            Long driverId,
            String driverName,
            boolean active,
            String assignedVanReg,
            long totalRides,
            long completedRides,
            BigDecimal averageRating,
            int ratingCount
    ) {}

    public record RouteReportRow(
            Long routeId,
            String routeCode,
            String routeName,
            ApprovalStatus approvalStatus,
            String vanReg,
            Integer vanCapacity,
            long assignedStudents,
            int stopCount,
            Integer totalDistanceMeters,
            Integer estimatedDurationSeconds,
            long totalRides
    ) {}
}
