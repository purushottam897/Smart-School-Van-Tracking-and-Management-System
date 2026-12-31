# System Architecture & Technical Design

## 1. High-Level Architecture

The system follows a **three-tier, stateless REST + WebSocket architecture** with strict role-based isolation and server-side ownership checks.

```mermaid
flowchart LR
    subgraph Clients["Frontend (React + Vite SPA)"]
        ADMIN["Admin Console"]
        DRIVER["Driver Dashboard (Mobile Web GPS)"]
        PARENT["Parent Dashboard (Mobile Web)"]
    end

    subgraph Backend["Spring Boot 3 API Server (Java 21)"]
        SEC["Spring Security + JWT Filter + Rate Limiter"]
        REST["REST Controllers (Auth / Admin / Driver / Parent / Rides)"]
        WS["WebSocket / STOMP Broker (Authorized Topics)"]
        SVC["Domain Services (RouteOpt / Ride / ETA / OTP / Notification / Audit)"]
        JPA["Spring Data JPA / Hibernate (validate mode) + Flyway"]
    end

    subgraph Data["Persistence"]
        MYSQL[("MySQL 8.0\n19 Normalized Tables")]
    end

    subgraph External["External Services"]
        OSM["OpenStreetMap / CARTO / Esri + OSRM\n(Active Map & Road Polylines)"]
        GMAPS_SRV["Google Maps Geocoding & Routes API\n(Optional Server-Side Key)"]
        FCM["Firebase Cloud Messaging\n(Optional Push Notifications)"]
        OTP_GW["SMTP / SMS Gateway\n(Password-Reset OTP)"]
    end

    ADMIN -->|"HTTPS JSON + JWT"| SEC
    DRIVER -->|"HTTPS JSON + JWT + GPS"| SEC
    PARENT -->|"HTTPS JSON + JWT"| SEC
    DRIVER <-->|"WSS STOMP"| WS
    PARENT <-->|"WSS STOMP (Child-Scoped)"| WS
    ADMIN <-->|"WSS STOMP (Fleet)"| WS

    SEC --> REST --> SVC --> JPA --> MYSQL
    WS --> SVC
    SVC --> GMAPS_SRV
    SVC --> FCM
    SVC --> OTP_GW
    Clients --> OSM
```

### Layer Responsibilities
- **Frontend (`frontend/`)**: UI rendering, role-scoped routing, Axios HTTP client with JWT attachment and centralized error handling, STOMP WebSocket client for live map/ETA updates, browser Geolocation API (for drivers during `ACTIVE` rides), and Leaflet + OpenStreetMap/OSRM map rendering (also decodes Google `encodedPolyline` when present). **Never stores server API keys, SMTP secrets, or authorization truth.**
- **Backend (`backend/`)**: Single source of truth for authentication, RBAC, parent-student ownership checks, driver-route/van assignment checks, Student ID generation, OTP hashing/expiry, Google Maps server-side calls (Geocoding + Routes optimization + ETA), ride state machine enforcement, notification deduplication, rating aggregation, and audit logging.
- **Database (`database/` & Flyway)**: Normalized MySQL 8.0 schema with foreign keys, `CHECK` constraints, unique keys, and targeted indexes. Flyway owns DDL (`V1__initial_schema.sql`); Hibernate runs in `validate` mode so schema drift fails fast.

---

## 2. Database Design & Relationships (19 Tables)

The schema covers all 17 requested tables plus `audit_logs` (for admin accountability) and `student_code_sequences` (for concurrency-safe `KL2027001` ID generation).

```mermaid
erDiagram
    users ||--o| drivers : "1:0..1 profile"
    users ||--o| parents : "1:0..1 profile"
    users ||--o{ notifications : "receives"
    users ||--o{ audit_logs : "acts"

    parents ||--o{ parent_student : "links"
    students ||--o{ parent_student : "links (max 2 active)"

    drivers ||--o| vans : "currently assigned"
    vans ||--o{ routes : "assigned to"
    drivers ||--o{ routes : "assigned to"

    routes ||--o{ route_stops : "ordered stops"
    students ||--o{ student_route : "assigned"
    routes ||--o{ student_route : "carries"
    route_stops ||--o{ student_route : "pickup/dropoff"

    routes ||--o{ rides : "instances"
    vans ||--o{ rides : "used by"
    drivers ||--o{ rides : "driven by"

    rides ||--o{ ride_locations : "GPS stream (ACTIVE only)"
    rides ||--o{ ride_eta : "stop ETAs"
    route_stops ||--o{ ride_eta : "target stop"

    students ||--o{ attendance : "daily record"
    rides ||--o{ attendance : "pickup confirmation"

    notifications ||--o{ notification_logs : "delivery channels"
    rides ||--o{ driver_ratings : "completed ride only"
    drivers ||--o{ driver_ratings : "rated"
    parents ||--o{ driver_ratings : "submits (1 per ride)"
    students ||--o{ otp_verifications : "registration verify"
```

