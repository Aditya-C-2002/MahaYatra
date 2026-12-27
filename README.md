# MahaYatra — Maharashtra Travel & Tour Management Platform

A database-driven, role-based **Java 21 + Spring Boot 4.2.0** web application for discovering Maharashtra tourist destinations, exploring curated tour packages, booking trips with server-side pricing, processing payments via **Razorpay Test Mode** (or safe Mock gateway), dispatching email alerts through a dedicated **Notification Microservice**, and managing operations across **Customer**, **Travel Agent**, and **Admin** portals.

> **Demo & Payment Notice:** All seeded accounts, itineraries marked as demo placeholders, and payment flows use **synthetic demo data** and **Razorpay Test Mode** (no real customer data or real money). Card numbers, expiry dates, and CVV are never collected or stored by this application.

## Live Demo (Deployed on Render + TiDB Cloud Starter)

- **Web Application:** https://mahayatra-pi1u.onrender.com
- **Health Check:** https://mahayatra-pi1u.onrender.com/actuator/health
- **Notification Microservice Health:** https://mahayatra-notification.onrender.com/api/health

> **Free-tier note:** Render free web services spin down after ~15 minutes of inactivity, so the first request may take 30–60 seconds to wake up.

---

## Architecture

```mermaid
flowchart LR
    B["Browser (3 Simultaneous Tabs)"] -->|"MY_CUSTOMER_JWT / MY_AGENT_JWT / MY_ADMIN_JWT"| APP["MahaYatra Web App (Spring Boot 4.2.0 + Thymeleaf)"]
    APP -->|"JPA / Hibernate 7 + Flyway V1-V3"| DB[("MySQL 8 / TiDB Cloud Starter")]
    APP -->|"Orders API + HmacSHA256 Verify"| RZP["Razorpay Test Mode"]
    APP -->|"Async HTTP + X-Internal-Key"| NOTIF["notification-service (Spring Boot 4.2.0)"]
    NOTIF -->|"HTTPS Email API (or Dev Console)"| RESEND["Resend Email API"]
```

### Why This Architecture?
- **Atomic Bookings & Payments (`MahaYatra`):** Server-side `BigDecimal` pricing, age-derived traveler validation, Razorpay order creation, constant-time `HmacSHA256` signature verification, payment persistence, and booking confirmation execute safely inside Spring `@Transactional` boundaries.
- **Decoupled Notifications (`notification-service/`):** Email alerts run in a separate lightweight Spring Boot 4 microservice secured with a constant-time `X-Internal-Key` header filter, delivering over HTTPS via Resend API (avoids blocked SMTP ports on cloud hosts) with zero-config console logging locally. The main app calls it asynchronously and fail-softly so bookings never fail if the microservice is sleeping.
- **Simultaneous Multi-Tab Role Logins:** Pure Java 21 `HmacSHA256` JWTs stored inside 3 path-scoped `HttpOnly` cookies allow **Customer**, **Travel Agent**, and **Admin** to stay logged in at the exact same time across separate tabs in one browser window.

---

## End-to-End Application Flow

```mermaid
flowchart TD
    A["Visitor browses Destinations & Packages"] --> B["Customer Registers / Logs In"]
    B --> C["Create Booking (Fixed Duration & Server-Side Pricing)"]
    C --> D["Add Travelers (Auto ADULT/CHILD & Masked Last-4 ID)"]
    D --> E{"Payment Gateway"}
    E -->|"PAYMENT_GATEWAY=razorpay"| F["Razorpay Order + Checkout Popup + HmacSHA256 Verify"]
    E -->|"PAYMENT_GATEWAY=mock"| G["Safe Mock Payment Simulation"]
    F --> H["Payment SUCCESS & Booking CONFIRMED"]
    G --> H
    H --> I["Async Email via notification-service"]
    H --> J["Customer Submits Review (PENDING)"]
    C --> K["Customer Requests Cancellation"]
    K --> L["Admin Approves / Rejects (Restores CONFIRMED if Paid)"]
    J --> M["Admin Moderates Review (APPROVED / REJECTED)"]
    M --> N["Approved Review Appears on Package Page"]
```

---

## Portal Login URLs & Demo Accounts

### Simultaneous Multi-Tab JWT Portals
Open all 3 portals at the same time in **3 normal tabs of the same browser window**:

