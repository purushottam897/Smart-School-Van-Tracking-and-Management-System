package com.schoolvan.tracking.entity;

public final class Enums {
    private Enums() {}

    public enum Role { ADMIN, DRIVER, PARENT }
    public enum UserStatus { PENDING_VERIFICATION, ACTIVE, INACTIVE, LOCKED }
    public enum GeocodeStatus { PENDING, GEOCODED, FAILED }
    public enum RelationshipType { FATHER, MOTHER, GUARDIAN, OTHER }
    public enum LinkStatus { ACTIVE, REVOKED }
    public enum LinkedVia { OTP_VERIFICATION, ADMIN_LINKED }
    public enum RouteType { MORNING_PICKUP, AFTERNOON_DROPOFF, BOTH }
    public enum ApprovalStatus { DRAFT, OPTIMIZED_PENDING_APPROVAL, APPROVED, ARCHIVED }
    public enum StopType { ORIGIN, PICKUP, DROPOFF, SCHOOL }
    public enum RideDirection { MORNING_PICKUP, AFTERNOON_DROPOFF }
    public enum RideStatus { SCHEDULED, ACTIVE, COMPLETED, CANCELLED }
    public enum EtaSource { GOOGLE_ROUTES_TRAFFIC, GOOGLE_DIRECTIONS, HAVERSINE_FALLBACK }
    public enum StopStatus { UPCOMING, APPROACHING, ARRIVED, DEPARTED, SKIPPED }
    public enum SchoolAttendanceStatus { PRESENT, ABSENT, UNMARKED, EXCUSED }
    public enum PickupStatus { WAITING, PICKED_UP, DROPPED_OFF, ABSENT_SKIPPED, NOT_APPLICABLE }
    public enum NotificationType {
        RIDE_STARTED,
        VAN_10_MIN_AWAY,
        VAN_5_MIN_AWAY,
        VAN_ARRIVED_STOP,
        STUDENT_PICKED_UP,
        SCHOOL_ARRIVED,
        RIDE_COMPLETED,
        ROUTE_DELAY_OR_CHANGE,
        SYSTEM
    }
    public enum NotificationChannel { IN_APP, WEBSOCKET, FCM }
    public enum DeliveryStatus { PENDING, SENT, FAILED, SKIPPED_NO_TOKEN }
    public enum ModerationStatus { VISIBLE, HIDDEN_BY_ADMIN, UNDER_REVIEW }
    public enum OtpPurpose { PARENT_REGISTRATION, PASSWORD_RESET, ADD_CHILD_LINK }
}
