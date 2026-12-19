-- Apply before enabling SI_<UUID> order writes on an existing database.
-- Re-runnable; no order data, service prices or definition status is changed.
BEGIN;

DO $$
BEGIN
    -- PostgreSQL cannot alter a source column once generated columns depend on it.
    IF (SELECT character_maximum_length FROM information_schema.columns
        WHERE table_schema = current_schema() AND table_name = 'order_service_dtl'
          AND column_name = 'service_catalog_code') IS DISTINCT FROM 64 THEN
        ALTER TABLE order_service_dtl ALTER COLUMN service_catalog_code TYPE VARCHAR(64);
    END IF;
END $$;

-- Replace the optional public-column FK atomically with one native FK per parent.
ALTER TABLE order_service_dtl DROP CONSTRAINT IF EXISTS fk_order_service_dtl_catalog;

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

ALTER TABLE service_item ADD COLUMN IF NOT EXISTS category_code VARCHAR(255);

ALTER TABLE order_service_dtl
    ADD COLUMN IF NOT EXISTS legacy_catalog_code VARCHAR(64) GENERATED ALWAYS AS
        (CASE WHEN LEFT(service_catalog_code, 3) <> 'SI_' THEN service_catalog_code END) STORED,
    ADD COLUMN IF NOT EXISTS service_item_id UUID GENERATED ALWAYS AS
        (CASE WHEN LEFT(service_catalog_code, 3) = 'SI_' THEN SUBSTRING(service_catalog_code FROM 4)::UUID END) STORED;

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

-- NOT VALID retains existing orphan rows for reviewed repair; all new/updated
-- references and parent deletes are checked immediately. Malformed SI_ UUIDs
-- fail generated-column evaluation even before FK validation.
-- After the orphan audit is clean, validate both constraints explicitly.
-- ALTER TABLE order_service_dtl VALIDATE CONSTRAINT fk_order_service_dtl_legacy_catalog;
-- ALTER TABLE order_service_dtl VALIDATE CONSTRAINT fk_order_service_dtl_service_item;

COMMIT;

-- Then deploy the updated src/main/resources/function.sql (CREATE OR REPLACE).
-- For a manual database-only rollout, apply database/init-db/02-function.sql.
-- Do not roll back to VARCHAR(20) while any SI_ order lines exist.
