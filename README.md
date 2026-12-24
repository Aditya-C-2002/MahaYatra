# MahaYatra — Maharashtra Travel & Tour Management Platform

A database-driven, role-based Java Spring Boot web application for discovering Maharashtra tourist destinations, exploring curated travel packages, booking trips, and managing operations through dedicated **Customer**, **Travel Agent**, and **Admin** portals.

## Technology Stack

- **Backend:** Java 21, Spring Boot 4.2.0, Spring MVC, Spring Data JPA, Hibernate, Spring Security *(planned)*
- **Frontend:** Thymeleaf, Bootstrap 5, HTML5, CSS3, JavaScript
- **Database:** MySQL 8, MySQL Connector/J, Flyway
- **Testing:** JUnit 5, Mockito, Spring Boot Test
- **Deployment Target:** Docker on Render + TiDB Cloud Starter (MySQL-compatible)

## Development Progress

- [x] **Phase 1:** Spring Boot 4.2.0 project scaffold, reusable Thymeleaf fragments & initial homepage
- [ ] **Phase 2:** MySQL 8 configuration, Flyway schema (`V1__init_schema.sql`), enums & 12 domain entities *(in progress)*
- [ ] **Phase 3:** Public destination & package pages with search, filtering, and pagination
- [ ] **Phase 4:** Spring Security authentication, BCrypt, CSRF & role-based authorization
- [ ] **Phase 5:** Customer booking workflow with traveler details & server-side pricing
- [ ] **Phase 6:** Travel Agent portal
- [ ] **Phase 7:** Admin dashboard, user/role management & reporting
- [ ] **Phase 8:** Payment gateway abstraction, reviews & contact inquiries
- [ ] **Phase 9:** Comprehensive unit, integration & security testing
- [ ] **Phase 10:** Docker & production deployment

## Running Locally (Windows PowerShell)

1. Create a MySQL 8 database:
   ```sql
   CREATE DATABASE mahayatra_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
   ```
2. Run the application with your MySQL credentials in environment variables:
   ```powershell
   $env:JAVA_HOME = "C:\Program Files\Java\jdk-21"
   $env:DB_PASSWORD = "your_mysql_password"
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
