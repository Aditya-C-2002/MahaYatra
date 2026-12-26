# MahaYatra — Maharashtra Travel & Tour Management Platform

A database-driven, role-based Java Spring Boot web application for discovering Maharashtra tourist destinations, exploring curated travel packages, booking trips, processing payments through a gateway abstraction, and managing operations through dedicated **Customer**, **Travel Agent**, and **Admin** portals.

## Technology Stack

- **Backend:** Java 21, Spring Boot 4.2.0, Spring MVC, Spring Security 7, Spring Data JPA, Hibernate 7
- **Frontend:** Thymeleaf, Bootstrap 5, HTML5, CSS3, JavaScript
- **Database:** MySQL 8, MySQL Connector/J, Flyway (`V1` schema, `V2` seed data, `V3` masked ID proof)
- **Testing:** JUnit 5, Mockito, Spring Boot Test, Spring Security Test
- **Deployment Target:** Docker on Render + TiDB Cloud Starter (MySQL-compatible)

## Key Features

- **Public Discovery:** Home with featured tours, searchable/sortable/paginated packages, category-filtered destinations, day-wise itineraries, hotel tier options, approved traveler reviews, About, FAQ, Privacy Policy, Terms & Conditions, and validated Contact Us inquiry form.
- **Role-Based Security:** BCrypt password hashing, cookie-only sessions, CSRF protection, server-side RBAC (`ROLE_ADMIN`, `ROLE_TRAVEL_AGENT`, `ROLE_CUSTOMER`), public registration restricted to `ROLE_CUSTOMER`, environment-variable admin bootstrap, and custom `403`/`404`/`500` error pages.
- **Customer Portal (`/customer/**` & `/account/**`):** Dashboard, profile editing, password change, fixed-duration booking with auto-calculated return dates, server-side `BigDecimal` pricing, age-derived Adult/Child traveler validation with masked last-4 ID proof storage, cancellation requests, mock payment gateway checkout & retry history, and review submission.
- **Travel Agent Portal (`/agent/**`):** Operational dashboard, package & itinerary CRUD, destination creation, booking status updates, and customer inquiry resolution.
- **Admin Portal (`/admin/**`):** Platform KPIs, user enable/disable & role assignment (with self-lockout guards), cancellation approval/rejection, payment monitoring, review moderation, and summary reports.

## Development Progress

- [x] **Phase 1:** Spring Boot 4.2.0 scaffold, reusable Thymeleaf fragments & initial homepage
- [x] **Phase 2:** MySQL 8 configuration, Flyway migrations (`V1`–`V2`), 7 enums, 12 entities & 12 repositories
- [x] **Phase 3:** Public website pages (Home, Destinations, Packages, About, FAQ, Legal, Contact)
- [x] **Phase 4:** Spring Security authentication, BCrypt, CSRF & role-based authorization
- [x] **Phase 5:** Customer portal, booking workflow, traveler validation & masked ID proof (`V3`)
- [x] **Phase 6:** Travel Agent portal (packages, itineraries, destinations, bookings, inquiries)
- [x] **Phase 7:** Admin portal (users/roles, cancellations, payments, reviews, reports, `404` handling)
- [x] **Phase 8:** Payment gateway abstraction (`MockPaymentGateway`), payment history & reviews
- [x] **Phase 9:** Comprehensive unit, integration & security test suite (20/20 passing)
- [x] **Phase 10:** Production Docker setup, `.dockerignore`, hardened prod config & Render + TiDB Cloud deployment guide

## Running Locally (Windows PowerShell)

1. Create a MySQL 8 database:
   ```sql
   CREATE DATABASE mahayatra_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
   ```
2. Set environment variables and start the app (Flyway runs `V1`–`V3` automatically):
   ```powershell
   $env:JAVA_HOME = "C:\Program Files\Java\jdk-21"
   $env:DB_PASSWORD = "your_mysql_password"

   # Optional: bootstrap the initial admin account on first startup
   $env:ADMIN_INIT_EMAIL = "admin@mahayatra.local"
   $env:ADMIN_INIT_PASSWORD = "ChooseAStrongPassword!"

   .\mvnw.cmd spring-boot:run
   ```
3. Open:
   - Homepage: `http://localhost:8080/`
   - Health endpoint: `http://localhost:8080/actuator/health`

## Running Tests

```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-21"
.\mvnw.cmd test
```

## Documentation

- [Requirements](docs/requirements.md)
- [Database Design & ER Diagram](docs/database-design.md)
- [Role Permissions](docs/role-permissions.md)
- [Git Workflow](docs/git-workflow.md)
- [Deployment Guide](docs/deployment-guide.md)
