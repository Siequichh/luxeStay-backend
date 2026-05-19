-- =============================================================================
-- LuxeStay — V1: Full schema.
-- Flyway owns all DDL. Hibernate: ddl-auto=none.
-- Future changes go in V2__..., V3__..., etc.
-- =============================================================================

CREATE EXTENSION IF NOT EXISTS pgcrypto;

-- ---------------------------------------------------------------------------
-- 1. UBIGEO
-- ---------------------------------------------------------------------------
CREATE TABLE ubigeo (
    id              BIGINT       NOT NULL,
    department_code VARCHAR(2)   NOT NULL,
    province_code   VARCHAR(2)   NOT NULL,
    district_code   VARCHAR(2)   NOT NULL,
    department_name VARCHAR(150) NOT NULL,
    province_name   VARCHAR(150) NOT NULL,
    district_name   VARCHAR(150) NOT NULL,
    country         VARCHAR(50)  NOT NULL,
    reniec_code     VARCHAR(6)   NOT NULL,
    available       SMALLINT     NOT NULL DEFAULT 1,
    created_at      TIMESTAMP,
    created_by      VARCHAR(255),
    modified_at     TIMESTAMP,
    modified_by     VARCHAR(255),
    PRIMARY KEY (id)
);

-- ---------------------------------------------------------------------------
-- 2. USERS
-- ---------------------------------------------------------------------------
CREATE TABLE users (
    id                BIGSERIAL    PRIMARY KEY,
    email             VARCHAR(150) NOT NULL,
    password_hash     VARCHAR(255),
    full_name         VARCHAR(120) NOT NULL,
    phone             VARCHAR(20),
    role              VARCHAR(2)   NOT NULL,
    auth_provider     VARCHAR(2)   NOT NULL,
    google_id         VARCHAR(100),
    is_active         BOOLEAN      NOT NULL DEFAULT TRUE,
    is_email_verified BOOLEAN      NOT NULL DEFAULT FALSE,
    last_login_at     TIMESTAMPTZ,
    created_at        TIMESTAMP    NOT NULL,
    modified_at       TIMESTAMP    NOT NULL,
    created_by        VARCHAR(255),
    modified_by       VARCHAR(255),
    CONSTRAINT uq_users_email     UNIQUE (email),
    CONSTRAINT uq_users_google_id UNIQUE (google_id)
);

-- ---------------------------------------------------------------------------
-- 3. HOTELS
-- city/country replaced by ubigeo_id (FK → ubigeo).
-- manager_id: el HOTEL_MANAGER propietario del hotel (nullable; NULL hasta que el admin lo asigne).
--             Un usuario puede gestionar múltiples hoteles → FK en hotels, no en users.
-- ---------------------------------------------------------------------------
CREATE TABLE hotels (
    id          BIGSERIAL    PRIMARY KEY,
    name        VARCHAR(200) NOT NULL,
    description TEXT         NOT NULL,
    address     VARCHAR(300) NOT NULL,
    ubigeo_id   BIGINT       NOT NULL,
    manager_id  BIGINT,
    timezone    VARCHAR(60)  NOT NULL DEFAULT 'America/Lima',
    latitude    NUMERIC(9,6),
    longitude   NUMERIC(9,6),
    star_rating SMALLINT,
    is_active   BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at  TIMESTAMP    NOT NULL,
    modified_at TIMESTAMP    NOT NULL,
    created_by  VARCHAR(255),
    modified_by VARCHAR(255),
    CONSTRAINT fk_hotels_ubigeo  FOREIGN KEY (ubigeo_id)  REFERENCES ubigeo(id),
    CONSTRAINT fk_hotels_manager FOREIGN KEY (manager_id) REFERENCES users(id) ON DELETE SET NULL
);

-- ---------------------------------------------------------------------------
-- 4. AMENITIES
-- ---------------------------------------------------------------------------
CREATE TABLE amenities (
    id          BIGSERIAL    PRIMARY KEY,
    name        VARCHAR(100) NOT NULL,
    icon        VARCHAR(80)  NOT NULL,
    category    VARCHAR(2)   NOT NULL,
    description VARCHAR(255),
    created_at  TIMESTAMP    NOT NULL,
    modified_at TIMESTAMP    NOT NULL,
    created_by  VARCHAR(255),
    modified_by VARCHAR(255),
    CONSTRAINT uq_amenities_name UNIQUE (name)
);

