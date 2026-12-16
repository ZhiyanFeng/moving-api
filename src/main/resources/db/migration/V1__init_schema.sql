-- =============================================================
-- Schema: Moving API
-- =============================================================
-- Enable UUID extension (PostgreSQL)
CREATE EXTENSION IF NOT EXISTS "uuid-ossp" SCHEMA public;
-- =============================================================
-- Lookup / Status Tables
-- =============================================================
-- request for quotation table
CREATE TABLE rfq_statuses (
    id          BIGSERIAL    PRIMARY KEY,
    name        VARCHAR(50)  NOT NULL UNIQUE,
    description TEXT
);
CREATE TABLE bid_statuses (
    id          BIGSERIAL    PRIMARY KEY,
    name        VARCHAR(50)  NOT NULL UNIQUE,
    description TEXT
);
CREATE TABLE booking_statuses (
    id          BIGSERIAL    PRIMARY KEY,
    name        VARCHAR(50)  NOT NULL UNIQUE,
    description TEXT,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE countries (
    id         BIGSERIAL    PRIMARY KEY,
    code       VARCHAR(2)   NOT NULL UNIQUE, -- ISO 3166-1 alpha-2, e.g. 'US', 'CA'
    name       VARCHAR(100) NOT NULL UNIQUE,
    -- Deprecation flag: retire a region from active use without breaking
    -- historical FK references (e.g. addresses/mover_service_areas).
    is_active  BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE subdivisions (
    id          BIGSERIAL    PRIMARY KEY,
    country_id  BIGINT       NOT NULL REFERENCES countries(id) ON DELETE CASCADE,
    code        VARCHAR(10)  NOT NULL, -- e.g. 'ON', 'NY', 'WA'
    name        VARCHAR(100) NOT NULL, -- e.g. 'Ontario', 'New York', 'Washington'
    is_active   BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (country_id, code)
);
CREATE TABLE metro_areas (
    id              BIGSERIAL    PRIMARY KEY,
    subdivision_id  BIGINT       NOT NULL REFERENCES subdivisions(id) ON DELETE CASCADE,
    name            VARCHAR(150) NOT NULL, -- e.g. 'Greater Toronto Area'
    description     TEXT,
    is_active       BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (subdivision_id, name)
);
CREATE TABLE sub_areas (
    id             BIGSERIAL    PRIMARY KEY,
    metro_area_id  BIGINT       NOT NULL REFERENCES metro_areas(id) ON DELETE CASCADE,
    name           VARCHAR(150) NOT NULL, -- e.g. 'Downtown Toronto', 'North York'
    description    TEXT,
    is_active      BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at     TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at     TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (metro_area_id, name)
);
-- Maps a Google-geocoded city name (RfqAddress.city, i.e. Google's
-- "locality") to the metro area it belongs to, so an RFQ's origin address
-- can be resolved to a metro_area_id at creation time without needing
-- postal-code or boundary-polygon data. Lookup key is stored lowercase;
-- GeographyResolutionService normalizes the incoming city name the same way.
CREATE TABLE metro_area_city_aliases (
    city_name     VARCHAR(100) PRIMARY KEY,
    metro_area_id BIGINT NOT NULL REFERENCES metro_areas(id) ON DELETE CASCADE
);

CREATE TABLE moving_services (
    id          BIGSERIAL    PRIMARY KEY,
    code        VARCHAR(100) NOT NULL UNIQUE,
    name        VARCHAR(100) NOT NULL,
    description TEXT,
    is_active   BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Fixed catalog of dwelling/property classifications shared across all
-- moving services (Residential, Small Moving, etc.), used to drive
-- per-stop access questions (ask_elevator) and backend cubic-feet
-- estimation (base_cubic_feet). Replaces the old per-service move_scopes
-- table: property type is orthogonal to "how much stuff" (rooms_to_move)
-- and applies uniformly regardless of which service the RFQ is for.
CREATE TABLE property_types (
    id               BIGSERIAL     PRIMARY KEY,
    slug             VARCHAR(50)   NOT NULL UNIQUE,   -- e.g. 'house', 'apartment'
    display_name     VARCHAR(100)  NOT NULL,          -- e.g. 'House', 'Apartment'
    base_cubic_feet  INT           NOT NULL CHECK (base_cubic_feet >= 0),
    ask_elevator     BOOLEAN       NOT NULL DEFAULT FALSE,
    display_order    INT           NOT NULL DEFAULT 0,
    is_active        BOOLEAN       NOT NULL DEFAULT TRUE,
    created_at       TIMESTAMPTZ   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       TIMESTAMPTZ   NOT NULL DEFAULT CURRENT_TIMESTAMP
);
-- =============================================================
-- Core Tables
-- =============================================================
CREATE TABLE users (
    -- 1. Identity & Auth Mapping
    id                UUID         PRIMARY KEY DEFAULT uuid_generate_v4(),
    firebase_uid      VARCHAR(128) NOT NULL,
    email             VARCHAR(255) NOT NULL,

    -- 2. Profile Info
    first_name        VARCHAR(100) NOT NULL,
    last_name         VARCHAR(100) NOT NULL,
    phone_number      VARCHAR(50)  NOT NULL,
    avatar_url        TEXT,

    -- 3. Live Marketplace Aggregates
    -- This stores the rolling average calculated from the review table
    rating_avg        NUMERIC(3,2) NOT NULL DEFAULT 5.00 CHECK (rating_avg BETWEEN 0 AND 5),
    completed_moves   INT          NOT NULL DEFAULT 0 CHECK (completed_moves >= 0),
    canceled_moves    INT          NOT NULL DEFAULT 0 CHECK (canceled_moves >= 0),

    -- 4. Audit Metadata
    created_at        TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at        TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,

    -- 5. Soft Delete: account deletion must preserve historical moves/payments
    -- referencing this user, so we mark rather than hard-delete. Uniqueness on
    -- email/firebase_uid is enforced only among non-deleted rows (see partial
    -- unique indexes below), allowing the same email to be reused later.
    deleted_at        TIMESTAMPTZ
);

-- Index for searching users
CREATE INDEX idx_users_firebase_uid ON users(firebase_uid);

CREATE TABLE addresses (
    id                     UUID          PRIMARY KEY DEFAULT uuid_generate_v4(),
    user_id                UUID          REFERENCES users(id) ON DELETE CASCADE,

    -- Google Maps Identifiers. Nullable: addresses auto-saved from an
    -- accepted RFQ's origin/destination snapshot (see
    -- AddressService.saveFromRfq / MoveService) may lack a resolved
    -- place_id/coordinates if the customer typed a free-form address.
    google_place_id        VARCHAR(255), -- Essential for Google Terms compliance when present
    formatted_address      TEXT          NOT NULL, -- Full string from Google

    -- Coordinates for instant mapping
    latitude               DECIMAL(10,8),
    longitude              DECIMAL(11,8),

    -- Parsing for specific business logic (taxing, dispatching)
    postal_code            VARCHAR(20),
    city                   VARCHAR(100),
    state_province         VARCHAR(100),
    country                VARCHAR(100),

    -- Custom Logistics (Google doesn't provide this)
    label                  VARCHAR(50), -- e.g., 'Home', 'Office', 'Storage'
    unit_apartment_number  VARCHAR(20),
    has_elevator           BOOLEAN       NOT NULL DEFAULT FALSE,
    -- Flights of stairs to carry items if there's no elevator; mirrors
    -- RfqAddress.stairsFlights so the booked move keeps this detail.
    stairs_flights         INTEGER       CHECK (stairs_flights >= 0),
    parking_type           VARCHAR(20)   CHECK (parking_type IN ('DRIVEWAY', 'STREET', 'LOADING_DOCK')),
    parking_notes          TEXT,

    -- Soft delete: keep the row intact so historical moves that reference
    -- this address via pickup_address_id/dropoff_address_id remain valid.
    deleted_at             TIMESTAMPTZ,

    created_at             TIMESTAMPTZ   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at             TIMESTAMPTZ   NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE movers (
    id           UUID         PRIMARY KEY DEFAULT uuid_generate_v4(),
    firebase_uid VARCHAR(128) NOT NULL,
    name         VARCHAR(255) NOT NULL,
    company_name VARCHAR(255),
    email        VARCHAR(255) NOT NULL,
    phone_number VARCHAR(50),
    address      TEXT,
    description  TEXT,
    avatar_url   TEXT,
    vehicle_url  TEXT,
    -- True once the mover has finished onboarding (added service areas and
    -- moving services), false while mid-flow after "Save & Finish Later".
    profile_completed BOOLEAN NOT NULL DEFAULT false,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at   TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by   VARCHAR(255),
    updated_by   VARCHAR(255),
    -- Soft delete: a mover with bid/move history must not be hard-deleted
    -- (would cascade into bids/moves/payments). Email uniqueness is enforced
    -- only among non-deleted rows (see partial unique index below).
    deleted_at   TIMESTAMPTZ,
    -- Denormalized rating cache (see mover_reviews below). NULL average_rating
    -- distinguishes unrated new movers from 0-rated.
    average_rating NUMERIC(3,2) CHECK (average_rating BETWEEN 0 AND 5),
    review_count    INT NOT NULL DEFAULT 0 CHECK (review_count >= 0)
);

-- Index for searching movers
CREATE INDEX idx_movers_firebase_uid ON movers(firebase_uid);

CREATE TABLE mover_service_areas (
    mover_id    UUID   NOT NULL REFERENCES movers(id)     ON DELETE CASCADE,
    sub_area_id BIGINT NOT NULL REFERENCES sub_areas(id)  ON DELETE CASCADE,
    -- Mover-wide flag, denormalized onto every row for that mover (all rows
    -- for a given mover_id always carry the same value).
    accepts_long_distance BOOLEAN NOT NULL DEFAULT false,
    PRIMARY KEY (mover_id, sub_area_id)
);
CREATE TABLE mover_services (
    mover_id   UUID   NOT NULL REFERENCES movers(id)           ON DELETE CASCADE,
    service_id BIGINT NOT NULL REFERENCES moving_services(id)  ON DELETE CASCADE,
    PRIMARY KEY (mover_id, service_id)
);

-- request for quotation (RFQ) table, representing a customer's request for moving services
CREATE TABLE rfqs (
    id                  UUID  PRIMARY KEY DEFAULT uuid_generate_v4(),
    user_id             UUID  NOT NULL REFERENCES users(id)             ON DELETE CASCADE,
    service_id          BIGINT         REFERENCES moving_services(id),
    status_id           BIGINT NOT NULL REFERENCES rfq_statuses(id),
    origin_address      JSONB NOT NULL,
    destination_address JSONB NOT NULL,

    -- Both stops must carry a resolved property_type slug (validated
    -- against property_types by RfqService before save); enforced here as
    -- a defense-in-depth guard against bypassing the service layer.
    CONSTRAINT chk_origin_address_property_type
        CHECK (jsonb_typeof(origin_address -> 'property_type') = 'string'
               AND length(origin_address ->> 'property_type') > 0),
    CONSTRAINT chk_destination_address_property_type
        CHECK (jsonb_typeof(destination_address -> 'property_type') = 'string'
               AND length(destination_address ->> 'property_type') > 0),

    move_date           DATE  NOT NULL,

    -- Lets the customer signal they can shift the move date by a few days if
    -- it helps match with a mover, without changing the requested move_date.
    is_flexible_date    BOOLEAN NOT NULL DEFAULT FALSE,

    notes               TEXT,

    -- Ad-hoc items needing special handling (e.g. piano, pool table), captured
    -- as free-form JSON since there is no inventory catalog table backing this.
    specialty_items     JSONB NOT NULL DEFAULT '[]'::jsonb,

    -- Optional extra services selected from the fixed catalog in
    -- AdditionalServiceType (e.g. packing help), captured as a JSON array
    -- since there is no need for a join table on this small, fixed set.
    additional_services JSONB NOT NULL DEFAULT '[]'::jsonb,

    -- Driving distance between origin/destination, fetched once from the
    -- Google Distance Matrix API at create/update time so movers can see
    -- trip length upfront when bidding. Nullable: left blank if either
    -- address is missing coordinates or the external API call fails.
    estimated_distance_km NUMERIC(10,2),

    -- RFQ's origin metro area, resolved once at creation/update time from
    -- origin_address.city via metro_area_city_aliases (see
    -- GeographyResolutionService / RfqService). Nullable: left blank if the
    -- address's city has no known alias row, so it never blocks RFQ creation.
    origin_metro_area_id BIGINT REFERENCES metro_areas(id),

    -- Customer-selected move size (0 = Studio/Few Specific Items/Storage,
    -- 1 = 1 Bed/Single Room, 2 = 2 Bed, etc.), used with the origin
    -- property type's base_cubic_feet by RfqService to calculate
    -- estimated_cubic_feet below (see RfqService.calculateEstimatedCubicFeet).
    rooms_to_move        INT NOT NULL DEFAULT 0 CHECK (rooms_to_move >= 0),

    -- Backend-calculated truck/crew sizing estimate (see
    -- RfqService.calculateEstimatedCubicFeet); never accepted from the
    -- client directly, always recomputed on create/update.
    estimated_cubic_feet INT NOT NULL DEFAULT 0 CHECK (estimated_cubic_feet >= 0),

    -- Soft delete: lets a customer remove a stale/unwanted RFQ without
    -- destroying bid history tied to it (see BidStatus.WITHDRAWN for the
    -- mover-side equivalent of withdrawing a bid).
    deleted_at          TIMESTAMPTZ,

    created_at          TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by          VARCHAR(255),
    updated_by          VARCHAR(255)
);

-- Supports filtering/sorting active RFQs by estimated size (e.g. a mover
-- browsing only jobs within their truck's capacity); partial since
-- soft-deleted RFQs are never part of that query.
CREATE INDEX idx_rfqs_estimated_cubic_feet ON rfqs(estimated_cubic_feet) WHERE deleted_at IS NULL;

-- Photos attached to an RFQ, stored in S3 and referenced here by object key.
-- A separate table (rather than a JSONB column on rfqs) is used because
-- photos are added/removed independently of the rest of the RFQ and need
-- their own ordering/audit metadata.
CREATE TABLE rfq_photos (
    id            UUID        PRIMARY KEY DEFAULT uuid_generate_v4(),
    rfq_id        UUID        NOT NULL REFERENCES rfqs(id) ON DELETE CASCADE,
    s3_object_key TEXT        NOT NULL,
    display_order SMALLINT    NOT NULL DEFAULT 0,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by    VARCHAR(255),
    updated_by    VARCHAR(255)
);

-- ============================================================================
-- Bids: enum types, truck/charge lookup tables, then bids + child tables
-- ============================================================================
CREATE TYPE bid_pricing_type AS ENUM ('FIXED', 'HOURLY');

CREATE TYPE charge_category_enum AS ENUM (
    'STAIRS',
    'LONG_CARRY',
    'HEAVY_ITEM',
    'PACKING_SUPPLIES',
    'DISASSEMBLY',
    'FUEL_MILEAGE',
    'INSURANCE_UPGRADE',
    'OTHER'
);

CREATE TYPE charge_unit_enum AS ENUM (
    'FLAT',
    'HOURLY',
    'PER_FLIGHT',
    'PER_ITEM',
    'PER_KM'
);

-- Fixed catalog of truck sizes a mover can offer on a bid (see bid_trucks).
CREATE TABLE truck_types (
    code            VARCHAR(30) PRIMARY KEY,
    display_name    VARCHAR(60) NOT NULL,
    capacity_cuft   INTEGER     CHECK (capacity_cuft > 0),
    recommended_for VARCHAR(80),
    is_active       BOOLEAN     NOT NULL DEFAULT TRUE,
    sort_order      INTEGER     NOT NULL DEFAULT 0
);

-- Which charge_unit_enum values are valid/default for a given charge_category_enum,
-- enforced on bid_line_items via fk_valid_category_unit below.
CREATE TABLE category_unit_rules (
    id                UUID                 PRIMARY KEY DEFAULT gen_random_uuid(),
    category          charge_category_enum NOT NULL,
    unit_type         charge_unit_enum     NOT NULL,
    is_default        BOOLEAN              NOT NULL DEFAULT FALSE,
    allow_conditional BOOLEAN              NOT NULL DEFAULT TRUE,
    sort_order        INTEGER              NOT NULL DEFAULT 0,

    CONSTRAINT uq_category_unit UNIQUE (category, unit_type)
);

-- Enforce at most one default unit per category
CREATE UNIQUE INDEX idx_one_default_unit_per_category
    ON category_unit_rules (category)
    WHERE is_default = TRUE;

CREATE TABLE bids (
    id               UUID             PRIMARY KEY DEFAULT gen_random_uuid(), -- PostgreSQL native UUID generator
    mover_id         UUID             NOT NULL REFERENCES movers(id) ON DELETE CASCADE,
    rfq_id           UUID             NOT NULL REFERENCES rfqs(id) ON DELETE CASCADE,
    status_id        BIGINT           NOT NULL REFERENCES bid_statuses(id),

    pricing_type     bid_pricing_type NOT NULL,
    base_price_cents INTEGER          NOT NULL CHECK (base_price_cents > 0),
    min_hours        INT              NOT NULL DEFAULT 0 CHECK (min_hours >= 0),
    crew_size        INT              NOT NULL CHECK (crew_size > 0),

    details          TEXT,
    created_at       TIMESTAMPTZ      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       TIMESTAMPTZ      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by       VARCHAR(255),
    updated_by       VARCHAR(255),

    CONSTRAINT uq_mover_rfq UNIQUE (mover_id, rfq_id),
    CONSTRAINT check_hourly_minimum CHECK (
        (pricing_type = 'FIXED' AND min_hours = 0) OR
        (pricing_type = 'HOURLY' AND min_hours >= 1)
    )
);

CREATE INDEX idx_bids_rfq_id   ON bids(rfq_id);
CREATE INDEX idx_bids_mover_id ON bids(mover_id);

-- Truck(s) a mover is offering to bring for this bid, selected from the
-- fixed truck_types catalog.
CREATE TABLE bid_trucks (
    id              UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    bid_id          UUID        NOT NULL REFERENCES bids(id) ON DELETE CASCADE,
    truck_type_code VARCHAR(30) NOT NULL REFERENCES truck_types(code) ON UPDATE CASCADE,
    quantity        INTEGER     NOT NULL DEFAULT 1 CHECK (quantity > 0),

    CONSTRAINT uq_bid_truck_type UNIQUE (bid_id, truck_type_code)
);

CREATE INDEX idx_bid_trucks_bid_id ON bid_trucks(bid_id);

-- Itemized extra charges on a bid (e.g. stairs, long carry), in addition to
-- the bid's base_price_cents.
CREATE TABLE bid_line_items (
    id               UUID                 PRIMARY KEY DEFAULT gen_random_uuid(),
    bid_id           UUID                 NOT NULL REFERENCES bids(id) ON DELETE CASCADE,
    category         charge_category_enum NOT NULL,
    label            VARCHAR(120)         NOT NULL,
    unit_type        charge_unit_enum     NOT NULL DEFAULT 'FLAT',
    quantity         NUMERIC(6, 2)        NOT NULL DEFAULT 1 CHECK (quantity > 0),
    unit_price_cents INTEGER              NOT NULL CHECK (unit_price_cents >= 0),
    is_conditional   BOOLEAN              NOT NULL DEFAULT FALSE,
    created_at       TIMESTAMPTZ          NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_valid_category_unit
        FOREIGN KEY (category, unit_type)
        REFERENCES category_unit_rules (category, unit_type)
);

CREATE INDEX idx_bid_line_items_bid_id ON bid_line_items(bid_id);

CREATE TABLE moves (
    id              UUID  PRIMARY KEY DEFAULT uuid_generate_v4(),
    -- RESTRICT (not CASCADE): moves are financial/audit records and must
    -- never disappear as a side effect of deleting their originating RFQ or
    -- bid. Combined with soft-delete on rfqs, the underlying row survives.
    rfq_id          UUID  NOT NULL REFERENCES rfqs(id)                  ON DELETE RESTRICT,
    mover_id        UUID  NOT NULL REFERENCES movers(id)                ON DELETE CASCADE,
    customer_id     UUID  NOT NULL REFERENCES users(id)                 ON DELETE RESTRICT,
    bid_id          UUID  NOT NULL REFERENCES bids(id)                  ON DELETE RESTRICT,
    status_id       BIGINT NOT NULL REFERENCES booking_statuses(id),

    -- Operational Links (Points to the addresses table)
    pickup_address_id  UUID REFERENCES addresses(id),
    dropoff_address_id UUID REFERENCES addresses(id),

    -- Historical Snapshots (Locked in at time of billing)
    final_pickup_address_text  TEXT          NOT NULL,
    final_dropoff_address_text TEXT          NOT NULL,
    billed_distance_meters     INT,
    final_price                DECIMAL(10,2),

    scheduled_date  TIMESTAMPTZ NOT NULL,
    notes           TEXT,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by      VARCHAR(255),
    updated_by      VARCHAR(255)
);
CREATE TABLE payments (
    id                        UUID           PRIMARY KEY DEFAULT uuid_generate_v4(),

    -- LINK TO CORE OPERATIONS
    move_id                   UUID           NOT NULL REFERENCES moves(id) ON DELETE RESTRICT,

    -- STRIPE DIRECT MAPS (Replaces lookup tables)
    -- Stripe Native States: 'requires_payment_method', 'processing', 'succeeded', 'canceled'
    stripe_status             VARCHAR(50)    NOT NULL DEFAULT 'requires_payment_method',

    -- STRIPE TRACKING IDS (Crucial for webhooks, customer support, and financial audits)
    stripe_payment_intent_id VARCHAR(255) UNIQUE, -- e.g., 'pi_3MvL...'
    stripe_invoice_id        VARCHAR(255) UNIQUE, -- e.g., 'in_3MvL...' (Only if using Stripe Invoicing)
    stripe_receipt_url       TEXT,                -- Link to Stripe's automatically generated PDF receipt

    -- FINANCIAL DATA
    amount                    DECIMAL(10,2)  NOT NULL CHECK (amount > 0), -- The dollar amount charged
    currency                  VARCHAR(3)     NOT NULL DEFAULT 'CAD', -- Standard ISO currency code (e.g., CAD, USD)

    -- TIMESTAMPS
    created_at                TIMESTAMPTZ    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at                TIMESTAMPTZ    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- =============================================================
-- Mover Ratings & Reviews
-- =============================================================
-- Lookup table mirroring moving_services pattern. Seed rows live in V2
-- alongside the rest of the lookup-table seed data.
CREATE TABLE review_tags (
  id BIGSERIAL PRIMARY KEY,
  code VARCHAR(50) UNIQUE NOT NULL,
  label VARCHAR(100) NOT NULL,
  sentiment VARCHAR(20) NOT NULL CHECK (sentiment IN ('POSITIVE', 'NEGATIVE')),
  is_active BOOLEAN NOT NULL DEFAULT TRUE
);

-- 1:1 with moves(id) guarantees verified bookings and max 1 review per completed move
CREATE TABLE mover_reviews (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  move_id UUID NOT NULL UNIQUE REFERENCES moves(id),   -- 1 review per completed move = "verified"
  mover_id UUID NOT NULL REFERENCES movers(id),
  customer_id UUID NOT NULL REFERENCES users(id),
  rating SMALLINT NOT NULL CHECK (rating BETWEEN 1 AND 5),
  comment TEXT,
  is_verified BOOLEAN NOT NULL DEFAULT TRUE,
  is_visible BOOLEAN NOT NULL DEFAULT TRUE,
  created_at TIMESTAMP NOT NULL DEFAULT now(),
  updated_at TIMESTAMP NOT NULL DEFAULT now(),
  created_by VARCHAR(255),
  updated_by VARCHAR(255)
);

-- Many-to-many join between reviews and lookup tags
CREATE TABLE mover_review_tags (
  review_id UUID REFERENCES mover_reviews(id) ON DELETE CASCADE,
  tag_id BIGINT REFERENCES review_tags(id),
  PRIMARY KEY (review_id, tag_id)
);

-- =============================================================
-- Indexes
-- =============================================================
-- Partial unique indexes: enforce uniqueness only among non-deleted rows,
-- so a soft-deleted user's/mover's email or firebase_uid can be reused.
CREATE UNIQUE INDEX idx_users_email_active        ON users(email)        WHERE deleted_at IS NULL;
CREATE UNIQUE INDEX idx_users_firebase_uid_active ON users(firebase_uid) WHERE deleted_at IS NULL;
CREATE UNIQUE INDEX idx_movers_email_active       ON movers(email)      WHERE deleted_at IS NULL;
CREATE UNIQUE INDEX idx_movers_firebase_uid_active ON movers(firebase_uid) WHERE deleted_at IS NULL;
-- Speed up filtering out soft-deleted rows on frequently-queried tables
CREATE INDEX idx_movers_deleted_at ON movers(deleted_at);
CREATE INDEX idx_rfqs_deleted_at   ON rfqs(deleted_at);

CREATE INDEX idx_mover_service_areas_mover_id    ON mover_service_areas(mover_id);
CREATE INDEX idx_mover_service_areas_sub_area_id ON mover_service_areas(sub_area_id);
CREATE INDEX idx_mover_services_mover_id   ON mover_services(mover_id);
CREATE INDEX idx_mover_services_service_id ON mover_services(service_id);
CREATE INDEX idx_subdivisions_country_id    ON subdivisions(country_id);
CREATE INDEX idx_metro_areas_subdivision_id ON metro_areas(subdivision_id);
CREATE INDEX idx_sub_areas_metro_area_id    ON sub_areas(metro_area_id);
-- Crucial index for fast location lookups
CREATE INDEX idx_addresses_place_id ON addresses(google_place_id);
CREATE INDEX idx_addresses_user_id  ON addresses(user_id);
CREATE INDEX idx_rfqs_user_id    ON rfqs(user_id);
CREATE INDEX idx_rfqs_service_id ON rfqs(service_id);
CREATE INDEX idx_rfqs_status_id  ON rfqs(status_id);
CREATE INDEX idx_rfq_photos_rfq_id ON rfq_photos(rfq_id);
-- idx_bids_rfq_id / idx_bids_mover_id are declared with the bids table above.
CREATE INDEX idx_bids_status_id ON bids(status_id);
CREATE INDEX idx_moves_rfq_id    ON moves(rfq_id);
CREATE INDEX idx_moves_mover_id  ON moves(mover_id);
CREATE INDEX idx_moves_customer_id ON moves(customer_id);
CREATE INDEX idx_moves_bid_id     ON moves(bid_id);
CREATE INDEX idx_moves_status_id ON moves(status_id);
CREATE INDEX idx_moves_pickup_address_id  ON moves(pickup_address_id);
CREATE INDEX idx_moves_dropoff_address_id ON moves(dropoff_address_id);
-- Look up payment info for a specific move instantly
CREATE INDEX idx_payments_move_id ON payments(move_id);
-- Crucial index for when Stripe sends a webhook update using their ID
CREATE INDEX idx_payments_stripe_pi ON payments(stripe_payment_intent_id);
-- Speeds up dashboard/reporting queries filtering by payment status
CREATE INDEX idx_payments_status ON payments(stripe_status);

-- Composite partial index for fast paginated public reads by mover
CREATE INDEX idx_mover_reviews_mover_visible_created
  ON mover_reviews (mover_id, created_at DESC)
  WHERE is_visible = TRUE;
CREATE INDEX idx_mover_reviews_customer_id ON mover_reviews(customer_id);
CREATE INDEX idx_mover_review_tags_tag_id ON mover_review_tags(tag_id);

-- =============================================================
-- Device push-token registry for FCM notifications
-- =============================================================
-- Deliberately has no foreign-key constraints to users/movers:
-- recipient_id + recipient_role together identify the owner, so this table
-- (and the notification feature as a whole) can be lifted into its own
-- microservice later without a cross-schema/cross-database FK dependency.
CREATE TABLE user_devices (
    id              UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    recipient_id    UUID NOT NULL,
    recipient_role  VARCHAR(20) NOT NULL CHECK (recipient_role IN ('USER', 'MOVER')),
    fcm_token       TEXT NOT NULL UNIQUE,
    platform        VARCHAR(20) NOT NULL CHECK (platform IN ('ANDROID', 'IOS')),
    is_active       BOOLEAN NOT NULL DEFAULT TRUE,
    updated_at      TIMESTAMP WITH TIME ZONE DEFAULT NOW()
);

-- Speeds up "find all active devices for this recipient" lookups when
-- dispatching push notifications, without indexing deactivated tokens.
CREATE INDEX idx_user_devices_recipient_active
    ON user_devices (recipient_id, recipient_role)
    WHERE is_active = TRUE;

