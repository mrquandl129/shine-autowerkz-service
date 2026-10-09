-- ============================================================
-- 08-service-quote.sql
-- Tạo bảng service_item, quote, quote_item
-- ============================================================

-- Dynamic categories used by service_item and historical revenue reports.
CREATE TABLE IF NOT EXISTS service_category (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    code            VARCHAR(255) NOT NULL UNIQUE,
    name            VARCHAR(255) NOT NULL,
    description     TEXT,
    sort_order      INTEGER NOT NULL DEFAULT 0,
    active          BOOLEAN NOT NULL DEFAULT TRUE,
    delete_flag     BOOLEAN NOT NULL DEFAULT FALSE,
    created_by      VARCHAR(100),
    updated_by      VARCHAR(100),
    created_at      TIMESTAMP,
    updated_at      TIMESTAMP,
    exclusive_key   INTEGER DEFAULT 0
);

-- ─── service_item ───────────────────────────────────────────
CREATE TABLE IF NOT EXISTS service_item (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name            VARCHAR(255)   NOT NULL,
    category        VARCHAR(50)    NOT NULL,
    category_code   VARCHAR(255),
    brand           VARCHAR(100),
    type_detail     VARCHAR(100),
    warranty        VARCHAR(100),
    price_s         NUMERIC(18, 2),
    price_m         NUMERIC(18, 2),
    price_l         NUMERIC(18, 2),
    price_sedan     NUMERIC(18, 2),
    price_suv       NUMERIC(18, 2),
    price_oversize  NUMERIC(18, 2),
    can_be_bonus    BOOLEAN        NOT NULL DEFAULT FALSE,
    active          BOOLEAN        NOT NULL DEFAULT TRUE,
    description     TEXT,
    sort_order      INTEGER        NOT NULL DEFAULT 0,
    -- BaseEntity fields
    delete_flag     BOOLEAN        NOT NULL DEFAULT FALSE,
    created_by      VARCHAR(100),
    updated_by      VARCHAR(100),
    created_at      TIMESTAMP,
    updated_at      TIMESTAMP,
    exclusive_key   INTEGER        DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_service_item_category ON service_item (category);
CREATE INDEX IF NOT EXISTS idx_service_item_active   ON service_item (active);

-- Order references keep the public legacy/SI_ code and enforce both parent kinds.
-- service_item is created here, after order_service_dtl in 01-schema_v4.sql.
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conrelid = 'order_service_dtl'::regclass
                   AND conname = 'fk_order_service_dtl_legacy_catalog') THEN
        ALTER TABLE order_service_dtl ADD CONSTRAINT fk_order_service_dtl_legacy_catalog
            FOREIGN KEY (legacy_catalog_code) REFERENCES service_catalog(code) NOT VALID;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conrelid = 'order_service_dtl'::regclass
                   AND conname = 'fk_order_service_dtl_service_item') THEN
        ALTER TABLE order_service_dtl ADD CONSTRAINT fk_order_service_dtl_service_item
            FOREIGN KEY (service_item_id) REFERENCES service_item(id) NOT VALID;
    END IF;
END $$;
ALTER TABLE order_service_dtl VALIDATE CONSTRAINT fk_order_service_dtl_legacy_catalog;
ALTER TABLE order_service_dtl VALIDATE CONSTRAINT fk_order_service_dtl_service_item;

-- ─── quote ──────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS quote (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    quote_code      VARCHAR(30)    NOT NULL UNIQUE,
    customer_id     UUID,
    customer_name   VARCHAR(255),
    customer_phone  VARCHAR(20),
    vehicle_id      UUID,
    license_plate   VARCHAR(20),
    car_model       VARCHAR(100),
    car_size        VARCHAR(20),
    quote_date      DATE,
    status          VARCHAR(20)    NOT NULL DEFAULT 'DRAFT',
    subtotal        NUMERIC(18, 2),
    discount        NUMERIC(18, 2) NOT NULL DEFAULT 0,
    extra_charge    NUMERIC(18, 2) NOT NULL DEFAULT 0,
    total           NUMERIC(18, 2),
    notes           TEXT,
    -- BaseEntity fields
    delete_flag     BOOLEAN        NOT NULL DEFAULT FALSE,
    created_by      VARCHAR(100),
    updated_by      VARCHAR(100),
    created_at      TIMESTAMP,
    updated_at      TIMESTAMP,
    exclusive_key   INTEGER        DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_quote_status     ON quote (status);
CREATE INDEX IF NOT EXISTS idx_quote_created_at ON quote (created_at);
CREATE INDEX IF NOT EXISTS idx_quote_phone      ON quote (customer_phone);

-- ─── quote_item ─────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS quote_item (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    quote_id     UUID           NOT NULL REFERENCES quote (id) ON DELETE CASCADE,
    service_id   UUID,
    service_name VARCHAR(255)   NOT NULL,
    brand        VARCHAR(100),
    type_detail  VARCHAR(100),
    warranty     VARCHAR(100),
    price        NUMERIC(18, 2) NOT NULL DEFAULT 0,
    is_bonus     BOOLEAN        NOT NULL DEFAULT FALSE,
    sort_order   INTEGER        NOT NULL DEFAULT 0
);

CREATE INDEX IF NOT EXISTS idx_quote_item_quote_id ON quote_item (quote_id);
