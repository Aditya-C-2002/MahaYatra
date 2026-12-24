# Database Design — MahaYatra (MySQL 8 + Flyway)

> Normalized MySQL 8 database: **`mahayatra_db`**.  
> Schema evolution is strictly managed by **Flyway** (`src/main/resources/db/migration/V1__init_schema.sql`). Hibernate runs with `ddl-auto: validate` in both development and production.

---

## 1. Entity-Relationship Diagram

```mermaid
erDiagram
    USERS ||--o{ USER_ROLES : has
    ROLES ||--o{ USER_ROLES : assigned_to
    USERS ||--o{ BOOKINGS : places
    USERS ||--o{ BOOKINGS : assigned_agent
    USERS ||--o{ REVIEWS : writes
    TOUR_PACKAGES ||--o{ PACKAGE_DESTINATIONS : includes
    DESTINATIONS ||--o{ PACKAGE_DESTINATIONS : included_in
    TOUR_PACKAGES ||--o{ ITINERARY_DAYS : defines
    DESTINATIONS ||--o{ HOTEL_OPTIONS : offers
    TOUR_PACKAGES ||--o{ BOOKINGS : booked_for
    HOTEL_OPTIONS ||--o{ BOOKINGS : optional_stay
    BOOKINGS ||--o{ BOOKING_GUESTS : lists
    BOOKINGS ||--o{ PAYMENTS : attempts
    TOUR_PACKAGES ||--o{ REVIEWS : receives
    USERS ||--o{ CONTACT_INQUIRIES : handles
```

---

## 2. Core Entities (12 Tables + 1 Join Table)

| # | Entity | Table Name | Key Columns & Constraints |
|---|---|---|---|
| 1 | `Role` | `roles` | `id` (PK), `name` (UNIQUE: `ROLE_ADMIN`, `ROLE_TRAVEL_AGENT`, `ROLE_CUSTOMER`), `description` |
| 2 | `User` | `users` | `id` (PK), `full_name`, `username` (UNIQUE), `email` (UNIQUE), `password_hash` (`VARCHAR(100)` for BCrypt), `phone` (`VARCHAR(20)`), `address`, `enabled` (`BOOLEAN`), `created_at`, `updated_at` |
| — | *(Join Table)* | `user_roles` | `(user_id, role_id)` composite PK, FKs to `users` and `roles` |
| 3 | `Destination` | `destinations` | `id` (PK), `name`, `slug` (UNIQUE), `district`, `region`, `category` (enum: `HILL_STATION`, `BEACH`, `HERITAGE`, `PILGRIMAGE`, `FORT`, `NATURE`), `short_description`, `description`, `best_season`, `image_url`, `active`, `created_at`, `updated_at` |
| 4 | `TourPackage` | `tour_packages` | `id` (PK), `title`, `slug` (UNIQUE), `departure_city`, `duration_days`, `duration_nights`, `original_price` (`DECIMAL(10,2)`), `selling_price` (`DECIMAL(10,2)`), `child_price` (`DECIMAL(10,2)`), `summary`, `description`, `inclusions` (`TEXT`), `exclusions` (`TEXT`), `cover_image_url`, `featured` (`BOOLEAN`), `data_verified` (`BOOLEAN` — distinguishes source-supported vs draft demo content), `active`, `created_by_id` (FK → `users`), `created_at`, `updated_at` |
| 5 | `PackageDestination` | `package_destinations` | `id` (PK), `package_id` (FK → `tour_packages`), `destination_id` (FK → `destinations`), `visit_order` (`INT`), `nights_stay` (`INT`), UNIQUE `(package_id, destination_id)` |
| 6 | `ItineraryDay` | `itinerary_days` | `id` (PK), `package_id` (FK → `tour_packages`), `day_number` (`INT`), `title`, `description` (`TEXT`), `meals_included`, `overnight_city`, UNIQUE `(package_id, day_number)` |
| 7 | `HotelOption` | `hotel_options` | `id` (PK), `destination_id` (FK → `destinations`), `name`, `star_rating` (`TINYINT`), `room_type`, `price_per_night_addon` (`DECIMAL(10,2)`), `is_demo_placeholder` (`BOOLEAN`), `notes`, `active` |
| 8 | `Booking` | `bookings` | `id` (PK), `booking_reference` (UNIQUE, e.g., `MY-20261223-A1B2C3`), `user_id` (FK → `users`), `package_id` (FK → `tour_packages`), `hotel_option_id` (nullable FK → `hotel_options`), `assigned_agent_id` (nullable FK → `users`), `travel_start_date` (`DATE`), `travel_end_date` (`DATE`), `adult_count` (`INT`), `child_count` (`INT`), `vehicle_preference`, `base_amount` (`DECIMAL(10,2)`), `hotel_addon_amount` (`DECIMAL(10,2)`), `total_amount` (`DECIMAL(10,2)`), `booking_status` (enum), `cancellation_reason` (`TEXT`), `special_requests` (`TEXT`), `created_at`, `updated_at` |
| 9 | `BookingGuest` | `booking_guests` | `id` (PK), `booking_id` (FK → `bookings`), `full_name`, `age` (`INT`), `gender` (optional enum), `guest_type` (`ADULT` / `CHILD`), `id_proof_type` (nullable, no raw sensitive numbers) |
| 10 | `Payment` | `payments` | `id` (PK), `booking_id` (FK → `bookings`), `transaction_ref` (UNIQUE), `gateway_name` (`MOCK` / `RAZORPAY`), `gateway_order_id`, `gateway_payment_id`, `amount` (`DECIMAL(10,2)`), `currency` (`CHAR(3)` default `INR`), `status` (enum), `failure_reason`, `paid_at`, `created_at` |
| 11 | `Review` | `reviews` | `id` (PK), `user_id` (FK → `users`), `package_id` (FK → `tour_packages`), `booking_id` (nullable FK → `bookings`), `rating` (`TINYINT` 1–5), `title`, `comment` (`TEXT`), `status` (enum: `PENDING`, `APPROVED`, `REJECTED`), `created_at`, `updated_at` |
| 12 | `ContactInquiry` | `contact_inquiries` | `id` (PK), `name`, `email`, `phone` (`VARCHAR(20)`), `subject`, `message` (`TEXT`), `status` (enum: `NEW`, `IN_PROGRESS`, `RESOLVED`, `CLOSED`), `assigned_agent_id` (nullable FK → `users`), `response_notes` (`TEXT`), `created_at`, `updated_at` |

