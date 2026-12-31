# User Guide — Admin, Driver & Parent

Access the unified portal at `http://localhost:5173/login` (or your deployed HTTPS domain). All roles share one sign-in page and are automatically routed to their authorized dashboard after authentication.

Mobile numbers use a **10-digit format** (no country prefix required).

---

## 1. Administrator Guide (`/admin`)

1. **Dashboard Overview**
   - Review system KPIs (students, drivers, parents, vans, routes, active rides) and external service status badges (`Live Map: OpenStreetMap + OSRM`, `Google Routes API`, `FCM Push`).
   - Monitor **Active Rides & Live Tracking**: select any active ride to view the live van marker, road-following route, and stop ETAs in real time over WebSocket.
2. **Drivers** (`/admin/drivers`)
   - Create driver accounts with full name, email, 10-digit mobile, license details, experience, and address. Leave password blank to auto-generate a one-time temporary password shown once after creation.
   - Toggle **Approve showing driver email & mobile number to linked parents** if you want parents to see direct contact details.
   - Edit profiles, reset passwords, view ride history, or deactivate/reactivate accounts (drivers cannot create other driver accounts).
3. **Students** (`/admin/students`)
   - Add students; the system generates a unique Student ID (e.g., `KL20271001`).
   - Enter pickup/drop-off addresses and coordinates (or click **Geocode** when `GOOGLE_MAPS_SERVER_API_KEY` is configured).
   - Register **Primary Parent** and optional **2nd Authorized Parent** email and 10-digit mobile numbers. Parent self-registration and additional-child linking validate against these records.
4. **Parents** (`/admin/parents`)
   - Inspect registered parents, verification/FCM status, and linked children.
   - Manually link a parent to an additional student (up to 2 active parents per student) or revoke an incorrect link.
5. **Vans** (`/admin/vans`)
   - Register vehicles with registration number, model, seating capacity, and assigned driver; activate or deactivate vehicles.
6. **Routes & Maps** (`/admin/routes`)
   - Create routes, add/remove ordered stops, assign students (respects van capacity), and generate stop sequences via **Optimize Route** (uses Google Routes API `TRAFFIC_AWARE` when keyed, otherwise Haversine sequence fallback).
   - Inspect the rendered road-following route on the map, click **Approve Route**, assign the van and driver, and broadcast optional delay alerts to linked parents.
7. **Attendance & Rides** (`/admin/attendance`)
   - View or update daily **school attendance** separately from **van pickup status**, and inspect the full ride log across all vans.
8. **Ratings** (`/admin/ratings`)
   - Review parent feedback submitted after completed rides. Hide inappropriate reviews to exclude them from a driver's average rating.
9. **Reports & Audit** (`/admin/reports`)
   - Review driver performance and route utilization reports, download **Driver Report CSV**, and inspect security audit logs.

---

## 2. Driver Guide (`/driver`)

1. **Dashboard & Live Map** (`/driver`)
   - Confirm assigned van registration, route code, ordered stops (with assigned students), distance, and ETA.
   - Use map controls to switch between **Street / Light / Satellite** tiles, **Fit Route**, or **Recenter Van**; click any stop marker to inspect stop number, address, students, and ETA.
2. **Start Ride**
   - Click **Start Ride** (enabled only when an `APPROVED` route is assigned).
   - Grant browser location permission when prompted so GPS updates stream to the backend (note: browsers require `localhost` or `HTTPS` for Geolocation).
   - Linked parents automatically receive a ride-started alert and can track the van live.
3. **Students & Attendance** (`/driver/students`)
   - Mark each assigned student **Picked Up**, **Dropped Off**, or **Absent**. Marking **Picked Up** notifies that student's linked parents automatically.
4. **School Arrival & End Ride**
   - Click **Mark School Arrived** when reaching the school campus (notifies linked parents).
   - Click **End Ride** and confirm. GPS tracking stops immediately, the backend rejects any further GPS pings (`409 Conflict`), live tracking closes for parents, and post-ride ratings unlock.
5. **Ride History & Profile** (`/driver/history`, `/driver/profile`)
   - Review completed/past rides, update mobile number, or change your password.

---

## 3. Parent Guide (`/parent`)

1. **Register Account** (`/register-parent`)
   - Enter the **Student ID** provided by the school, your full name, **pre-registered email**, **10-digit mobile number**, and a password (minimum 8 characters).
   - Student ID alone never grants access; email and mobile must match the administrator's authorized contact record. Once verified, you are signed in immediately.
2. **Overview & Multi-Child Linking** (`/parent`)
   - View every linked child's route, van, driver, live ride status, and separate school vs. van pickup attendance.
   - Click **+ Link Another Child** to add siblings using their Student ID and your registered 10-digit mobile number (email must match the signed-in account and authorized record).
   - Click **Enable Push Alerts** only if Firebase Web Push has been configured for the deployment; otherwise alerts remain available in real time inside the portal.
3. **Live Tracking & ETA** (`/parent/tracking`)
   - Select a child to see live van position, road-following route, upcoming stops, remaining distance, and estimated arrival time while a ride is `ACTIVE`.
   - Other students' names are never displayed on your map or stop list.
   - Tracking stops automatically when the driver clicks **End Ride**. All ETAs are estimates that may vary with traffic or delays.
4. **Driver Profile & Ratings** (`/parent/driver`)
   - View assigned driver details, van registration, average rating, and approved contact details (hidden until approved by Admin).
   - After a ride completes, submit a **1–5 star rating** and optional written feedback (one review per parent per completed ride).
5. **Attendance & Notifications** (`/parent/attendance`, `/parent/notifications`)
   - Check daily school attendance vs. van boarding history.
   - Receive real-time ride-start, approaching (~10 min / ~5 min), arrival, pickup, school-arrival, delay, and completion notifications; mark individual items or all items as read.
6. **Password Reset** (`/forgot-password`)
   - Request a 6-digit password reset OTP via email (delivered via SMTP in production, or server log in local dev mode).
