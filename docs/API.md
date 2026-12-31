# REST API & WebSocket Documentation

Base URL (local dev): `http://localhost:8080/api` (proxied from `http://localhost:5173/api`).
Protected routes require `Authorization: Bearer <JWT>`.
Mobile numbers accept 10-digit local format (12-digit `91XXXXXXXXXX` values are normalized server-side to 10 digits).

## Public & Health
| Method | Path | Purpose |
| --- | --- | --- |
| `GET` | `/api/health` | Service & MySQL connectivity check (`200 UP` or `503 DEGRADED`, reports `phase: "1.0.0"`) |

## Authentication (`/api/auth`)
| Method | Path | Auth | Purpose |
| --- | --- | --- | --- |
| `POST` | `/api/auth/login` | Public (rate limited) | Single login for `ADMIN` / `DRIVER` / `PARENT` by email or 10-digit mobile; returns JWT + user summary |
| `POST` | `/api/auth/register-parent` | Public (rate limited) | Verifies `studentCode + email + mobile` against pre-registered authorized parent contact and creates/activates the parent account immediately (no OTP required); returns `AuthResponse` with JWT |
| `POST` | `/api/auth/verify-otp` | Public (rate limited) | Legacy OTP verification endpoint retained for compatibility |
| `POST` | `/api/auth/forgot-password` | Public (rate limited) | Generates hashed 6-digit password reset OTP (generic response prevents user enumeration) |
| `POST` | `/api/auth/reset-password` | Public (rate limited) | Resets password after valid password-reset OTP |
| `GET` | `/api/auth/me` | Any authenticated | Returns current user profile |
| `PUT` | `/api/auth/profile` | Any authenticated | Updates name, mobile number, and optional parent address |
| `POST` | `/api/auth/change-password` | Any authenticated | Changes password after verifying current password |

## Admin (`/api/admin/**` — `ROLE_ADMIN`)
| Method | Path | Purpose |
| --- | --- | --- |
| `GET` | `/api/admin/dashboard` | System KPI counts & external service readiness flags (`googleMapsConfigured`, `firebaseEnabled`, etc.) |
| `POST/GET` | `/api/admin/drivers` | Create driver (auto-generates one-time temp password if blank) / list drivers |
| `PUT` | `/api/admin/drivers/{id}` | Update driver profile & parent-contact approval |
| `PATCH` | `/api/admin/drivers/{id}/status` | Activate / deactivate driver |
| `POST` | `/api/admin/drivers/{id}/reset-password` | Admin reset driver password |
| `GET` | `/api/admin/drivers/{id}/rides` | Driver ride history |
| `POST/GET` | `/api/admin/students` | Create student (auto `KL2027XXX` ID) / list students |
| `PUT` | `/api/admin/students/{id}` | Update / deactivate student |
| `POST` | `/api/admin/students/{id}/geocode` | Geocode pickup & drop-off via Google Geocoding API (returns `503` if server key is unset) |
| `GET` | `/api/admin/parents` | List parents with linked children |
| `POST` | `/api/admin/parents/link` | Link parent to student (max 2 active parents per student) |
| `DELETE` | `/api/admin/parents/links/{linkId}` | Revoke parent-student association |
| `GET/POST/PUT` | `/api/admin/vans`, `/api/admin/vans/{id}` | Register/update van & assign driver |
| `GET/POST` | `/api/admin/routes` | List / create routes (each stop includes `assignedStudents` for Admin) |
| `POST/DELETE` | `/api/admin/routes/{id}/stops`, `/{stopId}` | Add / delete stops |
| `POST` | `/api/admin/routes/{id}/students` | Assign students (enforces van capacity) |
| `POST` | `/api/admin/routes/optimize` | Optimize stop sequence (`TRAFFIC_AWARE` Google Routes API if key configured, otherwise clearly labeled Haversine sequence estimate) |
| `POST` | `/api/admin/routes/{id}/approve` | Approve route before driver rides |
| `POST` | `/api/admin/routes/{id}/assign` | Assign van & driver to route |
| `POST` | `/api/admin/routes/{id}/delay-alert` | Broadcast delay/change alert to linked parents |
| `GET/POST` | `/api/admin/attendance` | View / mark school & van pickup attendance |
| `GET` | `/api/admin/rides` | Full ride history (used by Admin Live Tracking selector) |
| `GET` | `/api/admin/ratings` | All ratings |
| `PATCH` | `/api/admin/ratings/{id}/moderate` | Moderate rating & recalculate driver average |
| `GET` | `/api/admin/reports/drivers`, `/routes`, `/drivers/csv` | Driver/route reports & formula-safe CSV export |
| `GET` | `/api/admin/audit-logs` | Recent security & admin audit trail |