| Portal | Login URL | Cookie Scope | Role Required |
|---|---|---|---|
| **Customer** | `/customer/login` | `MY_CUSTOMER_JWT` (`Path=/customer`) | `ROLE_CUSTOMER` |
| **Travel Agent** | `/agent/login` | `MY_AGENT_JWT` (`Path=/agent`) | `ROLE_TRAVEL_AGENT` or `ROLE_ADMIN` |
| **Admin** | `/admin/login` | `MY_ADMIN_JWT` (`Path=/admin`) | `ROLE_ADMIN` |

*(Standard unified session login is also available at `/login`, and public sign-up at `/register` strictly assigns `ROLE_CUSTOMER`.)*

### Synthetic Demo Credentials *(For Live Demo Walkthroughs)*
| Role | Email | Password | Portal URL | Scope |
|---|---|---|---|---|
| **Customer** | `traveler@mahayatra.local` | `Demo@2026` | `/customer/login` | Browse tours, book, add travelers, pay (Razorpay Test Mode), cancel, review |
| **Travel Agent** | `agent@mahayatra.local` | `Demo@2026` | `/agent/login` | Packages, itineraries, destinations, cover uploads, bookings, inquiries |

*(An `ADMIN` governance account is also bootstrapped via `ADMIN_INIT_EMAIL` & `ADMIN_INIT_PASSWORD` environment variables for live interview walkthroughs at `/admin/login`. Use `/register` for Customer sign-up and promote the Travel Agent account via `/admin/users` during initial setup.)*

> **Security Note:** Never reuse personal passwords or commit your `ADMIN` password to GitHub. Only synthetic demo accounts with test data are listed above.

---

## Features by Role

- **Public Website:** Home with featured tours, searchable/sorted/paginated packages (`/packages`), category-filtered destinations (`/destinations`), day-wise itineraries, hotel tier options, approved traveler reviews, About, FAQ, Privacy Policy, Terms & Conditions, and validated Contact Us inquiry form (`/contact`).
- **Customer Portal (`/customer/**` & `/account/**`):** KPI dashboard (exact DB status counts), profile editing with instant navbar session refresh, password change, fixed-duration booking with auto-calculated return dates, server-side `BigDecimal` pricing, age-derived Adult/Child traveler validation with masked last-4 ID proof storage, cancellation requests, **Razorpay Test Mode** or **Mock** checkout with retry history, and review submission.
- **Travel Agent Portal (`/agent/**`):** Operational dashboard, package & itinerary CRUD with **duplicate slug/day guards**, **`Nights < Days`** and **`Selling Price ≤ Original Price`** validation, **validated cover image upload** (JPG/PNG/WebP, max 2 MB, UUID filenames, path-traversal safe), destination management, booking status updates, and customer inquiry resolution.
- **Admin Portal (`/admin/**`):** Platform KPIs, user enable/disable & role management (current role pre-selected + self-lockout guards), cancellation approval/rejection (restores `CONFIRMED` if already paid), payment monitoring, review moderation, and summary reports summing **only actual `SUCCESS` payments**.

---

## Technology Stack

- **Backend:** Java 21, Spring Boot 4.2.0, Spring MVC, Spring Security 7, Spring Data JPA, Hibernate 7, Jakarta Validation, Actuator
- **Microservice:** `notification-service` (Spring Boot 4.2.0, `X-Internal-Key` filter, Resend HTTPS API, Docker)
- **Frontend:** Thymeleaf, Bootstrap 5, HTML5, CSS3, JavaScript
- **Database:** MySQL 8 (local) / TiDB Cloud Starter (cloud MySQL-compatible) with Flyway (`V1` schema, `V2` seed data, `V3` masked ID proof)
- **Payments:** Razorpay Orders API + Checkout JS + constant-time `HmacSHA256` verification (with Mock gateway fallback)
- **Testing:** JUnit 5, Mockito, Spring Boot Test, Spring Security Test (**26/26 tests passing**)
- **Deployment Target:** Docker on Render + TiDB Cloud Starter + Resend

---

## Security Highlights

- **BCrypt** password hashing & fail-closed authorization (`anyRequest().authenticated()`).
- **CSRF protection** enabled on all state-changing routes (including Razorpay order creation & verification).
- **Constant-time comparisons (`MessageDigest.isEqual`)** for Razorpay signatures, JWT verification, and `X-Internal-Key` microservice authentication.
- **Cookie hardening:** `HttpOnly`, `SameSite=Lax`, cookie-only session tracking, and `Secure=true` in production (`prod` profile behind TLS).
- **Privacy & data hygiene:** Masked last-4 ID proof only (`id_proof_last4`), zero card/CVV collection, zero hardcoded credentials, and custom `403`/`404`/`500` error pages without leaking stack traces.
- **Upload safety:** Extension + MIME type validation, 2 MB cap, UUID filenames, and canonical path-prefix checks.

