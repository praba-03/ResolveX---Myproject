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

- **Role-Based Access Control (RBAC):** JWT authentication and authorization with separate permissions for **ADMIN**, **TECHNICIAN**, and **USER** roles.
- **Incident Lifecycle Tracking:** End-to-end ticket workflow supporting:
  `OPEN → ASSIGNED → IN_PROGRESS → RESOLVED → CLOSED`
- **Technician & Team Management:** Manage technician rosters, toggle availability, and track active workloads.
- **Reports & Analytics Dashboard:** Summary metrics, pending vs. resolved counts, and priority distribution views.
- **Backend Reliability:** H2 test profile for backend tests, security validation rules, and `@Transactional` protection on critical admin operations.

## Tech Stack

- **Frontend:** React.js, TypeScript, Vite, Tailwind CSS
- **Backend:** Java 17, Spring Boot, Spring Security, JWT, Maven
- **Database:** MySQL (Dev/Prod), H2 (Testing)

## Getting Started

### Prerequisites
- Node.js (v18+)
- Java 17 & Maven
- MySQL

### 1. Backend Setup
```bash
cd backend
# Set your DB credentials and JWT secret in application.properties (or env vars)
mvn spring-boot:run
```

### 2. Frontend Setup
```bash
cd frontend
npm install
npm run dev
```

## License

See [LICENSE](LICENSE) for details.

## Author

**Prabakaran S** · GitHub: [@praba-03](https://github.com/praba-03)
