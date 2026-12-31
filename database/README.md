# MySQL 8.0 Database Setup (Phase 1)

## Option A — Let Spring Boot + Flyway create tables automatically (Recommended)
1. Create the dedicated database user (avoid running the app as `root`):
   ```sql
   CREATE DATABASE IF NOT EXISTS school_van_tracking
     CHARACTER SET utf8mb4
     COLLATE utf8mb4_unicode_ci;

   CREATE USER IF NOT EXISTS 'schoolvan_app'@'localhost' IDENTIFIED BY 'change_me_strong_password';
   GRANT ALL PRIVILEGES ON school_van_tracking.* TO 'schoolvan_app'@'localhost';
   FLUSH PRIVILEGES;
   ```
2. Set `DB_USERNAME` and `DB_PASSWORD` in `backend/.env` (or environment variables).
3. Start Spring Boot — Flyway automatically applies `backend/src/main/resources/db/migration/V1__initial_schema.sql`.

## Option B — Run the standalone schema script directly
```powershell
& "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -u root -p < database\schema.sql
```
> Keep `database/schema.sql` in sync with `backend/src/main/resources/db/migration/V1__initial_schema.sql`. Future schema changes should be added as `V2__*.sql`, `V3__*.sql`, etc.
