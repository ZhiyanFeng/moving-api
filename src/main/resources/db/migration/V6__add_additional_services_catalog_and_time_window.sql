-- Replaces the hardcoded AdditionalServiceType enum / rfqs.additional_services
-- JSONB column with normalized lookup + junction tables, and adds the RFQ
-- time_window column. Pre-production: no backfill of existing rows needed.

-- 1. Lookup table for additional services (add-ons)
CREATE TABLE additional_services (
    id            BIGSERIAL PRIMARY KEY,
    code          VARCHAR(50)  UNIQUE NOT NULL,   -- e.g., 'ASSEMBLY_DISASSEMBLY'
    label         VARCHAR(100) NOT NULL,          -- e.g., 'Assembly & Disassembly'
    is_active     BOOLEAN      NOT NULL DEFAULT TRUE,
    display_order INT          NOT NULL DEFAULT 0,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by    VARCHAR(255),
    updated_by    VARCHAR(255)
);

-- 2. Junction table mapping applicable add-ons per moving_service
CREATE TABLE moving_service_additional_services (
    moving_service_id     BIGINT NOT NULL REFERENCES moving_services(id)     ON DELETE CASCADE,
    additional_service_id BIGINT NOT NULL REFERENCES additional_services(id) ON DELETE CASCADE,
    PRIMARY KEY (moving_service_id, additional_service_id)
);

-- 3. Update rfqs: add time_window and drop the old JSONB additional_services column
ALTER TABLE rfqs
    ADD COLUMN time_window VARCHAR(20) NOT NULL DEFAULT 'MORNING'
        CHECK (time_window IN ('MORNING', 'AFTERNOON', 'EVENING')),
    DROP COLUMN IF EXISTS additional_services;

ALTER TABLE rfqs ALTER COLUMN time_window DROP DEFAULT;

-- 4. Junction table storing selected add-ons on each RFQ
CREATE TABLE rfq_additional_services (
    rfq_id                UUID   NOT NULL REFERENCES rfqs(id)                ON DELETE CASCADE,
    additional_service_id BIGINT NOT NULL REFERENCES additional_services(id) ON DELETE RESTRICT,
    PRIMARY KEY (rfq_id, additional_service_id)
);

CREATE INDEX idx_rfq_additional_services_service_id
    ON rfq_additional_services(additional_service_id);

-- 5. Seed initial add-ons (with combined Assembly & Disassembly)
INSERT INTO additional_services (code, label, display_order) VALUES
  ('ASSEMBLY_DISASSEMBLY', 'Assembly & Disassembly', 1),
  ('PACKING_UNPACKING',    'Packing & Unpacking',    2),
  ('MOVING_BLANKETS',      'Moving Blankets',        3),
  ('BOXES_SUPPLIES',       'Boxes & Supplies',       4),
  ('TV_WALL_MOUNTING',     'TV Unmounting / Mount',  5),
  ('JUNK_REMOVAL',         'Old Item Disposal',      6);

-- 6. Seed applicable moving_services mappings
INSERT INTO moving_service_additional_services (moving_service_id, additional_service_id)
SELECT ms.id, a.id
FROM moving_services ms
CROSS JOIN additional_services a
WHERE ms.code IN ('RESIDENTIAL_MOVING', 'SMALL_MOVING')
  AND a.code IN ('ASSEMBLY_DISASSEMBLY', 'PACKING_UNPACKING', 'MOVING_BLANKETS', 'BOXES_SUPPLIES');
