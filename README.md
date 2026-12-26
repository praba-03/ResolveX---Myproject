# ResolveX

A full-stack, role-based **IT Service Management (ITSM)** platform for reporting IT incidents, assigning technicians, enforcing controlled resolution lifecycles, tracking audit timelines, managing notifications, and generating filtered operational reports.

![React](https://img.shields.io/badge/React-19.3-61DAFB?style=flat-square&logo=react&logoColor=0B1220)
![TypeScript](https://img.shields.io/badge/TypeScript-6.0-3178C6?style=flat-square&logo=typescript&logoColor=white)
![Vite](https://img.shields.io/badge/Vite-8.4-646CFF?style=flat-square&logo=vite&logoColor=white)
![Tailwind CSS](https://img.shields.io/badge/Tailwind_CSS-4.3-06B6D4?style=flat-square&logo=tailwindcss&logoColor=white)
![Java](https://img.shields.io/badge/Java-17-ED8B00?style=flat-square&logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-4.2.0-6DB33F?style=flat-square&logo=springboot&logoColor=white)
![Spring Security](https://img.shields.io/badge/Spring_Security-JWT_RBAC-6DB33F?style=flat-square&logo=springsecurity&logoColor=white)
![MySQL](https://img.shields.io/badge/MySQL-8.0-4479A1?style=flat-square&logo=mysql&logoColor=white)
![H2](https://img.shields.io/badge/Tests-H2_In--Memory-1E3A8A?style=flat-square)
![License](https://img.shields.io/badge/License-MIT-0F766E?style=flat-square)

---

## Project Overview

ResolveX models a real-world internal IT helpdesk workflow across three distinct roles: **ADMIN**, **TECHNICIAN**, and **USER**. Users report incidents and follow updates through public comments and notifications; administrators triage tickets, manage technician rosters, enable or disable accounts, and export filtered reports; technicians work assigned tickets through a validated status lifecycle and record internal troubleshooting notes that stay hidden from end users on the backend.

This repository is a local/portfolio full-stack project tested against an isolated MySQL demo database (`resolvex_demo`) and automated in-memory H2 integration tests. It is **not** deployed to production.

---

## Screenshots

All seven screenshots below were captured from the running desktop UI (`1440px` wide) using synthetic `@example.com` demo data.

### Landing Page
![ResolveX Landing Page](screenshots/landing-page.png)

### Admin Dashboard
![ResolveX Admin Dashboard](screenshots/admin-dashboard.png)

### Incident List
![ResolveX Incident List](screenshots/incident-list.png)

### Incident Details, Comments & Activity Timeline
![ResolveX Incident Details](screenshots/incident-details.png)

### Reports & Analytics
![ResolveX Reports and Analytics](screenshots/reports-analytics.png)

### Notification Center
![ResolveX Notification Center](screenshots/notification-center.png)

### Team & Technician Management
![ResolveX Team and Technician Management](screenshots/teams.png)

---

## Key Features

- **Authentication & Role-Based Access Control (RBAC):** Stateless HS256 JWT authentication with BCrypt password hashing and database-backed role and account-enabled checks (`HTTP 401` on disabled accounts). Public registration always assigns the `USER` role.
- **Incident Management & Assignment:** Create, view, edit, assign, and transition incidents across a controlled five-state lifecycle with owner scoping for users, assignment scoping for technicians, and audit-safe deletion protection (`HTTP 409 Conflict` when comments or activity exist).
- **Priority Management:** Standardized priority catalog (`LOW`, `MEDIUM`, `HIGH`, `CRITICAL`) validated on create/update and exposed through an admin-only Priority Management view (no extra database table required).
- **Comments & Internal Notes:** Chronological discussion threads with strict backend privacy enforcement. `USER` callers can only read and post public comments (`HTTP 403` when attempting internal notes), while `ADMIN` and assigned `TECHNICIAN` callers can manage internal notes.
- **Activity Timeline:** Automatic audit log capturing `INCIDENT_CREATED`, `INCIDENT_UPDATED`, `INCIDENT_ASSIGNED`, `INCIDENT_STATUS_CHANGED`, `COMMENT_ADDED`, and `INTERNAL_COMMENT_ADDED` (internal entries filtered out for `USER` callers), with structured JSON metadata (`metadata_json`).
- **Notification Center:** Header bell badge/dropdown and dedicated `/notifications` page with All/Unread filters, single-item mark-read, mark-all-read, owner-only access enforcement (`HTTP 403`), and DB-level deduplication via a unique `dedupe_key`.
- **Advanced Reports & Safe CSV Export:** Admin-only filtered reporting API (`status`, `priority`, `category`, `technicianId`, `updatedFrom`/`updatedTo` with `HTTP 400` validation for invalid ranges), status/priority distribution charts, and client-side RFC 4180 CSV export with spreadsheet formula-injection neutralization (`=`, `+`, `-`, `@`, including whitespace/control-character prefixes).
- **User & Team Management:** Admin enable/disable user controls (with self-disable and last-admin database-locking protection, plus UI self-row detection from JWT `sub`), technician roster management, availability toggling, and technician login account provisioning.
- **Responsive UI & Keyboard Accessibility:** Collapsible slide-over mobile navigation drawer below `768px`, `Escape`-key dismissal for both the mobile drawer and notification popover, and verified layouts down to `320px` width without horizontal overflow.

---

## Role-Based Functionality

| Capability | ADMIN | TECHNICIAN | USER |
| --- | :---: | :---: | :---: |
| Register / Sign in / Sign out | Yes | Yes | Yes |
| View dashboard metrics | All incidents | Assigned scope | Own scope |
| Create incidents | Yes | No | Yes |
| View / edit / delete incidents | All (audit-protected delete) | View assigned only | Own (audit-protected delete) |
| Load technician roster (`GET /api/technicians`) & assign | Yes | No | No |
| Update incident status | Yes (valid transitions) | Assigned incidents (valid transitions) | No |
| Public comments & public activity timeline | Yes | Assigned incidents | Own incidents |
| Internal notes & internal-comment activity | Yes | Assigned incidents | No (`403` / filtered out) |
| Notification Center (own notifications only) | Yes | Yes | Yes |
| Priority Management (`/priorities`) | Yes | No | No |
| Advanced Reports & CSV export (`/reports`) | Yes | No | No |
| User & Team Management (`/users`, `/teams`) | Yes | No | No |

---

## Incident Lifecycle Workflow

Status transitions are validated server-side to enforce a structured resolution path:

```mermaid
flowchart LR
    OPEN["OPEN"] --> ASSIGNED["ASSIGNED"]
    ASSIGNED --> IN_PROGRESS["IN_PROGRESS"]
    IN_PROGRESS --> RESOLVED["RESOLVED"]
    RESOLVED --> CLOSED["CLOSED"]
```

- Incidents start in `OPEN`.
- Administrators assign available technicians to move tickets into `ASSIGNED` and lock/govern reassignment according to incident status rules.
- Technicians and administrators advance tickets through `IN_PROGRESS`, `RESOLVED`, and `CLOSED`.
- Every create, update, assignment, status change, and comment appends a persistent entry to `incident_activity` and triggers deduplicated recipient notifications where applicable.
- Incidents that already have comments or activity history cannot be deleted (`HTTP 409 Conflict`), preserving the audit trail.

---

## System Architecture

```mermaid
flowchart TD
    Client["React 19 + TypeScript + Vite Frontend (Tailwind CSS 4)"]
    API["REST API over HTTP (JSON + Bearer JWT)"]
    Backend["Spring Boot 4.2.0 Backend (Java 17 / Tomcat 11.0.29)"]
    Security["Spring Security + JwtService (HS256 JWS + RBAC)"]
    Data["Spring Data JPA (Hibernate 7.4.15)"]
    MySQL["MySQL 8.0 Database (resolvex_demo / resolvex_db)"]
    H2["H2 In-Memory Database (Automated Tests Only)"]

    Client -->|"Axios requests"| API
    API --> Backend
    Backend --> Security
    Security --> Data
    Data --> MySQL
    Data -.->|"Test profile"| H2
```

- **Frontend (`frontend/`):** Feature-oriented React application with role-aware routing, Vite dev proxy (`/api` → `http://localhost:8080`), Axios API client, responsive layout shell, and client-side CSV export module (`csvExport.ts`).
- **Backend (`backend/`):** Layered Spring Boot architecture (`controller` → `service` → `repository` → `entity`) with DTO validation, centralized exception handling, Spring Security filter chain enforcing DB-backed role and enabled checks on every authenticated request, and isolated H2 test configuration.

---

## Technology Stack

| Layer | Technologies |
| --- | --- |
| **Frontend** | React `19.3.1`, TypeScript `~6.0.3`, Vite `8.4.3`, Tailwind CSS `4.3.5`, React Router `7.18.7`, Axios `1.22.0`, Lucide React `1.91.0` |
| **Backend** | Java `17`, Spring Boot `4.2.0`, Spring Security, Spring Data JPA, Hibernate `7.4.15.Final`, Apache Tomcat `11.0.29` (explicitly pinned), JJWT `0.13.0`, Flyway `12.11.0` (disabled by default), Maven Wrapper |
| **Databases** | MySQL `8.0` (`InnoDB`, `utf8mb4_unicode_ci`) for runtime (`resolvex_demo` isolated demo / `resolvex_db` legacy dev), H2 in-memory for automated tests |
| **Quality & Security Tooling** | ESLint `10`, TypeScript compiler (`tsc -b`), Node built-in test runner (`node --test`), Maven Surefire / Spring WebMVC Test, `npm audit`, OSV dependency review |

---

## Database Structure

The isolated demo schema ([docs/demo-schema.sql](docs/demo-schema.sql)) contains **6** `InnoDB` (`utf8mb4_unicode_ci`) tables with `DATETIME(6)` precision, matching Hibernate 7 `ddl-auto=validate`:

| Table | Purpose | Key Constraints & Columns |
| --- | --- | --- |
| `users` | Registered accounts and RBAC roles | `email` (`UNIQUE`), `role ENUM('ADMIN','USER','TECHNICIAN')`, `enabled`, `created_at` |
| `technicians` | Support roster and availability | `email` (`UNIQUE`), `specialization`, `available` |
| `incidents` | Core ITSM tickets and assignment state | `owner_id` → `users(id)` (`ON DELETE RESTRICT`), `technician_id` → `technicians(id)` (`ON DELETE SET NULL`), composite index `(status, priority)` |
| `incident_comments` | Public comments and internal notes | `incident_id` → `incidents(id)` (`ON DELETE RESTRICT`), `author_id` → `users(id)` (`ON DELETE RESTRICT`), `is_internal BOOLEAN` |
| `incident_activity` | Persistent incident audit timeline | `incident_id` → `incidents(id)` (`ON DELETE RESTRICT`), `actor_id` → `users(id)` (`ON DELETE SET NULL`), `metadata_json JSON` |
| `notifications` | User-scoped alerts with deduplication | `dedupe_key VARCHAR(150)` (`UNIQUE`), `recipient_user_id` → `users(id)` (`ON DELETE RESTRICT`), `incident_id` → `incidents(id)` (`ON DELETE SET NULL`), `read_at` |

Priority management uses the fixed application catalog (`PriorityCatalog`) stored in `incidents.priority`; no separate priorities table is needed.

---

## Security Implementation

- **Password Storage:** BCrypt hashing via Spring Security's `PasswordEncoder`; plain-text passwords are never stored in the database or committed to source control.
- **JWT Verification:** HS256-signed JWS tokens generated from an environment-supplied Base64 secret (`JWT_SECRET`, ≥ 32 decoded bytes). `JwtService` validates signed claims exclusively (`parseSignedClaims(...)`) and rejects JWE tokens.
- **Server-Side Authorization:** Every protected endpoint validates authentication and checks live database role and `enabled` flags. Resource ownership, assignment scoping, internal-note privacy, notification ownership, and `GET /api/technicians` admin gating are enforced on the backend — not only in the UI.
- **Admin Account Safeguards:** Self-disable prevention and last-admin protection use transactional row locking on the backend, complemented by JWT `sub` self-row detection on the Users page.
- **Public Registration Safety:** `POST /api/auth/register` always assigns `USER` regardless of client input.
- **CSV Formula-Injection Defense:** [csvExport.ts](frontend/src/features/reports/csvExport.ts) prefixes values starting with `=`, `+`, `-`, or `@` (even after leading whitespace/control characters) with a leading single quote before RFC 4180 quoting.
- **Tomcat Security Override:** `backend/pom.xml` explicitly pins `<tomcat.version>11.0.29</tomcat.version>` to remediate `CVE-2026-118028` (`GHSA-hjgg-fgrg-v37h`).
- **Environment-Based Secrets:** Database credentials and `JWT_SECRET` are supplied exclusively through environment variables; `frontend/.env` is gitignored.

---

## Installation and Setup (Windows / PowerShell)

### Prerequisites

- **Java 17** (`JAVA_HOME` configured to JDK 17)
- **Maven Wrapper** (`backend\mvnw.cmd`, included in the repository)
- **MySQL 8.0**
- **Node.js `20.19+` or `22.12+`** for frontend development and production builds (`npm run dev`, `npm run build`) — required by Vite `8.4.3`.
  - **ESLint `10.17.0`** (`npm run lint`) requires Node.js `^20.19.0`, `^22.13.0`, or `>=24` (note: excludes `22.12.x` and `23.x`).
  - **CSV unit test script (`node --test src/features/reports/csvExport.test.mjs`)** — separate from Vite/ESLint; requires Node.js `v22.18.0+`, `v23.6.0+`, or `v24+` for unflagged native TypeScript type stripping (`v22.6.0`–`v22.17.x` requires `--experimental-strip-types`).

### 1. Clone the Repository

```powershell
git clone https://github.com/praba-03/ResolveX---Myproject.git
cd ResolveX---Myproject
```

### 2. Create an Isolated Local Demo Database

Create a **brand-new, empty** database named `resolvex_demo` so any existing `resolvex_db` remains completely untouched:

```sql
CREATE DATABASE resolvex_demo
CHARACTER SET utf8mb4
COLLATE utf8mb4_unicode_ci;
```

Apply [docs/demo-schema.sql](docs/demo-schema.sql) **only** to that empty `resolvex_demo` database:

```powershell
mysql -h 127.0.0.1 -P 3306 -u <DB_USERNAME> -p resolvex_demo < docs/demo-schema.sql
```

> **Database safety warning:** Do **not** run `docs/demo-schema.sql` against an existing populated database (`resolvex_db`). Flyway remains disabled by default (`spring.flyway.enabled=false` in the `demo` profile).

### 3. Configure Frontend Environment

Copy the provided template into a local gitignored `.env` file:

```powershell
Copy-Item frontend/.env.example frontend/.env
```

`frontend/.env.example` contains:

```env
VITE_API_BASE_URL=/api
```

During local development, Vite proxies `/api` requests to `http://localhost:8080`.

### 4. Start the Backend (`demo` Profile)

Set the required environment variables in your current PowerShell session (never commit real secrets), then start Spring Boot with the isolated `demo` profile:

```powershell
cd backend
$env:SPRING_PROFILES_ACTIVE = "demo"
$env:DB_USERNAME = "<your-mysql-username>"
$env:DB_PASSWORD = "<your-mysql-password>"
$env:JWT_SECRET = "<base64-secret-at-least-32-decoded-bytes>"
.\mvnw.cmd spring-boot:run
```

Backend URL: `http://localhost:8080`

> **Profile warning:** `backend/src/main/resources/application-demo.properties` connects **exclusively** to `jdbc:mysql://127.0.0.1:3306/resolvex_demo` with `spring.jpa.hibernate.ddl-auto=validate` and `spring.flyway.enabled=false`. The `dev` profile can target `resolvex_db` with `ddl-auto=update`; always set `SPRING_PROFILES_ACTIVE=demo` when running against `resolvex_demo`.

### 5. Start the Frontend

In a second PowerShell terminal:

```powershell
cd frontend
npm install
npm run dev
```

Frontend URL: `http://localhost:5173`

### 6. Bootstrap the First `ADMIN` Account (Fresh `resolvex_demo` Only)

Because public registration intentionally forces `USER` and ResolveX does not seed hardcoded admin accounts on startup:

1. Open `http://localhost:5173/register` and create your chosen demo admin account (this creates a normal `USER` row with a BCrypt hash).
2. Promote only that single account inside the freshly created, isolated `resolvex_demo` database:
   ```sql
   USE resolvex_demo;
   UPDATE users
   SET role = 'ADMIN'
   WHERE email = '<your-demo-admin-email>'
   LIMIT 1;
   ```
3. Sign out and sign back in at `http://localhost:5173/login` so your new JWT carries the `ADMIN` role.
4. From the Admin **Teams** page, add technician records and provision `TECHNICIAN` login accounts via the UI.

> **Never** execute this `UPDATE` against an existing or unverified database, and never commit demo passwords or credential files.

---

## Environment Variables

| Variable | Scope | Required | Default | Description |
| --- | --- | --- | --- | --- |
| `SPRING_PROFILES_ACTIVE` | Backend | Yes (demo) | — | Set to `demo` to use `resolvex_demo` with `ddl-auto=validate` |
| `DB_USERNAME` | Backend | Yes | — | MySQL database username |
| `DB_PASSWORD` | Backend | Yes | — | MySQL database password |
| `JWT_SECRET` | Backend | Yes | — | Base64-encoded secret decoding to ≥ 32 bytes for HS256 signing |
| `CORS_ALLOWED_ORIGINS` | Backend | No | `http://localhost:5173,http://127.0.0.1:5173` | Comma-separated allowed browser origins (`demo` profile) |
| `VITE_API_BASE_URL` | Frontend | No | `/api` | Base URL for API requests (`frontend/.env.example`) |

---

## Testing and Verification

Run all automated checks locally without touching MySQL:

```powershell
# Backend H2 unit and integration test suite (requires JDK 17)
cd backend
.\mvnw.cmd -o test

# Frontend TypeScript check and production build (Vite 8: Node 20.19+ / 22.12+)
# ESLint 10 (npm run lint): Node ^20.19.0 / ^22.13.0 / >=24
cd frontend
npm run build
npm run lint

# CSV escaping & formula-injection tests (Node test runner — separate requirement)
# Unflagged: Node v22.18.0+ / v23.6.0+ / v24+
# Node v22.6.0-v22.17.x: add --experimental-strip-types
node --test src/features/reports/csvExport.test.mjs
```

### Most Recent Verified Results

| Check | Result |
| --- | --- |
| Backend H2 test suite (`mvnw.cmd -o test`) | `35` tests run, `0` failures, `0` errors, `2` skipped (MySQL-only checks skipped under H2) |
| Frontend build (`npm run build`) | Pass |
| Frontend lint (`npm run lint`) | Pass |
| CSV unit tests (`csvExport.test.mjs`) | `3/3` pass |
| Frontend `npm audit --audit-level=low` | `0` vulnerabilities |

---

## Known Limitations & Security Notes

- **Known mitigated upstream advisory (`CVE-2026-142242` / `GHSA-j78m-9g88-c867`):** `io.jsonwebtoken:jjwt-impl:0.13.0` is affected by a `HIGH`-severity JWE unbounded-decompression advisory with no patched upstream Maven Central release listed yet. This advisory is **not fixed**, but it is **mitigated by design** because `JwtService` accepts only HS256-signed JWS tokens via `parseSignedClaims(...)` and rejects JWE tokens (covered by `JwtServiceTest`).
- **No security perfection claimed:** ResolveX does not currently include login rate limiting, brute-force account lockout, refresh tokens, or server-side JWT revocation/blocklisting.
- **Demo bootstrap requires manual SQL:** Promoting the initial `ADMIN` in a fresh `resolvex_demo` database requires a one-time manual `UPDATE` (see setup step 6).
- **Migrations disabled:** Flyway is included as a dependency but disabled by default in the demo profile; schema creation uses [docs/demo-schema.sql](docs/demo-schema.sql).
- **Operational scope:** There is no dedicated health/actuator endpoint, and advanced report filtering is currently performed in memory in the report controller, which is suitable for demo/small datasets rather than large production volumes.
- **Historical Git privacy note:** A legacy `screenshots/teams.png` added in earlier commit `fd26adf` contained outdated UI and a non-synthetic email address. Although it is replaced in the latest repository tree with a synthetic `@example.com` screenshot, removing it in a normal commit does **not** erase it from public Git history; rewriting history requires explicit approval and a coordinated cleanup.

---

## Future Improvements

- Move advanced report filtering and aggregations into parameterized JPA/SQL queries for larger datasets.
- Add login rate limiting, account lockout, and refresh-token / JWT revocation support.
- Finalize and test versioned Flyway migrations end-to-end on clean MySQL instances.
- Add an authenticated/read-only health endpoint and containerized local orchestration (`docker-compose`).
- Add automated end-to-end browser tests (e.g., Playwright) in CI against a disposable test database.

---

## License

This project is licensed under the MIT License — see [LICENSE](LICENSE) for details.

## Author

**Prabakaran S** · GitHub: [@praba-03](https://github.com/praba-03)
