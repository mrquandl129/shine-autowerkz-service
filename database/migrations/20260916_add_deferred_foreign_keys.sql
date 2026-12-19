-- PROPOSAL ONLY: DO NOT APPLY TO PRODUCTION WITHOUT DATA-OWNER REVIEW.
-- Scope: deferred constraints identified during phase-2 audit.
-- This file is intentionally not referenced by Docker init or application startup.
-- No orphan repair policy is assumed here.
-- Order service codes now reference either service_catalog.code or SI_<service_item.id>.
-- First apply 20261009_service_item_order_reporting.sql to install generated
-- legacy_catalog_code/service_item_id columns and native parent FKs atomically.

-- 1. Take a verified backup and record the restore procedure.
-- 2. Run database/audit/foreign-key-orphans.sql against the target database.
-- 3. Resolve every orphan by approved business policy:
--      * repair the parent mapping, or
--      * archive/delete the child only after explicit approval.
-- 4. Re-run the audit and require all three orphan_count values to be zero.
-- 5. Apply the constraints below in a reviewed migration window.

BEGIN;

DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM orders o
        LEFT JOIN customer c ON c.id = o.customer_id
        WHERE o.customer_id IS NOT NULL AND c.id IS NULL
    ) THEN
        RAISE EXCEPTION 'Pre-check failed: orders.customer_id contains orphan rows';
    END IF;

    IF EXISTS (
        SELECT 1
        FROM order_service_dtl osd
        LEFT JOIN service_catalog sc ON sc.code = osd.service_catalog_code AND LEFT(osd.service_catalog_code, 3) <> 'SI_'
        LEFT JOIN service_item si ON osd.service_catalog_code = 'SI_' || si.id::TEXT
        WHERE osd.service_catalog_code IS NOT NULL AND sc.code IS NULL AND si.id IS NULL
    ) THEN
        RAISE EXCEPTION 'Pre-check failed: order_service_dtl service reference has neither a catalog nor service_item parent';
    END IF;

    IF EXISTS (
        SELECT 1
        FROM service_combo_dtl scd
        LEFT JOIN service_catalog sc ON sc.code = scd.service_catalog_code
        WHERE scd.service_catalog_code IS NOT NULL AND sc.code IS NULL
    ) THEN
        RAISE EXCEPTION 'Pre-check failed: service_combo_dtl.service_catalog_code contains orphan rows';
    END IF;
END
$$;

ALTER TABLE orders
    ADD CONSTRAINT fk_orders_customer
    FOREIGN KEY (customer_id) REFERENCES customer (id)
    NOT VALID;

-- Dual parent constraints were added NOT VALID by the compatibility migration.
ALTER TABLE order_service_dtl VALIDATE CONSTRAINT fk_order_service_dtl_legacy_catalog;
ALTER TABLE order_service_dtl VALIDATE CONSTRAINT fk_order_service_dtl_service_item;

ALTER TABLE service_combo_dtl
    ADD CONSTRAINT fk_service_combo_dtl_catalog
    FOREIGN KEY (service_catalog_code) REFERENCES service_catalog (code)
    NOT VALID;

ALTER TABLE orders VALIDATE CONSTRAINT fk_orders_customer;
ALTER TABLE service_combo_dtl VALIDATE CONSTRAINT fk_service_combo_dtl_catalog;

COMMIT;

-- Rollback, only if the migration has been reviewed and applied:
-- ALTER TABLE orders DROP CONSTRAINT IF EXISTS fk_orders_customer;
-- Order-service parent FKs belong to the compatibility migration; preserve them.
-- ALTER TABLE service_combo_dtl DROP CONSTRAINT IF EXISTS fk_service_combo_dtl_catalog;
