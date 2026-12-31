-- =====================================================================
-- Smart School Van Tracking and Management System
-- Normalized MySQL 8.0 Schema (19 tables)
--   17 required domain tables
--   + audit_logs (Section 14 security audit trail)
--   + student_code_sequences (atomic KL2027001 ID generation)
-- =====================================================================

CREATE DATABASE IF NOT EXISTS school_van_tracking
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE school_van_tracking;

-- 1. USERS: Unified authentication account for ADMIN, DRIVER, and PARENT
CREATE TABLE users (
    id BIGINT NOT NULL AUTO_INCREMENT,
    email VARCHAR(190) NOT NULL,
    mobile_number VARCHAR(20) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    full_name VARCHAR(150) NOT NULL,
    role ENUM('ADMIN', 'DRIVER', 'PARENT') NOT NULL,
    status ENUM('PENDING_VERIFICATION', 'ACTIVE', 'INACTIVE', 'LOCKED') NOT NULL DEFAULT 'ACTIVE',
    failed_login_attempts INT NOT NULL DEFAULT 0,
    locked_until TIMESTAMP NULL,
    last_login_at TIMESTAMP NULL,
    password_changed_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_users_email (email),
    UNIQUE KEY uk_users_mobile (mobile_number),
    KEY idx_users_role_status (role, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 2. DRIVERS: Profile & aggregated rating metrics (1:1 with users where role=DRIVER)
CREATE TABLE drivers (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    address VARCHAR(500) NOT NULL,
    license_number VARCHAR(60) NULL,
    license_expiry_date DATE NULL,
    experience_years DECIMAL(4,1) NOT NULL DEFAULT 0.0,
    profile_photo_url VARCHAR(500) NULL,
    public_contact_approved TINYINT(1) NOT NULL DEFAULT 0,
    average_rating DECIMAL(3,2) NOT NULL DEFAULT 0.00,
    rating_count INT NOT NULL DEFAULT 0,
    is_active TINYINT(1) NOT NULL DEFAULT 1,
    created_by_admin_id BIGINT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_drivers_user (user_id),
    UNIQUE KEY uk_drivers_license (license_number),
    KEY idx_drivers_active (is_active),
    CONSTRAINT fk_drivers_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT fk_drivers_created_by FOREIGN KEY (created_by_admin_id) REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT chk_drivers_exp CHECK (experience_years >= 0),
    CONSTRAINT chk_drivers_avg_rating CHECK (average_rating >= 0.00 AND average_rating <= 5.00)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 3. PARENTS: Parent profile & FCM push settings (1:1 with users where role=PARENT)
CREATE TABLE parents (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    address VARCHAR(500) NULL,
    fcm_token VARCHAR(512) NULL,
    fcm_token_updated_at TIMESTAMP NULL,
    notifications_enabled TINYINT(1) NOT NULL DEFAULT 1,
    is_verified TINYINT(1) NOT NULL DEFAULT 0,
    verified_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_parents_user (user_id),
    KEY idx_parents_verified (is_verified),
    CONSTRAINT fk_parents_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 4. STUDENTS: Student records with unique code (e.g. KL2027001) & pre-registered parent contact
CREATE TABLE students (
    id BIGINT NOT NULL AUTO_INCREMENT,
    student_code VARCHAR(30) NOT NULL,
    full_name VARCHAR(150) NOT NULL,
    class_name VARCHAR(30) NOT NULL,
    section VARCHAR(20) NOT NULL,
    admission_number VARCHAR(60) NULL,
    admission_date DATE NULL,
    date_of_birth DATE NULL,
    pickup_address VARCHAR(500) NOT NULL,
    pickup_lat DECIMAL(10,7) NULL,
    pickup_lng DECIMAL(10,7) NULL,
    dropoff_address VARCHAR(500) NOT NULL,
    dropoff_lat DECIMAL(10,7) NULL,
    dropoff_lng DECIMAL(10,7) NULL,
    geocode_status ENUM('PENDING', 'GEOCODED', 'FAILED') NOT NULL DEFAULT 'PENDING',
    expected_parent_name VARCHAR(150) NULL,
    expected_parent_email VARCHAR(190) NULL,
    expected_parent_mobile VARCHAR(20) NULL,
    secondary_parent_email VARCHAR(190) NULL,
    secondary_parent_mobile VARCHAR(20) NULL,
    is_active TINYINT(1) NOT NULL DEFAULT 1,
    created_by_admin_id BIGINT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_students_code (student_code),
    UNIQUE KEY uk_students_admission_no (admission_number),
    KEY idx_students_class_section (class_name, section),
    KEY idx_students_expected_email (expected_parent_email),
    KEY idx_students_expected_mobile (expected_parent_mobile),
    KEY idx_students_secondary_email (secondary_parent_email),
    KEY idx_students_active (is_active),
    CONSTRAINT fk_students_created_by FOREIGN KEY (created_by_admin_id) REFERENCES users (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 5. PARENT_STUDENT: Many-to-many join (multi-child per parent; max 2 active parents per student)
CREATE TABLE parent_student (
    id BIGINT NOT NULL AUTO_INCREMENT,
    parent_id BIGINT NOT NULL,
    student_id BIGINT NOT NULL,
    relationship_type ENUM('FATHER', 'MOTHER', 'GUARDIAN', 'OTHER') NOT NULL DEFAULT 'GUARDIAN',
    is_primary TINYINT(1) NOT NULL DEFAULT 0,
    status ENUM('ACTIVE', 'REVOKED') NOT NULL DEFAULT 'ACTIVE',
    linked_via ENUM('OTP_VERIFICATION', 'ADMIN_LINKED') NOT NULL,
    linked_by_admin_id BIGINT NULL,
    linked_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    revoked_at TIMESTAMP NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_parent_student (parent_id, student_id),
    KEY idx_ps_student_status (student_id, status),
    KEY idx_ps_parent_status (parent_id, status),
    CONSTRAINT fk_ps_parent FOREIGN KEY (parent_id) REFERENCES parents (id) ON DELETE CASCADE,
    CONSTRAINT fk_ps_student FOREIGN KEY (student_id) REFERENCES students (id) ON DELETE CASCADE,
    CONSTRAINT fk_ps_admin FOREIGN KEY (linked_by_admin_id) REFERENCES users (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 6. VANS: Vehicle registry and current assigned driver
CREATE TABLE vans (
    id BIGINT NOT NULL AUTO_INCREMENT,
    registration_number VARCHAR(40) NOT NULL,
    model VARCHAR(100) NOT NULL,
    manufacturer VARCHAR(100) NULL,
    capacity INT NOT NULL,
    assigned_driver_id BIGINT NULL,
    is_active TINYINT(1) NOT NULL DEFAULT 1,
    notes VARCHAR(500) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_vans_registration (registration_number),
    UNIQUE KEY uk_vans_driver (assigned_driver_id),
    KEY idx_vans_active (is_active),
    CONSTRAINT fk_vans_driver FOREIGN KEY (assigned_driver_id) REFERENCES drivers (id) ON DELETE SET NULL,
    CONSTRAINT chk_vans_capacity CHECK (capacity > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 7. ROUTES: School transportation routes with Google Maps optimization & approval workflow
CREATE TABLE routes (
    id BIGINT NOT NULL AUTO_INCREMENT,
    route_code VARCHAR(40) NOT NULL,
    name VARCHAR(150) NOT NULL,
    route_type ENUM('MORNING_PICKUP', 'AFTERNOON_DROPOFF', 'BOTH') NOT NULL DEFAULT 'MORNING_PICKUP',
    origin_label VARCHAR(200) NOT NULL,
    origin_address VARCHAR(500) NOT NULL,
    origin_lat DECIMAL(10,7) NULL,
    origin_lng DECIMAL(10,7) NULL,
    destination_label VARCHAR(200) NOT NULL,
    destination_address VARCHAR(500) NOT NULL,
    destination_lat DECIMAL(10,7) NULL,
    destination_lng DECIMAL(10,7) NULL,
    van_id BIGINT NULL,
    driver_id BIGINT NULL,
    approval_status ENUM('DRAFT', 'OPTIMIZED_PENDING_APPROVAL', 'APPROVED', 'ARCHIVED') NOT NULL DEFAULT 'DRAFT',
    total_distance_meters INT NULL,
    estimated_duration_seconds INT NULL,
    encoded_polyline MEDIUMTEXT NULL,
    traffic_aware TINYINT(1) NOT NULL DEFAULT 1,
    optimized_at TIMESTAMP NULL,
    optimization_notes VARCHAR(500) NULL,
    approved_by_admin_id BIGINT NULL,
    approved_at TIMESTAMP NULL,
    scheduled_start_time TIME NULL,
    is_active TINYINT(1) NOT NULL DEFAULT 1,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_routes_code (route_code),
    KEY idx_routes_van (van_id),
    KEY idx_routes_driver (driver_id),
    KEY idx_routes_status (approval_status, is_active),
    CONSTRAINT fk_routes_van FOREIGN KEY (van_id) REFERENCES vans (id) ON DELETE SET NULL,
    CONSTRAINT fk_routes_driver FOREIGN KEY (driver_id) REFERENCES drivers (id) ON DELETE SET NULL,
    CONSTRAINT fk_routes_approved_by FOREIGN KEY (approved_by_admin_id) REFERENCES users (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 8. ROUTE_STOPS: Ordered pickup/dropoff/school stops on a route
CREATE TABLE route_stops (
    id BIGINT NOT NULL AUTO_INCREMENT,
    route_id BIGINT NOT NULL,
    stop_order INT NOT NULL,
    stop_name VARCHAR(150) NOT NULL,
    stop_type ENUM('ORIGIN', 'PICKUP', 'DROPOFF', 'SCHOOL') NOT NULL,
    address VARCHAR(500) NOT NULL,
    latitude DECIMAL(10,7) NOT NULL,
    longitude DECIMAL(10,7) NOT NULL,
    distance_from_prev_meters INT NULL,
    duration_from_prev_seconds INT NULL,
    planned_arrival_time TIME NULL,
    geofence_radius_meters INT NOT NULL DEFAULT 100,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_route_stop_order (route_id, stop_order),
    KEY idx_route_stops_route (route_id),
    CONSTRAINT fk_route_stops_route FOREIGN KEY (route_id) REFERENCES routes (id) ON DELETE CASCADE,
    CONSTRAINT chk_route_stops_order CHECK (stop_order > 0),
    CONSTRAINT chk_route_stops_geofence CHECK (geofence_radius_meters >= 20)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 9. STUDENT_ROUTE: Maps students to routes and specific pickup/dropoff stops
CREATE TABLE student_route (
    id BIGINT NOT NULL AUTO_INCREMENT,
    student_id BIGINT NOT NULL,
    route_id BIGINT NOT NULL,
    pickup_stop_id BIGINT NULL,
    dropoff_stop_id BIGINT NULL,
    direction ENUM('MORNING_PICKUP', 'AFTERNOON_DROPOFF', 'BOTH') NOT NULL DEFAULT 'MORNING_PICKUP',
    is_active TINYINT(1) NOT NULL DEFAULT 1,
    assigned_by_admin_id BIGINT NULL,
    assigned_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_student_route_assignment (student_id, route_id, direction),
    KEY idx_sr_route_active (route_id, is_active),
    KEY idx_sr_student_active (student_id, is_active),
    CONSTRAINT fk_sr_student FOREIGN KEY (student_id) REFERENCES students (id) ON DELETE CASCADE,
    CONSTRAINT fk_sr_route FOREIGN KEY (route_id) REFERENCES routes (id) ON DELETE CASCADE,
    CONSTRAINT fk_sr_pickup_stop FOREIGN KEY (pickup_stop_id) REFERENCES route_stops (id) ON DELETE SET NULL,
    CONSTRAINT fk_sr_dropoff_stop FOREIGN KEY (dropoff_stop_id) REFERENCES route_stops (id) ON DELETE SET NULL,
    CONSTRAINT fk_sr_admin FOREIGN KEY (assigned_by_admin_id) REFERENCES users (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 10. RIDES: Trip instances controlled by Start Ride / End Ride
CREATE TABLE rides (
    id BIGINT NOT NULL AUTO_INCREMENT,
    route_id BIGINT NOT NULL,
    van_id BIGINT NOT NULL,
    driver_id BIGINT NOT NULL,
    ride_date DATE NOT NULL,
    direction ENUM('MORNING_PICKUP', 'AFTERNOON_DROPOFF') NOT NULL DEFAULT 'MORNING_PICKUP',
    status ENUM('SCHEDULED', 'ACTIVE', 'COMPLETED', 'CANCELLED') NOT NULL DEFAULT 'ACTIVE',
    started_at TIMESTAMP NULL,
    ended_at TIMESTAMP NULL,
    school_arrived_at TIMESTAMP NULL,
    last_latitude DECIMAL(10,7) NULL,
    last_longitude DECIMAL(10,7) NULL,
    last_location_at TIMESTAMP NULL,
    current_stop_order INT NULL,
    notes VARCHAR(500) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_rides_driver_status (driver_id, status),
    KEY idx_rides_route_date (route_id, ride_date),
    KEY idx_rides_status (status),
    CONSTRAINT fk_rides_route FOREIGN KEY (route_id) REFERENCES routes (id) ON DELETE RESTRICT,
    CONSTRAINT fk_rides_van FOREIGN KEY (van_id) REFERENCES vans (id) ON DELETE RESTRICT,
    CONSTRAINT fk_rides_driver FOREIGN KEY (driver_id) REFERENCES drivers (id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 11. RIDE_LOCATIONS: GPS breadcrumb history (backend rejects writes once ride != ACTIVE)
CREATE TABLE ride_locations (
    id BIGINT NOT NULL AUTO_INCREMENT,
    ride_id BIGINT NOT NULL,
    latitude DECIMAL(10,7) NOT NULL,
    longitude DECIMAL(10,7) NOT NULL,
    speed_mps DECIMAL(6,2) NULL,
    heading_deg DECIMAL(5,2) NULL,
    accuracy_meters DECIMAL(7,2) NULL,
    recorded_at TIMESTAMP(3) NOT NULL,
    received_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    KEY idx_ride_locations_ride_time (ride_id, recorded_at DESC),
    CONSTRAINT fk_ride_locations_ride FOREIGN KEY (ride_id) REFERENCES rides (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 12. RIDE_ETA: Latest ETA & remaining distance per ride stop
CREATE TABLE ride_eta (
    id BIGINT NOT NULL AUTO_INCREMENT,
    ride_id BIGINT NOT NULL,
    route_stop_id BIGINT NOT NULL,
    remaining_distance_meters INT NOT NULL,
    estimated_duration_seconds INT NOT NULL,
    estimated_arrival_at TIMESTAMP NOT NULL,
    source ENUM('GOOGLE_ROUTES_TRAFFIC', 'GOOGLE_DIRECTIONS', 'HAVERSINE_FALLBACK') NOT NULL,
    traffic_delay_seconds INT NULL,
    stop_status ENUM('UPCOMING', 'APPROACHING', 'ARRIVED', 'DEPARTED', 'SKIPPED') NOT NULL DEFAULT 'UPCOMING',
    calculated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_ride_eta_stop (ride_id, route_stop_id),
    KEY idx_ride_eta_ride (ride_id),
    CONSTRAINT fk_ride_eta_ride FOREIGN KEY (ride_id) REFERENCES rides (id) ON DELETE CASCADE,
    CONSTRAINT fk_ride_eta_stop FOREIGN KEY (route_stop_id) REFERENCES route_stops (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 13. ATTENDANCE: Separates school attendance from van pickup/dropoff status
CREATE TABLE attendance (
    id BIGINT NOT NULL AUTO_INCREMENT,
    student_id BIGINT NOT NULL,
    ride_id BIGINT NULL,
    attendance_date DATE NOT NULL,
    school_status ENUM('PRESENT', 'ABSENT', 'UNMARKED', 'EXCUSED') NOT NULL DEFAULT 'UNMARKED',
    pickup_status ENUM('WAITING', 'PICKED_UP', 'DROPPED_OFF', 'ABSENT_SKIPPED', 'NOT_APPLICABLE') NOT NULL DEFAULT 'WAITING',
    picked_up_at TIMESTAMP NULL,
    dropped_off_at TIMESTAMP NULL,
    marked_by_user_id BIGINT NOT NULL,
    remarks VARCHAR(300) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_attendance_student_date (student_id, attendance_date),
    KEY idx_attendance_date_status (attendance_date, school_status),
    KEY idx_attendance_ride (ride_id),
    CONSTRAINT fk_attendance_student FOREIGN KEY (student_id) REFERENCES students (id) ON DELETE CASCADE,
    CONSTRAINT fk_attendance_ride FOREIGN KEY (ride_id) REFERENCES rides (id) ON DELETE SET NULL,
    CONSTRAINT fk_attendance_marker FOREIGN KEY (marked_by_user_id) REFERENCES users (id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 14. NOTIFICATIONS: Persistent in-app notifications with deduplication key
CREATE TABLE notifications (
    id BIGINT NOT NULL AUTO_INCREMENT,
    recipient_user_id BIGINT NOT NULL,
    ride_id BIGINT NULL,
    student_id BIGINT NULL,
    notification_type ENUM(
        'RIDE_STARTED',
        'VAN_10_MIN_AWAY',
        'VAN_5_MIN_AWAY',
        'VAN_ARRIVED_STOP',
        'STUDENT_PICKED_UP',
        'SCHOOL_ARRIVED',
        'RIDE_COMPLETED',
        'ROUTE_DELAY_OR_CHANGE',
        'SYSTEM'
    ) NOT NULL,
    title VARCHAR(160) NOT NULL,
    message VARCHAR(600) NOT NULL,
    dedup_key VARCHAR(190) NULL,
    is_read TINYINT(1) NOT NULL DEFAULT 0,
    read_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_notifications_dedup (dedup_key),
    KEY idx_notifications_recipient_read (recipient_user_id, is_read, created_at DESC),
    KEY idx_notifications_ride (ride_id),
    CONSTRAINT fk_notifications_recipient FOREIGN KEY (recipient_user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_notifications_ride FOREIGN KEY (ride_id) REFERENCES rides (id) ON DELETE SET NULL,
    CONSTRAINT fk_notifications_student FOREIGN KEY (student_id) REFERENCES students (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 15. NOTIFICATION_LOGS: Per-channel delivery tracking (IN_APP, WEBSOCKET, FCM)
CREATE TABLE notification_logs (
    id BIGINT NOT NULL AUTO_INCREMENT,
    notification_id BIGINT NOT NULL,
    channel ENUM('IN_APP', 'WEBSOCKET', 'FCM') NOT NULL,
    delivery_status ENUM('PENDING', 'SENT', 'FAILED', 'SKIPPED_NO_TOKEN') NOT NULL,
    provider_message_id VARCHAR(255) NULL,
    error_message VARCHAR(500) NULL,
    attempt_count INT NOT NULL DEFAULT 1,
    attempted_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_notif_logs_notif (notification_id),
    KEY idx_notif_logs_status (delivery_status, channel),
    CONSTRAINT fk_notif_logs_notification FOREIGN KEY (notification_id) REFERENCES notifications (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 16. DRIVER_RATINGS: One rating per authorized parent per completed ride
CREATE TABLE driver_ratings (
    id BIGINT NOT NULL AUTO_INCREMENT,
    ride_id BIGINT NOT NULL,
    driver_id BIGINT NOT NULL,
    parent_id BIGINT NOT NULL,
    rating TINYINT NOT NULL,
    feedback VARCHAR(1000) NULL,
    is_flagged TINYINT(1) NOT NULL DEFAULT 0,
    moderation_status ENUM('VISIBLE', 'HIDDEN_BY_ADMIN', 'UNDER_REVIEW') NOT NULL DEFAULT 'VISIBLE',
    moderated_by_admin_id BIGINT NULL,
    moderated_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_rating_ride_parent (ride_id, parent_id),
    KEY idx_ratings_driver (driver_id, moderation_status),
    CONSTRAINT fk_ratings_ride FOREIGN KEY (ride_id) REFERENCES rides (id) ON DELETE RESTRICT,
    CONSTRAINT fk_ratings_driver FOREIGN KEY (driver_id) REFERENCES drivers (id) ON DELETE RESTRICT,
    CONSTRAINT fk_ratings_parent FOREIGN KEY (parent_id) REFERENCES parents (id) ON DELETE RESTRICT,
    CONSTRAINT fk_ratings_moderator FOREIGN KEY (moderated_by_admin_id) REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT chk_ratings_range CHECK (rating BETWEEN 1 AND 5)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 17. OTP_VERIFICATIONS: Hashed OTP codes with expiry & attempt limits (never plaintext)
CREATE TABLE otp_verifications (
    id BIGINT NOT NULL AUTO_INCREMENT,
    student_id BIGINT NULL,
    target_email VARCHAR(190) NOT NULL,
    target_mobile VARCHAR(20) NOT NULL,
    purpose ENUM('PARENT_REGISTRATION', 'PASSWORD_RESET', 'ADD_CHILD_LINK') NOT NULL,
    otp_hash VARCHAR(100) NOT NULL,
    attempt_count INT NOT NULL DEFAULT 0,
    max_attempts INT NOT NULL DEFAULT 5,
    expires_at TIMESTAMP NOT NULL,
    verified_at TIMESTAMP NULL,
    consumed_at TIMESTAMP NULL,
    pending_full_name VARCHAR(150) NULL,
    pending_password_hash VARCHAR(100) NULL,
    request_ip VARCHAR(45) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_otp_lookup (target_email, purpose, expires_at),
    KEY idx_otp_student (student_id),
    CONSTRAINT fk_otp_student FOREIGN KEY (student_id) REFERENCES students (id) ON DELETE CASCADE,
    CONSTRAINT chk_otp_attempts CHECK (attempt_count >= 0 AND max_attempts > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 18. AUDIT_LOGS: Immutable trail of sensitive admin & security actions
CREATE TABLE audit_logs (
    id BIGINT NOT NULL AUTO_INCREMENT,
    actor_user_id BIGINT NULL,
    actor_role VARCHAR(20) NULL,
    action VARCHAR(100) NOT NULL,
    entity_type VARCHAR(60) NOT NULL,
    entity_id BIGINT NULL,
    summary VARCHAR(500) NOT NULL,
    ip_address VARCHAR(45) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_audit_entity (entity_type, entity_id),
    KEY idx_audit_actor_time (actor_user_id, created_at DESC),
    CONSTRAINT fk_audit_actor FOREIGN KEY (actor_user_id) REFERENCES users (id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 19. STUDENT_CODE_SEQUENCES: Concurrency-safe sequence for Student IDs (e.g., KL2027001)
CREATE TABLE student_code_sequences (
    prefix VARCHAR(16) NOT NULL,
    academic_year INT NOT NULL,
    next_seq INT NOT NULL DEFAULT 1,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (prefix, academic_year),
    CONSTRAINT chk_student_seq_positive CHECK (next_seq > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