-- ---------------------------------------------------------------------------
-- 5. ROOM TYPES
-- ---------------------------------------------------------------------------
CREATE TABLE room_types (
    id               BIGSERIAL     PRIMARY KEY,
    hotel_id         BIGINT        NOT NULL,
    name             VARCHAR(100)  NOT NULL,
    category         VARCHAR(2)    NOT NULL,
    description      TEXT          NOT NULL,
    max_guests       SMALLINT      NOT NULL,
    area_sqm         NUMERIC(6,2)  NOT NULL,
    base_price_night NUMERIC(10,2) NOT NULL,
    base_price_hour  NUMERIC(10,2),
    allows_velocity  BOOLEAN       NOT NULL DEFAULT FALSE,
    thumbnail_url    TEXT,
    is_active        BOOLEAN       NOT NULL DEFAULT TRUE,
    created_at       TIMESTAMP     NOT NULL,
    modified_at      TIMESTAMP     NOT NULL,
    created_by       VARCHAR(255),
    modified_by      VARCHAR(255),
    CONSTRAINT fk_room_types_hotel FOREIGN KEY (hotel_id) REFERENCES hotels(id)
);

-- ---------------------------------------------------------------------------
-- 6. ROOM TYPE AMENITIES
-- ---------------------------------------------------------------------------
CREATE TABLE room_type_amenities (
    room_type_id     BIGINT       NOT NULL,
    amenity_id       BIGINT       NOT NULL,
    is_complimentary BOOLEAN      NOT NULL DEFAULT TRUE,
    extra_cost       NUMERIC(8,2) DEFAULT 0,
    PRIMARY KEY (room_type_id, amenity_id),
    CONSTRAINT fk_rta_room_type FOREIGN KEY (room_type_id) REFERENCES room_types(id),
    CONSTRAINT fk_rta_amenity   FOREIGN KEY (amenity_id)   REFERENCES amenities(id)
);

-- ---------------------------------------------------------------------------
-- 7. ROOM IMAGES
-- ---------------------------------------------------------------------------
CREATE TABLE room_images (
    id            BIGSERIAL    PRIMARY KEY,
    room_type_id  BIGINT       NOT NULL,
    image_url     TEXT         NOT NULL,
    alt_text      VARCHAR(200),
    display_order SMALLINT     NOT NULL DEFAULT 0,
    is_primary    BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at    TIMESTAMP    NOT NULL,
    modified_at   TIMESTAMP    NOT NULL,
    created_by    VARCHAR(255),
    modified_by   VARCHAR(255),
    CONSTRAINT fk_room_images_room_type FOREIGN KEY (room_type_id) REFERENCES room_types(id)
);

-- ---------------------------------------------------------------------------
-- 8. ROOM TAGS
-- ---------------------------------------------------------------------------
CREATE TABLE room_tags (
    id           BIGSERIAL  PRIMARY KEY,
    room_type_id BIGINT     NOT NULL,
    tag          VARCHAR(2) NOT NULL,
    CONSTRAINT uq_room_tags_type_tag  UNIQUE (room_type_id, tag),
    CONSTRAINT fk_room_tags_room_type FOREIGN KEY (room_type_id) REFERENCES room_types(id)
);

-- ---------------------------------------------------------------------------
-- 9. SEASONAL PRICING
-- ---------------------------------------------------------------------------
CREATE TABLE seasonal_pricing (
    id               BIGSERIAL    PRIMARY KEY,
    room_type_id     BIGINT       NOT NULL,
    name             VARCHAR(100) NOT NULL,
    start_date       DATE         NOT NULL,
    end_date         DATE         NOT NULL,
    price_multiplier NUMERIC(4,2) NOT NULL,
    is_active        BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at       TIMESTAMP    NOT NULL,
    modified_at      TIMESTAMP    NOT NULL,
    created_by       VARCHAR(255),
    modified_by      VARCHAR(255),
    CONSTRAINT fk_seasonal_pricing_room_type FOREIGN KEY (room_type_id) REFERENCES room_types(id),
    CONSTRAINT chk_seasonal_dates            CHECK (end_date > start_date),
    CONSTRAINT chk_seasonal_multiplier       CHECK (price_multiplier BETWEEN 0.1 AND 10.0)
);