---

## Repository Structure

```text
MahaYatra/
├── notification-service/            # Standalone Spring Boot 4 email microservice + Dockerfile
├── src/
│   ├── main/
│   │   ├── java/com/mahayatra/
│   │   │   ├── config/              # SecurityConfig, WebConfig, AdminBootstrapRunner
│   │   │   ├── controller/          # publicsite/, auth/, customer/, agent/, admin/
│   │   │   ├── dto/                 # Validated form & response DTOs
│   │   │   ├── entity/              # 12 JPA entities
│   │   │   ├── enums/               # 7 domain enums
│   │   │   ├── exception/           # GlobalExceptionHandler & ResourceNotFoundException
│   │   │   ├── repository/          # 12 Spring Data JPA repositories with JOIN FETCH queries
│   │   │   ├── security/            # CustomUserDetails, JwtTokenService, RoleJwtAuthenticationFilter
│   │   │   └── service/             # Booking, Payment, Razorpay, ImageStorage, NotificationClient, etc.
│   │   └── resources/
│   │       ├── db/migration/        # Flyway V1 (schema), V2 (seed), V3 (masked ID proof)
│   │       ├── static/              # CSS, JS & images
│   │       ├── templates/           # Thymeleaf views (public, auth, customer, agent, admin, error, fragments)
│   │       ├── application.yml
│   │       ├── application-dev.yml
│   │       └── application-prod.yml
│   └── test/java/com/mahayatra/     # 26 unit, integration, RBAC, CSRF, Razorpay & JWT tests
├── docs/                            # Requirements, ER diagram, RBAC, Git workflow & deployment guide
├── Dockerfile                       # Multi-stage Temurin 21 build (non-root user)
├── .dockerignore
├── .env.example
└── pom.xml
```

---

## Running Locally (Windows PowerShell)

### 1. Create the MySQL 8 Database
```sql
CREATE DATABASE mahayatra_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

### 2. Start the Main Application (`http://localhost:8080`)
Flyway applies `V1`–`V3` automatically on first startup:
```powershell
cd "D:\1 all data\MahaYatra"
$env:JAVA_HOME = "C:\Program Files\Java\jdk-21"
$env:DB_PASSWORD = "YOUR_MYSQL_PASSWORD"

# Optional: bootstrap the initial admin account on first startup
$env:ADMIN_INIT_EMAIL = "admin@mahayatra.local"
$env:ADMIN_INIT_PASSWORD = "ChooseAStrongPassword!"

# Optional: switch from default mock payments to Razorpay Test Mode
# $env:PAYMENT_GATEWAY = "razorpay"
# $env:RAZORPAY_KEY_ID = "rzp_test_..."
# $env:RAZORPAY_KEY_SECRET = "..."

.\mvnw.cmd spring-boot:run
```

### 3. Start the Notification Microservice (`http://localhost:8081`, Optional)
In a separate PowerShell terminal (when `RESEND_API_KEY` is omitted, formatted emails print cleanly in the console):
```powershell
cd "D:\1 all data\MahaYatra"
$env:JAVA_HOME = "C:\Program Files\Java\jdk-21"
.\mvnw.cmd -f notification-service/pom.xml spring-boot:run
```

---

## Running Tests

```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-21"
$env:DB_PASSWORD = "YOUR_MYSQL_PASSWORD"
.\mvnw.cmd test
```

Latest verified result: **`Tests run: 26, Failures: 0, Errors: 0, Skipped: 0 — BUILD SUCCESS`**.

---

## Cloud Deployment

See [docs/deployment-guide.md](docs/deployment-guide.md) for the complete step-by-step guide to deploying **TiDB Cloud Starter** + **Render** (Docker web services for `MahaYatra` and `notification-service`) + **Resend** + **Razorpay Test Mode**.

*(Note: Render free-tier containers use ephemeral disk, so local image uploads in `uploads/` reset on container restart; plug in Cloudflare R2 / Cloudinary for persistent cloud media.)*

---

## Documentation

- [Requirements](docs/requirements.md)
- [Database Design & ER Diagram](docs/database-design.md)
- [Role Permissions](docs/role-permissions.md)
- [Git Workflow](docs/git-workflow.md)
- [Deployment Guide](docs/deployment-guide.md)
