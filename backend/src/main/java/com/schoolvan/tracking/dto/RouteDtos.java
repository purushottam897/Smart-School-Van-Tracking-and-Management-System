package com.schoolvan.tracking.dto;

import com.schoolvan.tracking.entity.Enums.ApprovalStatus;
import com.schoolvan.tracking.entity.Enums.RouteType;
import com.schoolvan.tracking.entity.Enums.StopType;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalTime;
import java.util.List;

public final class RouteDtos {
    private RouteDtos() {}

    public record CreateRouteRequest(
            @NotBlank @Size(max = 40) String routeCode,
            @NotBlank @Size(max = 150) String name,
            @NotNull RouteType routeType,
            @NotBlank @Size(max = 200) String originLabel,
            @NotBlank @Size(max = 500) String originAddress,
            BigDecimal originLat,
            BigDecimal originLng,
            @NotBlank @Size(max = 200) String destinationLabel,
            @NotBlank @Size(max = 500) String destinationAddress,
            BigDecimal destinationLat,
            BigDecimal destinationLng,
            LocalTime scheduledStartTime
    ) {}

    public record RouteStopRequest(
            @NotNull @Min(1) Integer stopOrder,
            @NotBlank @Size(max = 150) String stopName,
            @NotNull StopType stopType,
            @NotBlank @Size(max = 500) String address,
            @NotNull BigDecimal latitude,
            @NotNull BigDecimal longitude,
            LocalTime plannedArrivalTime,
            Integer geofenceRadiusMeters
    ) {}

    public record RouteStopResponse(
            Long id,
            int stopOrder,
            String stopName,
            StopType stopType,
            String address,
            BigDecimal latitude,
            BigDecimal longitude,
            Integer distanceFromPrevMeters,
            Integer durationFromPrevSeconds,
            LocalTime plannedArrivalTime,
            int geofenceRadiusMeters,
            List<String> assignedStudents
    ) {}

    public record AssignStudentsRequest(
            @NotEmpty List<Long> studentIds,
            RouteType direction
    ) {}

    public record OptimizeRouteRequest(
            Long routeId,
            List<Long> studentIds,
            boolean trafficAware
    ) {}

    public record AssignRouteResourcesRequest(
            @NotNull Long vanId,
            @NotNull Long driverId
    ) {}

    public record RouteStudentBrief(
            Long assignmentId,
            Long studentId,
            String studentCode,
            String fullName,
            String className,
            String section,
            String pickupAddress,
            BigDecimal pickupLat,
            BigDecimal pickupLng,
            Long pickupStopId,
            String pickupStopName
    ) {}

    public record RouteResponse(
            Long id,
            String routeCode,
            String name,
            RouteType routeType,
            String originLabel,
            String originAddress,
            BigDecimal originLat,
            BigDecimal originLng,
            String destinationLabel,
            String destinationAddress,
            BigDecimal destinationLat,
            BigDecimal destinationLng,
            Long vanId,
            String vanReg,
            Integer vanCapacity,
            Long driverId,
            String driverName,
            ApprovalStatus approvalStatus,
            Integer totalDistanceMeters,
            Integer estimatedDurationSeconds,
            String encodedPolyline,
            boolean trafficAware,
            Instant optimizedAt,
            String optimizationNotes,
            Instant approvedAt,
            LocalTime scheduledStartTime,
            boolean active,
            List<RouteStopResponse> stops,
            List<RouteStudentBrief> students
    ) {}

    public record DelayAlertRequest(
            @NotBlank @Size(max = 500) String message
    ) {}

    public record GeocodeResult(BigDecimal latitude, BigDecimal longitude, String formattedAddress) {}
}