-- ---------------------------------------------------------------------------
-- 10. ROOMS
-- ---------------------------------------------------------------------------
CREATE TABLE rooms (
    id           BIGSERIAL   PRIMARY KEY,
    room_type_id BIGINT      NOT NULL,
    hotel_id     BIGINT      NOT NULL,
    room_number  VARCHAR(10),
    floor        SMALLINT    NOT NULL,
    status       VARCHAR(2)  NOT NULL DEFAULT '01',
    is_active    BOOLEAN     NOT NULL DEFAULT TRUE,
    notes        TEXT,
    created_at   TIMESTAMP   NOT NULL,
    modified_at  TIMESTAMP   NOT NULL,
    created_by   VARCHAR(255),
    modified_by  VARCHAR(255),
    CONSTRAINT uq_rooms_hotel_room_number UNIQUE (hotel_id, room_number),
    CONSTRAINT fk_rooms_room_type         FOREIGN KEY (room_type_id) REFERENCES room_types(id),
    CONSTRAINT fk_rooms_hotel             FOREIGN KEY (hotel_id)     REFERENCES hotels(id)
);

-- ---------------------------------------------------------------------------
-- 11. REFRESH TOKENS
-- ---------------------------------------------------------------------------
CREATE TABLE refresh_tokens (
    id             BIGSERIAL    PRIMARY KEY,
    user_id        BIGINT       NOT NULL,
    token          VARCHAR(512) NOT NULL,
    device_info    VARCHAR(255),
    ip_address     VARCHAR(45),
    expires_at     TIMESTAMPTZ  NOT NULL,
    is_revoked     BOOLEAN      NOT NULL DEFAULT FALSE,
    revoked_reason VARCHAR(100),
    created_at     TIMESTAMPTZ  NOT NULL,
    CONSTRAINT uq_refresh_tokens_token UNIQUE (token),
    CONSTRAINT fk_refresh_tokens_user  FOREIGN KEY (user_id) REFERENCES users(id)
);

-- ---------------------------------------------------------------------------
-- 12. PASSWORD RESET TOKENS
-- ---------------------------------------------------------------------------
CREATE TABLE password_reset_tokens (
    id         BIGSERIAL    PRIMARY KEY,
    user_id    BIGINT       NOT NULL,
    token      VARCHAR(255) NOT NULL,
    expires_at TIMESTAMPTZ  NOT NULL,
    used       BOOLEAN      NOT NULL DEFAULT FALSE,
    used_at    TIMESTAMPTZ,
    created_at TIMESTAMPTZ  NOT NULL,
    CONSTRAINT uq_password_reset_tokens_token UNIQUE (token),
    CONSTRAINT fk_password_reset_tokens_user  FOREIGN KEY (user_id) REFERENCES users(id)
);

-- ---------------------------------------------------------------------------
-- 13. BOOKINGS
-- ---------------------------------------------------------------------------
CREATE TABLE bookings (
    id                      BIGSERIAL     PRIMARY KEY,
    reference_code          VARCHAR(20)   NOT NULL,
    user_id                 BIGINT,
    room_id                 BIGINT        NOT NULL,
    room_type_id            BIGINT        NOT NULL,
    booking_type            VARCHAR(2)    NOT NULL,
    check_in_date           DATE          NOT NULL,
    check_out_date          DATE          NOT NULL,
    check_in_time           TIME,
    check_out_time          TIME,
    num_guests              SMALLINT      NOT NULL,
    num_children            SMALLINT      NOT NULL DEFAULT 0,
    base_amount             NUMERIC(12,2) NOT NULL,
    service_fee             NUMERIC(10,2) NOT NULL DEFAULT 0,
    taxes                   NUMERIC(10,2) NOT NULL DEFAULT 0,
    total_amount            NUMERIC(12,2) NOT NULL,
    currency                VARCHAR(3)    NOT NULL DEFAULT 'PEN',
    status                  VARCHAR(2)    NOT NULL DEFAULT '01',
    free_cancellation_until TIMESTAMPTZ,
    cancellation_reason     TEXT,
    created_at              TIMESTAMP     NOT NULL,
    modified_at             TIMESTAMP     NOT NULL,
    created_by              VARCHAR(255),
    modified_by             VARCHAR(255),
    CONSTRAINT uq_bookings_reference_code UNIQUE (reference_code),
    CONSTRAINT fk_bookings_user           FOREIGN KEY (user_id)      REFERENCES users(id),
    CONSTRAINT fk_bookings_room           FOREIGN KEY (room_id)       REFERENCES rooms(id),
    CONSTRAINT fk_bookings_room_type      FOREIGN KEY (room_type_id)  REFERENCES room_types(id)
);

