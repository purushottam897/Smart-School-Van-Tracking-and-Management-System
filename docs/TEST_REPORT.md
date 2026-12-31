# Verification & Test Report

Executed live against:
- **Backend**: Spring Boot 3.4.3 / Java 21 (`http://localhost:8080`, `phase: "1.0.0"`)
- **Frontend**: React 19 + Vite 6.4.6 (`http://localhost:5173`, proxying `/api` and `/ws`)
- **Database**: MySQL 8.0.46 (`school_van_tracking`, 19 tables via Flyway `V1`)

## 1. Automated Build & Unit Tests
| Suite | Command | Result |
| --- | --- | --- |
| Backend Maven compile + tests | `mvn -B test` | **PASS** — `82` Java source files compiled, `6/6` tests passed (`DomainSecurityUnitTest` `3/3`, `HealthControllerTest` `3/3`), `0` failures |
| Frontend production bundle | `npm.cmd run build` | **PASS** — `2,463` modules transformed (`dist/assets/index-9-QzrM5M.css` `32.60 kB`, `dist/assets/index-CNDV9NH6.js` `782.89 kB` — Vite >500 kB chunk-size warning only) |
| Hibernate schema validation | Spring Boot startup (`ddl-auto: validate`) | **PASS** — all `19` JPA entities matched MySQL 8.0.46 `V1__initial_schema.sql` with `0` mismatches |

> **Bug caught & fixed during testing:** `DomainSecurityUnitTest.parentContactVerificationMatchesPrimaryAndSecondarySafely` caught that `AuthService.matchesAuthorizedParent` normalized the stored student parent mobile number without normalizing the incoming raw mobile argument. Fixed in `AuthService.java` (and normalized `mobileNumber` in `updateProfile`).

## 2. Live Non-Destructive Multi-Role Verification (35 Assertions)
Executed against the preserved Bengaluru dataset (`12` students `KL20271001–1012`, `3` drivers, `22` parents / `24` active links, `3` vans, `3` approved routes):

| Area | Verified Result |
| --- | --- |
| Health & Frontend Routes | **PASS** — Backend `/api/health` (`UP`, `database=UP`, `phase=1.0.0`), Vite proxy `/api/health` (`UP`), `/login`, `/register-parent`, `/status` all returned HTTP `200` |
| Invalid Login | **PASS** — HTTP `401` |
| Admin Role | **PASS** — Login (`role=ADMIN`), KPIs (`12` students, `3` active drivers, `22` verified parents, `3` active vans, `3` active routes), routes/stops include `assignedStudents`, driver/route reports, CSV export (`200`), audit logs (`200`) |
| Driver Role & RBAC | **PASS** — Login (`rajesh.driver@schoolvan.local`), blocked from `/api/admin/students` (`403`), dashboard stops include `assignedStudents` |
| Parent Role, Privacy & Linking | **PASS** — Login with 10-digit mobile (`9845100001`), linked to 2 siblings (`KL20271001`, `KL20271002`), blocked from unlinked student `1003` (`403`), stop list masks other students' names, assigned driver profile loads, unauthorized `link-request` rejected (`400`) |
| Ride Lifecycle & GPS Guard (Route `RT-EAST-1002`, temporary ride cleaned up afterward) | **PASS** — `Start Ride` (`ACTIVE`), GPS ping accepted while active, duplicate ping accepted cleanly, Admin sees active ride for live map, Parent sees `trackingActive=true`, deduplicated `RIDE_STARTED` notification (`count=1`), `End Ride` (`COMPLETED`), post-end GPS rejected (`409 Conflict`), Parent `trackingActive=false` after completion |
| Rating Restrictions & Aggregation | **PASS** — Driver self-rating blocked (`403`), Parent rating saved (`200`), duplicate parent rating blocked (`409 Conflict`), driver average recalculated (`5.00`, `count=1`) |

*(All temporary smoke-test rows for ride `id=3` were removed afterward and driver `1002` rating reset to `0.00 / 0`; pre-existing records including active rides `1` and `2` were preserved.)*

## 3. Not Live-Verified (Requires External Credentials / Manual Browser & Device QA)
- **Google Maps Platform APIs** (Geocoding API, `TRAFFIC_AWARE` Routes API, Maps JS tiles): Code exists in `GoogleMapsService.java` (backend); `GOOGLE_MAPS_SERVER_API_KEY` and `VITE_GOOGLE_MAPS_API_KEY` are currently empty (billing required). Active maps render via **Leaflet + OpenStreetMap + OSRM** (no live traffic data).
- **Firebase Cloud Messaging (FCM) push delivery**: Implemented in `NotificationService.java` and `firebaseClient.js`; `FIREBASE_ENABLED=false` and `VITE_FIREBASE_*` keys are empty. In-app + WebSocket alerts are active.
- **SMTP password-reset OTP delivery**: Implemented via `JavaMailSender`; local dev runs in `OTP_DELIVERY_MODE=dev_log`.
- **Interactive visual browser check & physical mobile GPS test**: Confirm responsive UI rendering, Leaflet tile loading, and browser Geolocation streaming on a real phone/browser at `http://localhost:5173`.
