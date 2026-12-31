# External Services Configuration Guide

## 1. Active Maps & Road Routing (Default — No API Key Required)
The frontend map component ([RouteMapView.jsx](../frontend/src/components/RouteMapView.jsx)) currently runs with:
- **Leaflet 1.9** map engine with **Street (OpenStreetMap)**, **Light (CARTO)**, and **Satellite (Esri)** layer toggles.
- **OSRM (`router.project-osrm.org`)** public driving route API to render road-following polylines between database stop coordinates, plus distance/duration summaries when no Google encoded polyline is stored on the route.
- Live van marker updates in-place over WebSocket STOMP without reloading map tiles.

### Important Limitations of OpenStreetMap + Public OSRM
- **No live traffic data**: OSRM estimates use road speed profiles rather than real-time congestion.
- **Public demo server rate limits**: `router.project-osrm.org` is intended for development/demo traffic. For production deployment, self-host OSRM, use a commercial OpenStreetMap routing provider, or enable Google Maps Routes API below.
- **Attribution**: Keep OSM/CARTO/Esri attribution visible on rendered maps.

---

## 2. Google Maps Platform (Optional — Billing Account Required)
To enable backend address geocoding, server-side `TRAFFIC_AWARE` waypoint optimization, and encoded Google polylines:

Enable these APIs in a Google Cloud project with billing attached:
1. **Geocoding API** (address → latitude/longitude)
2. **Routes API** (waypoint optimization + traffic-aware ETA + encoded polyline)
3. *(Optional for browser tiles)* **Maps JavaScript API** — note that `RouteMapView.jsx` automatically decodes Google `encodedPolyline` onto Leaflet when present, so adding `GOOGLE_MAPS_SERVER_API_KEY` immediately upgrades route optimization and polylines without changing the frontend map engine. Switching map tiles back to Google Maps JS API would require wiring a billing-enabled `VITE_GOOGLE_MAPS_API_KEY` and adding Google Maps JS loader logic.
4. *(Future multi-van stage)* **Route Optimization API** (capacity, shifts, pickup time windows)

### Key Separation & Restrictions
- **Backend Server Key** (`GOOGLE_MAPS_SERVER_API_KEY` in `backend/.env`):
  - Restrict by **Server IP address**
  - Restrict to **Geocoding API** and **Routes API** only
  - Never expose in React or `VITE_*` variables

### Behavior When Unconfigured
- Route optimization uses a **nearest-neighbor Haversine sequence fallback** and explicitly labels results as non-traffic estimates.
- Geocoding endpoint returns `503 MAPS_KEY_NOT_CONFIGURED`; Admin can enter `lat/lng` coordinates manually.

---

## 3. Firebase Cloud Messaging (FCM — Optional Push Delivery)
1. Create a Firebase project at https://console.firebase.google.com/.
2. **Backend (Admin SDK)**:
   - Project Settings → Service Accounts → Generate new private key.
   - Save JSON outside git (e.g., `backend/secrets/firebase-service-account.json`).
   - Set in `backend/.env`:
     ```env
     FIREBASE_ENABLED=true
     FIREBASE_SERVICE_ACCOUNT_PATH=./secrets/firebase-service-account.json
     ```
3. **Frontend (Web Push)**:
   - Add a Web App in Firebase Console + generate a Web Push VAPID key pair under Cloud Messaging.
   - Set `VITE_FIREBASE_API_KEY`, `VITE_FIREBASE_AUTH_DOMAIN`, `VITE_FIREBASE_PROJECT_ID`, `VITE_FIREBASE_MESSAGING_SENDER_ID`, `VITE_FIREBASE_APP_ID`, and `VITE_FIREBASE_VAPID_KEY` in `frontend/.env`.

### Behavior When Unconfigured
- Notifications are still persisted in MySQL (`notifications`), logged accurately in `notification_logs` (`SKIPPED_NO_TOKEN` when no token/FCM is active), and delivered in real time over WebSocket to logged-in parents.

---

## 4. Password-Reset OTP Email / SMS Delivery
Parent registration and additional-child linking do **not** send OTPs in the current configuration (they verify `Student ID + registered email + 10-digit mobile`). OTP is used for **Forgot Password / Reset Password** only.

- **Local dev (`OTP_DELIVERY_MODE=dev_log`)**: CSPRNG 6-digit OTPs are BCrypt-hashed in MySQL and logged only to the Spring Boot server console (`[DEV OTP]`). OTPs are never returned in API responses.
- **Production (`OTP_DELIVERY_MODE=smtp`)**: Set `SMTP_HOST`, `SMTP_PORT`, `SMTP_USERNAME`, `SMTP_PASSWORD`, and `SMTP_FROM_EMAIL` in backend environment variables (or integrate an SMS provider in `OtpService.deliverOtp`).