-- ---------------------------------------------------------------------------
-- 14. VELOCITY BLOCKS
-- ---------------------------------------------------------------------------
CREATE TABLE velocity_blocks (
    id          BIGSERIAL     PRIMARY KEY,
    room_id     BIGINT        NOT NULL,
    booking_id  BIGINT,
    block_date  DATE          NOT NULL,
    start_time  TIME          NOT NULL,
    end_time    TIME          NOT NULL,
    status      VARCHAR(2)    NOT NULL DEFAULT '01',
    price_block NUMERIC(10,2) NOT NULL,
    created_at  TIMESTAMP     NOT NULL,
    modified_at TIMESTAMP     NOT NULL,
    created_by  VARCHAR(255),
    modified_by VARCHAR(255),
    CONSTRAINT fk_velocity_blocks_room    FOREIGN KEY (room_id)    REFERENCES rooms(id),
    CONSTRAINT fk_velocity_blocks_booking FOREIGN KEY (booking_id) REFERENCES bookings(id),
    CONSTRAINT chk_velocity_times         CHECK (end_time > start_time)
);

-- ---------------------------------------------------------------------------
-- 15. ROOM AVAILABILITY
-- ---------------------------------------------------------------------------
CREATE TABLE room_availability (
    id             BIGSERIAL    PRIMARY KEY,
    room_id        BIGINT       NOT NULL,
    available_date DATE         NOT NULL,
    is_available   BOOLEAN      NOT NULL DEFAULT TRUE,
    booking_id     BIGINT,
    blocked_reason VARCHAR(200),
    created_at     TIMESTAMP    NOT NULL,
    modified_at    TIMESTAMP    NOT NULL,
    created_by     VARCHAR(255),
    modified_by    VARCHAR(255),
    CONSTRAINT fk_room_availability_room    FOREIGN KEY (room_id)    REFERENCES rooms(id),
    CONSTRAINT fk_room_availability_booking FOREIGN KEY (booking_id) REFERENCES bookings(id)
);

-- ---------------------------------------------------------------------------
-- 16. PAYMENTS
-- ---------------------------------------------------------------------------
CREATE TABLE payments (
    id               BIGSERIAL     PRIMARY KEY,
    booking_id       BIGINT        NOT NULL,
    transaction_id   VARCHAR(200),
    amount           NUMERIC(12,2) NOT NULL,
    currency         VARCHAR(3)    NOT NULL DEFAULT 'PEN',
    method           VARCHAR(2)    NOT NULL,
    status           VARCHAR(2)    NOT NULL DEFAULT '01',
    gateway_name     VARCHAR(50),
    gateway_response JSONB,
    failure_reason   TEXT,
    paid_at          TIMESTAMPTZ,
    refund_amount    NUMERIC(12,2),
    created_at       TIMESTAMP     NOT NULL,
    modified_at      TIMESTAMP     NOT NULL,
    created_by       VARCHAR(255),
    modified_by      VARCHAR(255),
    CONSTRAINT uq_payments_transaction_id UNIQUE (transaction_id),
    CONSTRAINT fk_payments_booking        FOREIGN KEY (booking_id) REFERENCES bookings(id)
);

-- ---------------------------------------------------------------------------
-- 17. GUEST DETAILS
-- ---------------------------------------------------------------------------
CREATE TABLE guest_details (
    id              BIGSERIAL    PRIMARY KEY,
    booking_id      BIGINT       NOT NULL,
    first_name      VARCHAR(80)  NOT NULL,
    last_name       VARCHAR(80)  NOT NULL,
    email           VARCHAR(150) NOT NULL,
    phone           VARCHAR(30)  NOT NULL,
    save_for_future BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at      TIMESTAMP    NOT NULL,
    modified_at     TIMESTAMP    NOT NULL,
    created_by      VARCHAR(255),
    modified_by     VARCHAR(255),
    CONSTRAINT uq_guest_details_booking_id UNIQUE (booking_id),
    CONSTRAINT fk_guest_details_booking    FOREIGN KEY (booking_id) REFERENCES bookings(id)
);

