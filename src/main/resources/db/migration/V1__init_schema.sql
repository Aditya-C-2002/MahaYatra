-- MahaYatra Initial Database Schema (MySQL 8 / TiDB compatible)

-- 1. Roles
CREATE TABLE roles (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    name        VARCHAR(30)  NOT NULL,
    description VARCHAR(150) NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_roles_name UNIQUE (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 2. Users
CREATE TABLE users (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    full_name     VARCHAR(100) NOT NULL,
    username      VARCHAR(50)  NOT NULL,
    email         VARCHAR(150) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    phone         VARCHAR(20)  NULL,
    address       VARCHAR(255) NULL,
    enabled       BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uk_users_username UNIQUE (username),
    CONSTRAINT uk_users_email UNIQUE (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Join table: Users <-> Roles (Many-to-Many)
CREATE TABLE user_roles (
    user_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,
    PRIMARY KEY (user_id, role_id),
    CONSTRAINT fk_user_roles_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_user_roles_role FOREIGN KEY (role_id) REFERENCES roles (id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 3. Destinations
CREATE TABLE destinations (
    id                BIGINT       NOT NULL AUTO_INCREMENT,
    name              VARCHAR(120) NOT NULL,
    slug              VARCHAR(140) NOT NULL,
    district          VARCHAR(80)  NOT NULL,
    region            VARCHAR(80)  NULL,
    category          VARCHAR(30)  NOT NULL,
    short_description VARCHAR(300) NOT NULL,
    description       TEXT         NULL,
    best_season       VARCHAR(100) NULL,
    image_url         VARCHAR(255) NULL,
    active            BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at        TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at        TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uk_destinations_slug UNIQUE (slug),
    INDEX idx_destinations_category_active (category, active)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 4. Tour Packages
CREATE TABLE tour_packages (
    id              BIGINT        NOT NULL AUTO_INCREMENT,
    title           VARCHAR(180)  NOT NULL,
    slug            VARCHAR(200)  NOT NULL,
    departure_city  VARCHAR(80)   NOT NULL,
    duration_days   INT           NOT NULL,
    duration_nights INT           NOT NULL,
    original_price  DECIMAL(10,2) NOT NULL,
    selling_price   DECIMAL(10,2) NOT NULL,
    child_price     DECIMAL(10,2) NOT NULL,
    summary         VARCHAR(400)  NOT NULL,
    description     TEXT          NULL,
    inclusions      TEXT          NULL,
    exclusions      TEXT          NULL,
    cover_image_url VARCHAR(255)  NULL,
    featured        BOOLEAN       NOT NULL DEFAULT FALSE,
    data_verified   BOOLEAN       NOT NULL DEFAULT FALSE,
    active          BOOLEAN       NOT NULL DEFAULT TRUE,
    created_by_id   BIGINT        NULL,
    created_at      TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uk_tour_packages_slug UNIQUE (slug),
    CONSTRAINT fk_tour_packages_created_by FOREIGN KEY (created_by_id) REFERENCES users (id) ON DELETE SET NULL,
    INDEX idx_tour_packages_city_active (departure_city, active),
    INDEX idx_tour_packages_featured (featured, active)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 5. Package <-> Destination link table
CREATE TABLE package_destinations (
    id             BIGINT NOT NULL AUTO_INCREMENT,
    package_id     BIGINT NOT NULL,
    destination_id BIGINT NOT NULL,
    visit_order    INT    NOT NULL DEFAULT 1,
    nights_stay    INT    NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    CONSTRAINT uk_pkg_dest UNIQUE (package_id, destination_id),
    CONSTRAINT fk_pkg_dest_package FOREIGN KEY (package_id) REFERENCES tour_packages (id) ON DELETE CASCADE,
    CONSTRAINT fk_pkg_dest_destination FOREIGN KEY (destination_id) REFERENCES destinations (id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 6. Day-wise Itinerary
CREATE TABLE itinerary_days (
    id             BIGINT       NOT NULL AUTO_INCREMENT,
    package_id     BIGINT       NOT NULL,
    day_number     INT          NOT NULL,
    title          VARCHAR(200) NOT NULL,
    description    TEXT         NOT NULL,
    meals_included VARCHAR(100) NULL,
    overnight_city VARCHAR(100) NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_itinerary_pkg_day UNIQUE (package_id, day_number),
    CONSTRAINT fk_itinerary_package FOREIGN KEY (package_id) REFERENCES tour_packages (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 7. Hotel Options
CREATE TABLE hotel_options (
    id                   BIGINT        NOT NULL AUTO_INCREMENT,
    destination_id       BIGINT        NOT NULL,
    name                 VARCHAR(150)  NOT NULL,
    star_rating          TINYINT       NOT NULL,
    room_type            VARCHAR(100)  NOT NULL,
    price_per_night_addon DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    is_demo_placeholder  BOOLEAN       NOT NULL DEFAULT TRUE,
    notes                VARCHAR(300)  NULL,
    active               BOOLEAN       NOT NULL DEFAULT TRUE,
    PRIMARY KEY (id),
    CONSTRAINT fk_hotel_destination FOREIGN KEY (destination_id) REFERENCES destinations (id) ON DELETE RESTRICT,
    INDEX idx_hotel_destination_active (destination_id, active)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 8. Bookings
CREATE TABLE bookings (
    id                  BIGINT        NOT NULL AUTO_INCREMENT,
    booking_reference   VARCHAR(30)   NOT NULL,
    user_id             BIGINT        NOT NULL,
    package_id          BIGINT        NOT NULL,
    hotel_option_id     BIGINT        NULL,
    assigned_agent_id   BIGINT        NULL,
    travel_start_date   DATE          NOT NULL,
    travel_end_date     DATE          NOT NULL,
    adult_count         INT           NOT NULL,
    child_count         INT           NOT NULL DEFAULT 0,
    vehicle_preference  VARCHAR(50)   NULL,
    base_amount         DECIMAL(10,2) NOT NULL,
    hotel_addon_amount  DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    total_amount        DECIMAL(10,2) NOT NULL,
    booking_status      VARCHAR(30)   NOT NULL,
    cancellation_reason TEXT          NULL,
    special_requests    TEXT          NULL,
    created_at          TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uk_bookings_reference UNIQUE (booking_reference),
    CONSTRAINT fk_bookings_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT fk_bookings_package FOREIGN KEY (package_id) REFERENCES tour_packages (id) ON DELETE RESTRICT,
    CONSTRAINT fk_bookings_hotel FOREIGN KEY (hotel_option_id) REFERENCES hotel_options (id) ON DELETE SET NULL,
    CONSTRAINT fk_bookings_agent FOREIGN KEY (assigned_agent_id) REFERENCES users (id) ON DELETE SET NULL,
    INDEX idx_bookings_user_created (user_id, created_at),
    INDEX idx_bookings_status (booking_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 9. Booking Guests (traveler details)
CREATE TABLE booking_guests (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    booking_id    BIGINT       NOT NULL,
    full_name     VARCHAR(120) NOT NULL,
    age           INT          NOT NULL,
    gender        VARCHAR(20)  NULL,
    guest_type    VARCHAR(10)  NOT NULL,
    id_proof_type VARCHAR(40)  NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_guests_booking FOREIGN KEY (booking_id) REFERENCES bookings (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 10. Payments (NO card numbers, CVC, or CVV stored!)
CREATE TABLE payments (
    id                 BIGINT        NOT NULL AUTO_INCREMENT,
    booking_id         BIGINT        NOT NULL,
    transaction_ref    VARCHAR(60)   NOT NULL,
    gateway_name       VARCHAR(30)   NOT NULL,
    gateway_order_id   VARCHAR(100)  NULL,
    gateway_payment_id VARCHAR(100)  NULL,
    amount             DECIMAL(10,2) NOT NULL,
    currency           CHAR(3)       NOT NULL DEFAULT 'INR',
    status             VARCHAR(20)   NOT NULL,
    failure_reason     VARCHAR(255)  NULL,
    paid_at            TIMESTAMP     NULL,
    created_at         TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uk_payments_tx_ref UNIQUE (transaction_ref),
    CONSTRAINT fk_payments_booking FOREIGN KEY (booking_id) REFERENCES bookings (id) ON DELETE RESTRICT,
    INDEX idx_payments_booking_status (booking_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 11. Reviews
CREATE TABLE reviews (
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    user_id    BIGINT       NOT NULL,
    package_id BIGINT       NOT NULL,
    booking_id BIGINT       NULL,
    rating     TINYINT      NOT NULL,
    title      VARCHAR(150) NULL,
    comment    TEXT         NOT NULL,
    status     VARCHAR(20)  NOT NULL DEFAULT 'PENDING',
    created_at TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT fk_reviews_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_reviews_package FOREIGN KEY (package_id) REFERENCES tour_packages (id) ON DELETE CASCADE,
    CONSTRAINT fk_reviews_booking FOREIGN KEY (booking_id) REFERENCES bookings (id) ON DELETE SET NULL,
    INDEX idx_reviews_package_status (package_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 12. Contact Inquiries
CREATE TABLE contact_inquiries (
    id                BIGINT       NOT NULL AUTO_INCREMENT,
    name              VARCHAR(120) NOT NULL,
    email             VARCHAR(150) NOT NULL,
    phone             VARCHAR(20)  NULL,
    subject           VARCHAR(200) NOT NULL,
    message           TEXT         NOT NULL,
    status            VARCHAR(20)  NOT NULL DEFAULT 'NEW',
    assigned_agent_id BIGINT       NULL,
    response_notes    TEXT         NULL,
    created_at        TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at        TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT fk_inquiries_agent FOREIGN KEY (assigned_agent_id) REFERENCES users (id) ON DELETE SET NULL,
    INDEX idx_inquiries_status_created (status, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;