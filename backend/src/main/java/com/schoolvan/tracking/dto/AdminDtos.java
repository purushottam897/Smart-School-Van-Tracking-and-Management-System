package com.schoolvan.tracking.dto;

import com.schoolvan.tracking.entity.Enums.GeocodeStatus;
import com.schoolvan.tracking.entity.Enums.LinkStatus;
import com.schoolvan.tracking.entity.Enums.LinkedVia;
import com.schoolvan.tracking.entity.Enums.RelationshipType;
import com.schoolvan.tracking.entity.Enums.UserStatus;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class AdminDtos {
    private AdminDtos() {}

    // Drivers
    public record CreateDriverRequest(
            @NotBlank @Size(max = 150) String fullName,
            @NotBlank @Email String email,
            @NotBlank @Pattern(regexp = "^\\+?[0-9\\s\\-]{8,18}$") String mobileNumber,
            @NotBlank @Size(max = 500) String address,
            @Size(min = 8, max = 72) String initialPassword,
            @Size(max = 60) String licenseNumber,
            LocalDate licenseExpiryDate,
            @DecimalMin("0.0") @DecimalMax("60.0") BigDecimal experienceYears,
            @Size(max = 500) String profilePhotoUrl,
            boolean publicContactApproved
    ) {}

    public record UpdateDriverRequest(
            @NotBlank @Size(max = 150) String fullName,
            @NotBlank @Pattern(regexp = "^\\+?[0-9\\s\\-]{8,18}$") String mobileNumber,
            @NotBlank @Size(max = 500) String address,
            @Size(max = 60) String licenseNumber,
            LocalDate licenseExpiryDate,
            @DecimalMin("0.0") @DecimalMax("60.0") BigDecimal experienceYears,
            @Size(max = 500) String profilePhotoUrl,
            boolean publicContactApproved
    ) {}

    public record StatusToggleRequest(@NotNull Boolean active) {}

    public record ResetDriverPasswordRequest(
            @NotBlank @Size(min = 8, max = 72) String newPassword
    ) {}

    public record DriverResponse(
            Long id,
            Long userId,
            String fullName,
            String email,
            String mobileNumber,
            String address,
            String licenseNumber,
            LocalDate licenseExpiryDate,
            BigDecimal experienceYears,
            String profilePhotoUrl,
            boolean publicContactApproved,
            BigDecimal averageRating,
            int ratingCount,
            boolean active,
            UserStatus userStatus,
            Long assignedVanId,
            String assignedVanReg,
            String temporaryPassword,
            Instant createdAt
    ) {}

    // Students
    public record CreateStudentRequest(
            @NotBlank @Size(max = 150) String fullName,
            @NotBlank @Size(max = 30) String className,
            @NotBlank @Size(max = 20) String section,
            @Size(max = 60) String admissionNumber,
            LocalDate admissionDate,
            LocalDate dateOfBirth,
            @NotBlank @Size(max = 500) String pickupAddress,
            BigDecimal pickupLat,
            BigDecimal pickupLng,
            @NotBlank @Size(max = 500) String dropoffAddress,
            BigDecimal dropoffLat,
            BigDecimal dropoffLng,
            @Size(max = 150) String expectedParentName,
            @Email String expectedParentEmail,
            @Size(max = 20) String expectedParentMobile,
            @Email String secondaryParentEmail,
            @Size(max = 20) String secondaryParentMobile
    ) {}

    public record UpdateStudentRequest(
            @NotBlank @Size(max = 150) String fullName,
            @NotBlank @Size(max = 30) String className,
            @NotBlank @Size(max = 20) String section,
            @Size(max = 60) String admissionNumber,
            LocalDate admissionDate,
            LocalDate dateOfBirth,
            @NotBlank @Size(max = 500) String pickupAddress,
            BigDecimal pickupLat,
            BigDecimal pickupLng,
            @NotBlank @Size(max = 500) String dropoffAddress,
            BigDecimal dropoffLat,
            BigDecimal dropoffLng,
            @Size(max = 150) String expectedParentName,
            @Email String expectedParentEmail,
            @Size(max = 20) String expectedParentMobile,
            @Email String secondaryParentEmail,
            @Size(max = 20) String secondaryParentMobile,
            Boolean active
    ) {}

    public record StudentResponse(
            Long id,
            String studentCode,
            String fullName,
            String className,
            String section,
            String admissionNumber,
            LocalDate admissionDate,
            LocalDate dateOfBirth,
            String pickupAddress,
            BigDecimal pickupLat,
            BigDecimal pickupLng,
            String dropoffAddress,
            BigDecimal dropoffLat,
            BigDecimal dropoffLng,
            GeocodeStatus geocodeStatus,
            String expectedParentName,
            String expectedParentEmail,
            String expectedParentMobile,
            String secondaryParentEmail,
            String secondaryParentMobile,
            boolean active,
            Long routeId,
            String routeName,
            String vanReg,
            String driverName,
            Instant createdAt
    ) {}

    // Parents & links
    public record ParentLinkChildRequest(
            @NotNull Long parentId,
            @NotNull Long studentId,
            RelationshipType relationshipType,
            boolean primary
    ) {}

    public record LinkedChildBrief(
            Long linkId,
            Long studentId,
            String studentCode,
            String fullName,
            String className,
            String section,
            RelationshipType relationshipType,
            boolean primary,
            LinkedVia linkedVia,
            LinkStatus status
    ) {}

    public record ParentResponse(
            Long id,
            Long userId,
            String fullName,
            String email,
            String mobileNumber,
            String address,
            boolean verified,
            boolean notificationsEnabled,
            boolean hasFcmToken,
            UserStatus userStatus,
            List<LinkedChildBrief> linkedChildren,
            Instant createdAt
    ) {}

    // Vans
    public record VanRequest(
            @NotBlank @Size(max = 40) String registrationNumber,
            @NotBlank @Size(max = 100) String model,
            @Size(max = 100) String manufacturer,
            @Min(1) @Max(100) int capacity,
            Long assignedDriverId,
            Boolean active,
            @Size(max = 500) String notes
    ) {}

    public record VanResponse(
            Long id,
            String registrationNumber,
            String model,
            String manufacturer,
            int capacity,
            Long assignedDriverId,
            String assignedDriverName,
            boolean active,
            String notes,
            Instant createdAt
    ) {}

    public record AdminDashboardResponse(
            long totalStudents,
            long activeDrivers,
            long registeredParents,
            long activeVans,
            long activeRoutes,
            long activeRides,
            boolean googleMapsConfigured,
            boolean firebaseEnabled
    ) {}

    public record AuditLogResponse(
            Long id,
            String actorName,
            String actorRole,
            String action,
            String entityType,
            Long entityId,
            String summary,
            String ipAddress,
            Instant createdAt
    ) {}
}