See exact columns, types, constraints, and indexes in [../database/schema.sql](../database/schema.sql).

### Key Normalization & Integrity Decisions
1. **Single `users` table**: Powers the single login page for `ADMIN`, `DRIVER`, and `PARENT`; role-specific fields live cleanly in `drivers` and `parents`.
2. **Pre-registration Parent Verification (`students.expected_parent_*`)**: Admin enters authorized parent contact info when adding a student. Self-registration matches `student_code + email + mobile` before sending an OTP; student PII is **never** returned prior to OTP verification.
3. **Many-to-Many `parent_student`**: Allows one parent to manage multiple children and up to two authorized parents per student (enforced transactionally in the service layer).
4. **Separate `school_status` vs. `pickup_status` in `attendance`**: Tracks whether a student was marked present at school separately from whether they boarded/exited the van.
5. **Hashed OTPs (`otp_verifications.otp_hash`)**: Plaintext OTPs are never stored in MySQL or logged in production.
6. **Hard Ride-State Guard (`rides.status`)**: GPS ingestion checks `ride.status == ACTIVE` inside the backend transaction and rejects coordinates for `COMPLETED` or `CANCELLED` rides with `409 Conflict`.
7. **Notification Deduplication (`notifications.dedup_key`)**: Unique key (e.g., `ride:42:student:108:parent:17:VAN_5_MIN_AWAY`) prevents duplicate approaching/arrival alerts even when GPS pings arrive every few seconds.
8. **Rating Uniqueness (`uk_rating_ride_parent`)**: Enforces at most one rating per parent per completed ride at the database level.

---

## 3. Core Application Workflows

### A. Unified Authentication & Role Redirect
1. User submits email/mobile + password at `/login` (`POST /api/auth/login`).
2. Spring Security validates credentials against BCrypt hash in `users`, tracks `failed_login_attempts`, and enforces rate limiting.
3. Backend returns a signed JWT (role, userId, expiry) and user profile summary.
4. Frontend redirects based on verified role claim: `ADMIN -> /admin`, `DRIVER -> /driver`, `PARENT -> /parent`.
5. Every protected API verifies both the JWT role **and** resource ownership (`parent_student`, `driver_id`, active `ride_id`).

### B. Parent Registration With Student ID + Authorized Contact Verification
1. Admin creates student -> backend locks `student_code_sequences` row and generates e.g. `KL20271001`, storing authorized primary/secondary parent email & 10-digit mobile.
2. Parent submits Student ID, name, email, 10-digit mobile, and password to `POST /api/auth/register-parent`.
3. Backend checks Student ID + email + mobile (generic error message on mismatch to avoid leaking student existence!).
4. On match, backend creates/activates `users` (`PARENT`) and `parents`, creates the `parent_student` link (max 2 active parents per student), and immediately issues a signed JWT (OTP was removed for registration and additional-child linking per project decision; `otp_verifications` remains active for password-reset OTP).
5. Note: legacy `POST /api/auth/verify-otp` remains in the backend for compatibility, while `POST /api/parent/children/link-request` links siblings directly upon contact match.

### C. Automatic Route Optimization (Google Maps)
1. Admin enters student pickup/dropoff addresses -> backend calls **Google Maps Geocoding API** to persist `lat/lng` and `geocode_status`.
2. Admin selects students assigned to a van/route and clicks **Optimize Route** (`POST /api/admin/routes/optimize`).
3. Backend sends origin, destination (school), and intermediate pickup waypoints to **Google Maps Routes API** with waypoint optimization and traffic-aware travel estimates (`TRAFFIC_AWARE` when supported).
4. Backend returns ordered stops, leg distances/durations, overview polyline, total distance, and estimated duration — saved with status `OPTIMIZED_PENDING_APPROVAL`.
5. Admin visually inspects the route on Google Maps, notes optimization assumptions/limitations (traffic variability, shortest distance != fastest travel time, single-vehicle scope), approves the route (`APPROVED`), and assigns it to a driver and van.
6. *Future stage (multi-van)*: Google Route Optimization API can extend this to capacity constraints, driver shifts, and pickup time windows.

