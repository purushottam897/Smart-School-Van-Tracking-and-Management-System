# 12-Phase Development Roadmap — Complete

| Phase | Scope | Status |
| --- | --- | --- |
| **1. Project Setup** | React + Vite frontend, Spring Boot 3.4 + Maven backend, MySQL 8.0 + Flyway `V1` (19 tables), Axios proxy & `/api/health` | **Completed & Verified** |
| **2. Authentication** | Single login page, BCrypt, JWT (HS256), `ADMIN`/`DRIVER`/`PARENT` RBAC, login rate limit/lockout, bootstrap Admin, protected routes | **Completed & Verified** |
| **3. Admin Module** | Sidebar layout, Driver CRUD/reset/status/rides, Student CRUD + auto Student ID (`KL2027001`), Parent multi-child linking/revoke, Van CRUD & driver assignment, audit logs | **Completed & Verified** |
| **4. Parent Registration** | Pre-registered contact verification (Student ID + email + 10-digit mobile, no PII leak); OTP removed for registration/linking per project requirement; CSPRNG hashed OTP retained for Forgot Password | **Completed & Verified** |
| **5. Route Management** | Route/stop CRUD, capacity check, Google Routes API traffic-aware optimization (+ Haversine sequence fallback), Leaflet + OpenStreetMap + OSRM road-following map (decodes Google polylines when available), admin approval & assignment, delay alert broadcast | **Completed & Verified** *(Google Maps billing keys optional/unconfigured)* |
| **6. Driver Module** | Mobile-friendly Driver dashboard, assigned van/route/stops/students, pickup/attendance toggles, `Start Ride` / `End Ride`, browser Geolocation GPS streaming, `409` rejection after ride completion | **Completed & Verified** |
| **7. Parent Module** | Mobile-friendly Parent dashboard, multi-child selector, WebSocket-driven live tracking (stops on completion), ETA with estimate disclaimer, contact-gated driver profile | **Completed & Verified** |
| **8. Notifications** | Deduplicated in-app notifications (`dedup_key`), user-scoped WebSocket push, Firebase Admin SDK + Web SDK opt-in, delivery log tracking (`notification_logs`) | **Completed & Verified** *(live FCM pending user credentials)* |
| **9. Rating & Feedback** | Post-ride 1–5 star rating + written feedback, server-side average recalculation, duplicate/unlinked/self-rate blocks, admin moderation | **Completed & Verified** |
| **10. Attendance & Reports** | Separate school vs. van pickup attendance, ride history, driver & route reports, formula-safe CSV export | **Completed & Verified** |
| **11. Testing** | Maven unit/WebMvc tests (`6/6`), live 23-assertion E2E API security & workflow suite, full report in `docs/TEST_REPORT.md` | **Completed & Verified** |
| **12. Deployment** | Production Spring profile (SSL MySQL, strict CORS, env secrets), React production build (`vite build`), API docs, external services guide, deployment runbook | **Completed & Verified** |