---

## 3. Enumerations (`com.mahayatra.enums`)

- **`RoleName`**: `ROLE_ADMIN`, `ROLE_TRAVEL_AGENT`, `ROLE_CUSTOMER`
- **`DestinationCategory`**: `HILL_STATION`, `BEACH`, `HERITAGE`, `PILGRIMAGE`, `FORT`, `NATURE`
- **`BookingStatus`**: `PENDING_PAYMENT`, `CONFIRMED`, `IN_PROGRESS`, `COMPLETED`, `CANCELLATION_REQUESTED`, `CANCELLED`, `REJECTED`
- **`PaymentStatus`**: `INITIATED`, `PENDING`, `SUCCESS`, `FAILED`, `REFUNDED`
- **`ReviewStatus`**: `PENDING`, `APPROVED`, `REJECTED`
- **`InquiryStatus`**: `NEW`, `IN_PROGRESS`, `RESOLVED`, `CLOSED`
- **`GuestType`**: `ADULT`, `CHILD`

---

## 4. Key Indexes & Integrity Rules

- **Unique indexes:** `roles.name`, `users.username`, `users.email`, `destinations.slug`, `tour_packages.slug`, `bookings.booking_reference`, `payments.transaction_ref`.
- **Composite unique indexes:** `package_destinations(package_id, destination_id)`, `itinerary_days(package_id, day_number)`.
- **Performance indexes:** `bookings(user_id, created_at)`, `bookings(booking_status)`, `tour_packages(departure_city, active)`, `payments(booking_id, status)`, `reviews(package_id, status)`, `contact_inquiries(status, created_at)`.
- **Monetary precision:** Always `DECIMAL(10, 2)` in SQL and `BigDecimal` in Java — never `float` or `double`.
- **No sensitive payment data:** `payments` stores only gateway references and status — **never** card numbers, CVV, CVC, or expiry dates.
- **Seed data:** Clean synthetic/demo seed data only; admin user seeded securely from environment variables.
