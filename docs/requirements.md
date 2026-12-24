# Software Requirements — MahaYatra

> **Full Title:** MahaYatra — Maharashtra Travel & Tour Management Platform  
> **Architecture:** Java 21, Spring Boot 4.2.0, Spring MVC, Thymeleaf, Spring Security, Spring Data JPA, MySQL 8, Flyway

---

## 1. Functional Requirements

### 1.1 Public Discovery (No Login Required)
- Visitors can view the Home page with hero banner, services overview, featured packages, and Maharashtra highlights.
- Visitors can browse **All Destinations** and **Destination Details** (`/destinations`, `/destinations/{slug}`).
- Visitors can browse, search, filter (by departure city, price range, duration, destination), sort, and paginate **All Packages** (`/packages`, `/packages/{slug}`).
- Package Detail pages show cover image, description, departure city, duration, pricing (`BigDecimal`), linked destinations, day-wise itinerary, hotel options, inclusions, exclusions, verified/demo content status, customer reviews, and a **Book Now** action.
- Visitors can read **About Us**, **FAQ**, **Privacy Policy**, **Terms & Conditions**, and submit messages via **Contact Us** (`ContactInquiry`).

### 1.2 Authentication & Account Management
- Customers can register a new account (always assigned `ROLE_CUSTOMER` only — never `ROLE_ADMIN` or `ROLE_TRAVEL_AGENT`).
- Duplicate email registration is prevented with clear inline validation.
- Users can log in with email and password, log out securely (POST with CSRF), and access a Forgot Password flow.
- Passwords are stored exclusively using **BCrypt**.
- Authenticated users can view/edit their profile and change their password.

### 1.3 Customer Portal (`ROLE_CUSTOMER`)
- Customer Dashboard summarizing upcoming trips, total bookings, and pending payments.
- Multi-step booking workflow:
  1. Select package, travel start date, return date, adult count (`>= 1`), child count (`>= 0`), and optional hotel tier/vehicle preference.
  2. Add traveler/passenger details (`BookingGuest` records).
  3. Review server-calculated itemized price (`BigDecimal`).
  4. Create booking with unique booking reference (e.g., `MY-YYYYMMDD-XXXXXX`) in `PENDING_PAYMENT` status.
  5. Initiate payment through a payment gateway abstraction (Mock Gateway in dev; Razorpay Test Mode optional).
  6. Backend verifies payment result before marking booking `CONFIRMED`.
- View booking history, booking details, and payment history.
- Submit cancellation requests (never silently deleting confirmed bookings).
- Submit ratings & reviews for completed/booked packages (subject to admin moderation).

### 1.4 Travel Agent Portal (`ROLE_TRAVEL_AGENT`)
- Agent Dashboard with key counts (assigned bookings, active packages, open inquiries).
- Create, edit, and view travel packages, destinations, and day-wise itineraries.
- View assigned/managed bookings and required customer contact details.
- Update operational booking statuses (within permitted transitions).
- Respond to and update status of customer inquiries (`ContactInquiry`).

### 1.5 Admin Portal (`ROLE_ADMIN`)
- Admin Dashboard with platform metrics (users, packages, bookings, revenue, pending cancellations, open inquiries).
- Manage all users, enable/disable accounts, and assign/revoke roles (`ROLE_ADMIN`, `ROLE_TRAVEL_AGENT`, `ROLE_CUSTOMER`).
- Manage destinations, tour packages (create/edit/deactivate), itineraries, and hotel options.
- View all bookings; approve or reject cancellation requests.
- Monitor all payment attempts and transactions.
- Moderate customer reviews (approve/reject/hide).
- Manage contact inquiries and view summary reports.

---

## 2. Non-Functional Requirements

- **Security:** Spring Security with server-side RBAC on every route, CSRF enabled, BCrypt password hashing, parameterized JPA queries, escaped Thymeleaf output, zero storage of card numbers/CVC/CVV, env-var admin seeding.
- **Data Integrity:** Normalized MySQL 8 schema managed exclusively via versioned Flyway migrations (`hibernate.ddl-auto: validate` in production, never `create-drop`). `BigDecimal` for all money columns. Server-side date & guest count validation.
- **Reliability & UX:** Clean custom 403, 404, and 500 error pages; global `@ControllerAdvice` exception handling; reusable Thymeleaf fragments; responsive Bootstrap layout for desktop and mobile.
- **Maintainability:** Package-by-layer structure, constructor injection, DTOs with Jakarta Bean Validation, focused services with `@Transactional`, automated JUnit 5 / Mockito / Spring Boot Test suite run on every milestone.
- **Deployability:** Separate `dev` and `prod` Spring profiles, Dockerfile, `.env.example`, Spring Boot Actuator health endpoint (`/actuator/health`), ready for Render + TiDB Cloud Starter (MySQL-compatible).

---

## 3. Out of Scope for Initial Release (Phase Roadmap)

- Separate React/SPA frontend (intentionally using Spring MVC + Thymeleaf).
- Live card data processing on our server (never permitted).
- Real email SMTP delivery in local dev (will log/stub safely until configured).
- Production Razorpay live keys (test mode integration optional in Phase 8).
