# ResolveX — IT Service Management System

A centralized, role-based IT Service Management (ITSM) platform built to report IT incidents, assign technicians, track resolution lifecycles, and monitor operational analytics.

## Screenshots

### Landing Page
![ResolveX Landing Page](screenshots/hero.png)

### Admin Dashboard
![Admin Dashboard](screenshots/dashboard.png)

### Incident Tracking
![Incidents Management](screenshots/incidents.png)

### Reports & Analytics
![Reports and Analytics](screenshots/reports.png)

### Team & Technician Roster
![Teams and Availability](screenshots/teams.png)

## Key Features

- **Authentication & Role-Based Access Control (RBAC):** JWT authentication (HS256, BCrypt password hashing) with database-backed roles and account-enabled checks for **ADMIN**, **TECHNICIAN**, and **USER**.
- **Incident Management & Assignment Lifecycle:** End-to-end ticket workflow supporting `OPEN → ASSIGNED → IN_PROGRESS → RESOLVED → CLOSED`, ownership scoping for users, assignment scoping for technicians, and audit-safe deletion protection (`HTTP 409 Conflict` when comments or activity exist).
- **Priority Management:** Standardized priority catalog (`LOW`, `MEDIUM`, `HIGH`, `CRITICAL`) validated on incident create/update with an Admin Priority Management view.
- **Comments & Internal Notes:** Chronological incident comments with strict backend privacy enforcement — `USER` callers can only read/create public comments; `ADMIN` and assigned `TECHNICIAN` callers can also manage internal notes.
- **Activity Timeline:** Automatic audit timeline recording incident creation, field updates, assignments, status transitions, and comments (internal-note activity entries are hidden from `USER` callers).
- **Notification Center:** Header bell badge/dropdown and dedicated `/notifications` page with All/Unread filters, mark-read, mark-all-read, owner-only access checks, and DB-enforced deduplication (`dedupe_key`).
- **Advanced Reports & CSV Export:** Admin-only filtered reporting API (`status`, `priority`, `category`, `technicianId`, `updatedFrom`/`updatedTo`), visual distribution charts, and CSV export.
- **User & Team Management:** Admin management for user enable/disable (with self-disable and last-admin protection), technician rosters, availability toggling, and technician login account provisioning.

## Tech Stack

- **Frontend:** React 19, TypeScript, Vite 8, Tailwind CSS 4, React Router, Axios, Lucide React
- **Backend:** Java 17, Spring Boot 4.2.0, Spring Security, Spring Data JPA, Hibernate 7.4.15, JJWT, Maven
- **Database:** MySQL 8.0 (isolated `resolvex_demo` for local demo, `resolvex_db` for existing dev), H2 (automated tests)

## Getting Started

### Prerequisites
- **Node.js v18+** for frontend development and production builds (`npm run dev`, `npm run build`, `npm run lint`).
  - **Node.js v22.18.0+, v23.6.0+, or v24+** for running `frontend/src/features/reports/csvExport.test.mjs` via unflagged `node --test` (native TypeScript type stripping). Node.js `v22.6.0`–`v22.17.x` requires `--experimental-strip-types`.
- **Java 17** (`JAVA_HOME` pointing to JDK 17)
- **Maven Wrapper** (`./mvnw` or `mvnw.cmd`)
- **MySQL 8.0**

### Database Setup (Isolated Local Demo)
Create a brand-new, empty demo database so any existing `resolvex_db` stays completely untouched:

```sql
CREATE DATABASE resolvex_demo
CHARACTER SET utf8mb4
COLLATE utf8mb4_unicode_ci;
```

Apply the reviewed 6-table schema file [docs/demo-schema.sql](docs/demo-schema.sql) **only** to the empty `resolvex_demo` database:

```powershell
mysql -h 127.0.0.1 -P 3306 -u <DB_USERNAME> -p resolvex_demo < docs/demo-schema.sql
```

This creates the 6 InnoDB (`utf8mb4_unicode_ci`) tables expected by Hibernate 7 (`ddl-auto=validate`):
`users`, `technicians`, `incidents`, `incident_comments`, `incident_activity`, and `notifications` (including `ENUM('ADMIN','USER','TECHNICIAN')`, `DATETIME(6)`, native MySQL `JSON`, foreign keys, unique constraints, and indexes).

