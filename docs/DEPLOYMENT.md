# Production Deployment Guide

## 1. MySQL 8.0 Production Database
- Provision a managed MySQL 8.0 instance with TLS/SSL required.
- Create a least-privilege application account (do NOT use `root`):
  ```sql
  CREATE DATABASE school_van_tracking CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
  CREATE USER 'schoolvan_app'@'%' IDENTIFIED BY '<strong-random-password>';
  GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, INDEX, REFERENCES, DROP ON school_van_tracking.* TO 'schoolvan_app'@'%';
  FLUSH PRIVILEGES;
  ```
- Flyway runs `V1__initial_schema.sql` on startup; Hibernate validates schema (`ddl-auto: validate`).

## 2. Spring Boot Backend
Set environment variables (never commit `.env` or keys):
```env
SPRING_PROFILES_ACTIVE=prod
SERVER_PORT=8080
DB_HOST=<mysql-host>
DB_PORT=3306
DB_NAME=school_van_tracking
DB_USERNAME=schoolvan_app
DB_PASSWORD=<strong-password>
CORS_ALLOWED_ORIGINS=https://vans.yourschool.edu
JWT_SECRET=<base64-encoded-384bit-or-256bit-random-secret>
BOOTSTRAP_ADMIN_EMAIL=admin@yourschool.edu
BOOTSTRAP_ADMIN_MOBILE=XXXXXXXXXX
BOOTSTRAP_ADMIN_PASSWORD=<strong-initial-password>
# Password-reset OTP email delivery (parent registration does not require OTP)
OTP_DELIVERY_MODE=smtp
SMTP_HOST=<smtp-host>
SMTP_PORT=587
SMTP_USERNAME=<smtp-user>
SMTP_PASSWORD=<smtp-pass>
SMTP_FROM_EMAIL=no-reply@yourschool.edu
GOOGLE_MAPS_SERVER_API_KEY=<ip-restricted-server-key>
FIREBASE_ENABLED=true
FIREBASE_SERVICE_ACCOUNT_PATH=/etc/secrets/firebase-service-account.json
```
Build & run:
```bash
cd backend
mvn -B clean package -DskipTests
java -jar target/school-van-tracking-backend-1.0.0.jar
```
Place behind a reverse proxy (Nginx / Caddy / Cloud Load Balancer) terminating **HTTPS / WSS**. Forward `X-Forwarded-For` for rate limiting and audit logs.

## 3. React Frontend
Set production build-time vars (`frontend/.env.production`):
```env
VITE_API_BASE_URL=https://api.vans.yourschool.edu/api
VITE_WS_URL=https://api.vans.yourschool.edu/ws
VITE_GOOGLE_MAPS_API_KEY=<http-referrer-restricted-browser-key>
VITE_FIREBASE_API_KEY=...
VITE_FIREBASE_AUTH_DOMAIN=...
VITE_FIREBASE_PROJECT_ID=...
VITE_FIREBASE_MESSAGING_SENDER_ID=...
VITE_FIREBASE_APP_ID=...
VITE_FIREBASE_VAPID_KEY=...
```
Build & deploy `frontend/dist/` to Nginx, Vercel, Netlify, or Cloudflare Pages with SPA fallback routing (`/* -> /index.html`).

## 4. Pre-Launch Security Checklist
- Change/rotate bootstrap admin password immediately after first login.
- Confirm `SPRING_PROFILES_ACTIVE=prod` (enforces `useSSL=true&requireSSL=true`).
- Confirm `OTP_DELIVERY_MODE=smtp` (never `dev_log` in production).
- Confirm HTTPS & WSS enabled end-to-end.
- Confirm separate restricted Google Maps keys if enabling Google Geocoding/Routes APIs.
- If using OpenStreetMap + OSRM in production, self-host OSRM or use a commercial routing provider rather than the public `router.project-osrm.org` demo server.
- Schedule automated daily MySQL backups and monitor `audit_logs`.
- For horizontal multi-instance scaling, replace in-memory `RateLimitService` and simple STOMP broker with Redis/RabbitMQ.