### D. Live Ride Lifecycle, GPS, ETA & Real-Time Security
1. **Start Ride** (`POST /api/rides/start`): verifies driver owns the `APPROVED` route & assigned van, creates `rides` row (`ACTIVE`), broadcasts ride-start event over WebSocket, and triggers `RIDE_STARTED` notifications to linked parents.
2. **GPS Streaming** (`POST /api/rides/location`): driver browser sends periodic coordinates; backend validates driver ownership AND `ride.status == ACTIVE`, inserts `ride_locations`, updates `rides.last_*`, recalculates stop ETAs into `ride_eta` (throttled Google Routes API calls + fallback clearly tagged as estimate), checks milestone thresholds (10 min, 5 min, geofence arrival), persists deduplicated `notifications`, emits FCM push, and pushes WebSocket frames **only to authorized destinations** (e.g., `/topic/admin/rides/{rideId}` and user-specific `/user/queue/rides/{rideId}/tracking` verified via STOMP `ChannelInterceptor`).
3. **End Ride** (`POST /api/rides/end`): sets `status = COMPLETED`, `ended_at = NOW()`, immediately causes future `/api/rides/location` calls to return `409 Conflict`, stops driver GPS watcher, notifies linked parents, closes live tracking view, and unlocks driver rating for linked parents.

---

## 4. Security Architecture Checklist
- BCrypt password hashing (cost 10–12).
- Short-lived JWT access tokens signed via env-provided 256-bit secret; role claims enforced server-side.
- Strict CORS allowlist (`CORS_ALLOWED_ORIGINS`).
- STOMP WebSocket authentication on `CONNECT` and topic subscription authorization on `SUBSCRIBE` (prevents parents subscribing to another student's van!).
- Rate limiting on `/api/auth/login`, `/api/auth/register-parent`, `/api/auth/verify-otp`, and `/api/auth/forgot-password`.
- Bean Validation (`@Valid`) on all request DTOs + global `@RestControllerAdvice` error responses without stack traces.
- Separate Google Maps keys: browser key restricted by HTTP referrer (`Maps JavaScript API`), server key restricted by IP (`Geocoding API`, `Routes API`).
- Audit trail in `audit_logs` for driver/student/van/route/link/rating moderation mutations.
- No secrets, passwords, OTPs, or private student PII logged or returned to unauthorized callers.

---

## 5. Planned REST API Surface

| Area | Method & Path | Role |
| --- | --- | --- |
| Health (Phase 1) | `GET /api/health` | Public (no sensitive details) |
| Auth (Phase 2/4) | `POST /api/auth/login`, `POST /api/auth/register-parent`, `POST /api/auth/verify-otp`, `POST /api/auth/forgot-password`, `POST /api/auth/reset-password`, `GET /api/auth/me` | Public / Authenticated |
| Admin (Phase 3/5/9/10) | `/api/admin/drivers`, `/api/admin/students`, `/api/admin/parents`, `/api/admin/vans`, `/api/admin/routes`, `POST /api/admin/routes/optimize`, `POST /api/admin/routes/{id}/approve`, `POST /api/admin/routes/{id}/assign`, `/api/admin/ratings`, `/api/admin/attendance`, `/api/admin/reports/*` | `ADMIN` |
| Driver & Rides (Phase 6) | `GET /api/driver/dashboard`, `GET /api/driver/route`, `GET /api/driver/students`, `GET /api/driver/rides`, `POST /api/rides/start`, `POST /api/rides/end`, `POST /api/rides/location`, `POST /api/attendance` | `DRIVER` |
| Parent (Phase 7/8/9) | `GET /api/parent/dashboard`, `GET /api/parent/children`, `GET /api/parent/children/{id}/tracking`, `GET /api/parent/children/{id}/attendance`, `GET /api/parent/children/{id}/driver`, `GET /api/parent/notifications`, `PATCH /api/parent/notifications/{id}/read`, `POST /api/parent/fcm-token`, `POST /api/parent/ratings` | `PARENT` (ownership enforced) |