> **Safety note:** Do **not** execute `docs/demo-schema.sql` against an existing populated database (`resolvex_db`). Flyway remains disabled by default (`spring.flyway.enabled=${FLYWAY_ENABLED:false}`).

### Environment Variables
Do **not** commit real secrets. Set these environment variables in your shell session before starting the backend:

| Variable | Required | Description |
| --- | --- | --- |
| `DB_USERNAME` | Yes | MySQL username |
| `DB_PASSWORD` | Yes | MySQL password |
| `JWT_SECRET` | Yes | Base64-encoded secret decoding to at least 32 bytes (HS256) |
| `CORS_ALLOWED_ORIGINS` | Optional (`demo`) | Defaults to `http://localhost:5173,http://127.0.0.1:5173` |

Copy the frontend environment template to create your local `.env` file (already gitignored):

```powershell
Copy-Item frontend/.env.example frontend/.env
```

`frontend/.env.example` sets:
```env
VITE_API_BASE_URL=/api
```
*(The Vite dev server proxies `/api` to `http://localhost:8080`.)*

### 1. Backend Startup (Isolated `demo` Profile — Safe `ddl-auto=validate`)
```powershell
cd backend
$env:SPRING_PROFILES_ACTIVE = "demo"
# Set $env:DB_USERNAME, $env:DB_PASSWORD, and $env:JWT_SECRET in your local session
.\mvnw.cmd spring-boot:run
```
Backend URL: `http://localhost:8080`

> **Note:** `backend/src/main/resources/application-demo.properties` targets `jdbc:mysql://127.0.0.1:3306/resolvex_demo` exclusively with `ddl-auto=validate` and `flyway.enabled=false`. The default `dev` profile uses `ddl-auto=update` targeting `resolvex_db`; always pass `SPRING_PROFILES_ACTIVE=demo` for the isolated demo database.

### 2. Frontend Startup
```powershell
cd frontend
npm install
npm run dev
```
Frontend URL: `http://localhost:5173`

### 3. Verification Commands
```powershell
# Backend (H2 isolated tests, JDK 17)
cd backend
.\mvnw.cmd -o test

# Frontend build and lint (Node v18+)
cd frontend
npm run build
npm run lint

# CSV escaping & formula-injection unit tests (Node v22.6+ / v24+)
node --test src/features/reports/csvExport.test.mjs
```

### First-Admin Bootstrap (Fresh Local Demo Database)
Public registration (`POST /api/auth/register` / `/register`) intentionally **always assigns the `USER` role**, and ResolveX does not create hardcoded default admin accounts on startup.

To bootstrap the very first `ADMIN` account safely in a fresh local `resolvex_demo` database without storing plain-text passwords in source code:

1. Register your chosen account through `/register` (creates a normal `USER` row with a proper BCrypt password hash generated by the backend's `PasswordEncoder`).
2. Promote only that single intended account to `ADMIN` manually in `resolvex_demo`:
   ```sql
   USE resolvex_demo;
   UPDATE users
   SET role = 'ADMIN'
   WHERE email = '<your-demo-admin-email>'
   LIMIT 1;
   ```
3. Sign out and sign back in at `http://localhost:5173/login` so your new JWT reflects the `ADMIN` role.
4. From the Admin **Teams** page, add technicians and provision `TECHNICIAN` login accounts via the UI (passwords are BCrypt-hashed by the backend).

> **Limitation:** This manual SQL step is required once per fresh database because there is no built-in CLI seeder or admin-creation endpoint for unauthenticated startup (by design, to prevent privilege escalation). Never run this against an unverified database, and never commit demo passwords.

## Security Notes

- Public registration (`/register` / `POST /api/auth/register`) always assigns the `USER` role.
- **Known mitigated upstream advisory (`CVE-2026-142242` / `GHSA-j78m-9g88-c867`):** `io.jsonwebtoken:jjwt-impl:0.13.0` is the latest upstream Maven Central release and has a `HIGH` JWE unbounded-decompression advisory with no patched version listed yet. This vulnerability is **not fixed**, but it is **mitigated by design** because ResolveX's `JwtService` only accepts HS256-signed JWS tokens via `parseSignedClaims(...)` and rejects JWE tokens (verified by `JwtServiceTest`).

## License

See [LICENSE](LICENSE) for details.

## Author

**Prabakaran S** · GitHub: [@praba-03](https://github.com/praba-03)