## Driver & Rides (`/api/driver/**`, `/api/rides/**`, `/api/attendance/**`)
| Method | Path | Auth | Purpose |
| --- | --- | --- | --- |
| `GET` | `/api/driver/dashboard` | `DRIVER` | Profile, assigned van/route (stops include `assignedStudents`), active ride, `activeRideEtas`, `etaDisclaimer`, students |
| `GET` | `/api/driver/route`, `/students`, `/rides` | `DRIVER` | Route, assigned student list, ride history |
| `POST` | `/api/rides/start` | `DRIVER` | Validates approved assigned route & van, creates `ACTIVE` ride, notifies linked parents |
| `POST` | `/api/rides/location` | `DRIVER` | Ingests GPS ping (returns `409 Conflict` `RIDE_NOT_ACTIVE` if ride is `COMPLETED`/inactive), refreshes stop ETAs & deduplicated alerts, broadcasts STOMP update |
| `POST` | `/api/rides/end` | `DRIVER` | Marks `COMPLETED`, blocks further GPS pings, notifies parents, unlocks ratings |
| `POST` | `/api/rides/{id}/school-arrived` | `DRIVER` | Sends `SCHOOL_ARRIVED` alert to linked parents |
| `GET` | `/api/rides/{id}/summary` | Authorized role | Ride summary (ownership checked) |
| `POST` | `/api/attendance` | `ADMIN` / `DRIVER` | Mark school attendance & van pickup (`PICKED_UP` notifies linked parents) |

## Parent (`/api/parent/**` — `ROLE_PARENT`, ownership verified)
| Method | Path | Purpose |
| --- | --- | --- |
| `GET` | `/api/parent/dashboard` | Parent summary, unread notification count, linked children |
| `GET` | `/api/parent/children` | Linked children list |
| `GET` | `/api/parent/children/{id}/tracking` | Live tracking snapshot (`trackingActive: false` when completed; `stops[].assignedStudents` privacy-masked so parents see only their own child on their own stop) |
| `GET` | `/api/parent/children/{id}/attendance` | Child school + van pickup history |
| `GET` | `/api/parent/children/{id}/rides` | Child route ride history |
| `GET` | `/api/parent/children/{id}/driver` | Driver profile (contact masked unless approved by Admin) & visible reviews |
| `POST` | `/api/parent/children/link-request` | Links an additional child immediately when `studentCode + email + mobile` matches authorized contact (no OTP required) |
| `GET` | `/api/parent/notifications` | In-app notification history |
| `PATCH` | `/api/parent/notifications/{id}/read` | Mark single notification read |
| `POST` | `/api/parent/notifications/read-all` | Mark all notifications read |
| `POST` | `/api/parent/fcm-token` | Register/update browser/mobile FCM token |
| `POST` | `/api/parent/ratings` | Submit 1–5 star rating for completed ride (1 per parent per ride) |

## WebSocket / STOMP (`/ws`)
- Handshake endpoint: `/ws` (SockJS & native WebSocket).
- **CONNECT** header must contain `Authorization: Bearer <JWT>`.
- Authorized subscriptions (enforced by `StompAuthChannelInterceptor`):
  - `/topic/admin/rides` — `ADMIN` only
  - `/topic/rides/{rideId}` — `ADMIN`, assigned `DRIVER`, or `PARENT` linked to an active student on that route
  - `/user/queue/notifications` — authenticated user's own real-time notifications
