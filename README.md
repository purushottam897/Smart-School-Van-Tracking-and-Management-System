# Smart School Van Tracking and Management System

A role-based, real-time school transportation management platform built with **React 19 (Vite + JavaScript)**, **Spring Boot 3.4 (Java 21 + Spring Security + WebSocket STOMP + JPA/Hibernate)**, and **MySQL 8.0**.

## Application Modules & Roles

- **ADMIN** (`/admin`)
  - Fleet overview KPIs, live ride monitoring map (WebSocket-backed), and external-service readiness flags.
  - Driver management (Admin-only creation, auto-generated temporary credentials, password reset, status toggle, ride history, parent-contact visibility approval).
  - Student management (auto-generated unique Student IDs e.g. `KL20271001`, Bengaluru address/coordinate management, optional Google Geocoding, primary and secondary authorized parent contacts).
  - Parent management (directory, multi-child linking, max 2 active parents per student, revoke links).
  - Van management (registration, model, capacity, driver assignment, status toggle).
  - Route management (stops, student assignment with van-capacity checks, optimization via Google Routes API or Haversine sequence fallback, approval workflow, driver/van assignment, delay alerts).
  - Attendance & ride history, driver rating moderation, driver/route reports, CSV export, and security audit logs.
- **DRIVER** (`/driver`)
  - Dashboard with assigned van, route, ordered stops with assigned student names, live navigation map (Leaflet + OpenStreetMap + OSRM road-following polylines), and ETA/distance cards.
  - `Start Ride` / `Mark School Arrived` / `End Ride` lifecycle with browser Geolocation GPS streaming over REST + WebSocket (`409 Conflict` enforced server-side for GPS updates on completed rides).
  - Student pickup confirmation and school attendance updates (`PICKED_UP` notifies linked parents automatically).
  - Ride history and profile/password settings.
- **PARENT** (`/parent`)
  - Self-registration verified against `Student ID + pre-registered email + 10-digit mobile number` (OTP disabled for registration and additional-child linking per current configuration; immediate JWT sign-in on match).
  - Multi-child overview with school attendance and van pickup status shown separately.
  - Live van tracking and stop ETAs via child-scoped WebSocket updates (stops automatically once the driver ends the ride; other students' names are masked on route stops).
  - Assigned driver profile (contact masked unless approved by Admin) and post-ride 1–5 star ratings with written feedback (one rating per parent per completed ride).
  - In-app and WebSocket notification history with read-tracking and optional Firebase Cloud Messaging (FCM) web push opt-in.

## Technology Stack

| Layer | Technologies |
| --- | --- |
| Frontend | React 19, Vite 6, React Router 7, Axios, `@stomp/stompjs`, `sockjs-client`, Leaflet 1.9, Lucide Icons, Firebase Web SDK |
| Backend | Java 21, Spring Boot 3.4.3, Spring Security, JJWT 0.12.6, Spring WebSocket (STOMP), Spring Data JPA / Hibernate (`validate`), Flyway, Firebase Admin SDK, Spring Mail |
| Database | MySQL 8.0 (`school_van_tracking`, 19 normalized tables) |
| Maps & Routing | **Active:** Leaflet + OpenStreetMap / CARTO Light / Esri Satellite tiles + OSRM road polylines *(no live traffic)*<br>**Optional (billing required):** Google Maps Geocoding API & Routes API (`TRAFFIC_AWARE`) |
| Push & Email | In-app DB + WebSocket STOMP active; FCM push & SMTP email (password-reset OTP) activate when credentials are configured |

## Project Structure

```text
School Van Tracking System/
├── backend/                     # Spring Boot 3.4 API server (Maven, Java 21)
│   ├── src/main/java/           # Controllers, services, security, entities, DTOs, WebSocket
│   └── src/main/resources/      # application*.yml & Flyway V1__initial_schema.sql
├── frontend/                    # React 19 + Vite SPA
│   └── src/                     # Layouts, pages (admin/driver/parent/auth), RouteMapView, API/WS helpers
├── database/
│   ├── README.md                # MySQL setup notes
│   └── schema.sql               # Normalized 19-table schema matching Flyway V1
└── docs/
    ├── ARCHITECTURE.md          # Architecture diagram, ER design, workflows, security
    ├── API.md                   # REST API & WebSocket STOMP reference
    ├── USER_GUIDE.md            # Step-by-step guide for Admin, Driver & Parent
    ├── EXTERNAL_SERVICES_GUIDE.md # OSRM/OSM notes + Google Maps, FCM & SMTP setup
    ├── DEPLOYMENT.md            # Production deployment checklist & runbook
    ├── ROADMAP.md               # Phase-by-phase delivery summary
    └── TEST_REPORT.md           # Automated & live verification record
```

## Database Summary (19 Tables)

`users`, `drivers`, `parents`, `students`, `parent_student`, `vans`, `routes`, `route_stops`, `student_route`, `attendance`, `rides`, `ride_locations`, `notifications`, `notification_logs`, `driver_ratings`, `ride_eta`, `otp_verifications`, `audit_logs`, and `student_code_sequences`.

## Prerequisites

| Tool | Requirement |
| --- | --- |
| Java JDK | 21 (LTS) |
| Apache Maven | 3.9+ |
| Node.js | 20+ (LTS) |
| MySQL Server | 8.0+ |

> **Windows PowerShell note**: If execution policy blocks `npm.ps1`, run `npm.cmd`.

## Local Setup & Run

1. **Database**: Ensure MySQL 8.0 is running and create the `school_van_tracking` database (see [database/README.md](database/README.md)). Flyway executes `V1__initial_schema.sql` automatically on startup; Hibernate validates all 19 tables in `validate` mode.
2. **Backend configuration & start**: Copy `backend/.env.example` to `backend/.env`, set your local MySQL credentials, `JWT_SECRET`, and bootstrap Admin variables (never commit `.env`), then start from `backend/`:
   ```powershell
   cd backend
   mvn spring-boot:run
   ```
   - API base URL: `http://localhost:8080/api`
   - Health check: `http://localhost:8080/api/health`
   - Dev profile loads `backend/.env` automatically via `spring.config.import`.
3. **Frontend configuration & start**: Copy `frontend/.env.example` to `frontend/.env` (optional keys can remain blank to run with OpenStreetMap + OSRM and in-app/WebSocket notifications), then run from `frontend/`:
   ```powershell
   cd frontend
   npm.cmd install
   npm.cmd run dev
   ```
   - Application URL: `http://localhost:5173` (Vite proxies `/api` and `/ws` to `http://localhost:8080`)
   - System health UI: `http://localhost:5173/status`

## Build & Tests

- Backend unit & WebMvc tests: `cd backend && mvn -B test`
- Frontend production build: `cd frontend && npm.cmd run build`

## Documentation Index

- [System Architecture](docs/ARCHITECTURE.md)
- [REST API & WebSocket Reference](docs/API.md)
- [User Guide (Admin, Driver, Parent)](docs/USER_GUIDE.md)
- [External Services Guide](docs/EXTERNAL_SERVICES_GUIDE.md)
- [Production Deployment Guide](docs/DEPLOYMENT.md)
- [Verification & Test Report](docs/TEST_REPORT.md)
- [Development Roadmap](docs/ROADMAP.md)