-- ---------------------------------------------------------------------------
-- 18. QR CODES
-- ---------------------------------------------------------------------------
CREATE TABLE qr_codes (
    id                 BIGSERIAL    PRIMARY KEY,
    booking_id         BIGINT       NOT NULL,
    token              VARCHAR(255) NOT NULL,
    qr_image_url       TEXT,
    is_used            BOOLEAN      NOT NULL DEFAULT FALSE,
    scanned_at         TIMESTAMPTZ,
    scanned_by_user_id BIGINT,
    expires_at         TIMESTAMPTZ  NOT NULL,
    created_at         TIMESTAMPTZ  NOT NULL,
    CONSTRAINT uq_qr_codes_booking_id UNIQUE (booking_id),
    CONSTRAINT uq_qr_codes_token      UNIQUE (token),
    CONSTRAINT fk_qr_codes_booking    FOREIGN KEY (booking_id)         REFERENCES bookings(id),
    CONSTRAINT fk_qr_codes_scanned_by FOREIGN KEY (scanned_by_user_id) REFERENCES users(id)
);

-- ---------------------------------------------------------------------------
-- 19. REVIEWS
-- ---------------------------------------------------------------------------
CREATE TABLE reviews (
    id           BIGSERIAL   PRIMARY KEY,
    booking_id   BIGINT      NOT NULL,
    user_id      BIGINT      NOT NULL,
    room_type_id BIGINT      NOT NULL,
    rating       SMALLINT    NOT NULL,
    comment      TEXT,
    is_published BOOLEAN     NOT NULL DEFAULT FALSE,
    published_at TIMESTAMPTZ,
    created_at   TIMESTAMP   NOT NULL,
    modified_at  TIMESTAMP   NOT NULL,
    created_by   VARCHAR(255),
    modified_by  VARCHAR(255),
    CONSTRAINT uq_reviews_booking_id UNIQUE (booking_id),
    CONSTRAINT fk_reviews_booking    FOREIGN KEY (booking_id)   REFERENCES bookings(id),
    CONSTRAINT fk_reviews_user       FOREIGN KEY (user_id)      REFERENCES users(id),
    CONSTRAINT fk_reviews_room_type  FOREIGN KEY (room_type_id) REFERENCES room_types(id),
    CONSTRAINT chk_reviews_rating    CHECK (rating BETWEEN 1 AND 5)
);

-- ---------------------------------------------------------------------------
-- 20. NOTIFICATIONS
-- ---------------------------------------------------------------------------
CREATE TABLE notifications (
    id           BIGSERIAL    PRIMARY KEY,
    user_id      BIGINT       NOT NULL,
    type         VARCHAR(2)   NOT NULL,
    title        VARCHAR(200) NOT NULL,
    message      TEXT         NOT NULL,
    reference_id BIGINT,
    is_read      BOOLEAN      NOT NULL DEFAULT FALSE,
    read_at      TIMESTAMPTZ,
    created_at   TIMESTAMP    NOT NULL,
    modified_at  TIMESTAMP    NOT NULL,
    created_by   VARCHAR(255),
    modified_by  VARCHAR(255),
    CONSTRAINT fk_notifications_user FOREIGN KEY (user_id) REFERENCES users(id)
);

-- ---------------------------------------------------------------------------
-- 21. AUDIT LOGS
-- ---------------------------------------------------------------------------
CREATE TABLE audit_logs (
    id          BIGSERIAL   PRIMARY KEY,
    user_id     BIGINT,
    action      VARCHAR(2)  NOT NULL,
    entity_name VARCHAR(80) NOT NULL,
    entity_id   BIGINT,
    old_values  JSONB,
    new_values  JSONB,
    ip_address  VARCHAR(45),
    user_agent  TEXT,
    created_at  TIMESTAMPTZ NOT NULL,
    CONSTRAINT fk_audit_logs_user FOREIGN KEY (user_id) REFERENCES users(id)
);
