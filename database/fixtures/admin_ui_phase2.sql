-- Deterministic, isolated data for the Phase 2 admin UI automation.
-- Apply this file only to the phase2/UAT database, never to production.

BEGIN;

-- Reset only the IDs/codes owned by this fixture so the suite is repeatable.
-- The production-safe normalization migration normally adds this active-only index
-- only when no duplicate groups exist. The phase2 database already had the
-- legacy constraint/index from an earlier clean seed, so remove it temporarily to create
-- the legacy duplicate formatting that the merge UI is designed to handle.
ALTER TABLE vehicle DROP CONSTRAINT IF EXISTS uq_vehicle_normalized_license_plate;
DROP INDEX IF EXISTS uq_vehicle_normalized_license_plate_active;
DELETE FROM merge_vehicle_log
WHERE primary_vehicle_id IN (
    '00000000-0000-0000-0000-000000000301',
    '00000000-0000-0000-0000-000000000302'
);
DELETE FROM order_detail WHERE code = 'UAT_AUTO_DTL';
DELETE FROM orders WHERE code = 'UAT_AUTO_001';
DELETE FROM vehicle WHERE id IN (
    '00000000-0000-0000-0000-000000000301',
    '00000000-0000-0000-0000-000000000302',
    '00000000-0000-0000-0000-000000000303'
);
DELETE FROM customer WHERE id IN (
    '00000000-0000-0000-0000-000000000201',
    '00000000-0000-0000-0000-000000000202',
    '00000000-0000-0000-0000-000000000203'
);
DELETE FROM employee WHERE phone = '0987654321';
DELETE FROM product WHERE code = 'UATIMP001';
DELETE FROM product_category WHERE code = 'UAT_CAT_PHASE2';
DELETE FROM supplier WHERE code = 'UAT_SUP_PHASE2';

INSERT INTO customer (id, customer_name, phone, note, delete_flag, created_by, exclusive_key)
VALUES
    ('00000000-0000-0000-0000-000000000201', 'UAT Merge Primary', '0987654201', 'Phase2 duplicate merge fixture', false, 'admin', 0),
    ('00000000-0000-0000-0000-000000000202', 'UAT Merge Duplicate', '0987654202', 'Phase2 duplicate merge fixture', false, 'admin', 0),
    ('00000000-0000-0000-0000-000000000203', 'UAT AutoLink Customer', '0987654203', 'Phase2 auto-link fixture', false, 'admin', 0);

-- Different raw plate formatting intentionally normalizes to the same plate.
INSERT INTO vehicle (id, license_plate, normalized_license_plate, customer_id, brand_code, model_code,
                     note, delete_flag, created_by, exclusive_key)
VALUES
    ('00000000-0000-0000-0000-000000000301', '51A-1234', '51A1234', '00000000-0000-0000-0000-000000000201', 'B0001', 'M0001', 'Phase2 duplicate primary', false, 'admin', 0),
    ('00000000-0000-0000-0000-000000000302', '51A 1234', '51A1234', '00000000-0000-0000-0000-000000000202', 'B0001', 'M0001', 'Phase2 duplicate secondary', false, 'admin', 0),
    ('00000000-0000-0000-0000-000000000303', '51B-5678', '51B5678', NULL, 'B0001', 'M0001', 'Phase2 auto-link unowned vehicle', false, 'admin', 0);

-- One unowned vehicle with exactly one historical customer makes it a safe
-- auto-link candidate; the order detail is enough for the auto-link query.
INSERT INTO orders (id, code, customer_id, date, payment_status, total_price, delete_flag, created_by, exclusive_key)
VALUES ('00000000-0000-0000-0000-000000000401', 'UAT_AUTO_001', '00000000-0000-0000-0000-000000000203', CURRENT_TIMESTAMP, 'PAID', 100000, false, 'admin', 0);

INSERT INTO order_detail (id, code, order_code, status, vehicle_id, delete_flag, created_by, exclusive_key)
VALUES ('00000000-0000-0000-0000-000000000402', 'UAT_AUTO_DTL', 'UAT_AUTO_001', 'DONE', '00000000-0000-0000-0000-000000000303', false, 'admin', 0);

INSERT INTO employee (name, phone, identity_number, work_status, delete_flag, created_by, exclusive_key)
VALUES ('UAT Fixture Employee', '0987654321', '987654321012', 'Working', false, 'admin', 0);

INSERT INTO product_category (code, category_name, color, display_order, is_active, delete_flag, created_by, exclusive_key)
VALUES ('UAT_CAT_PHASE2', 'UAT Import Category', '#2563eb', 999, true, false, 'admin', 0);

INSERT INTO supplier (code, supplier_name, phone, email, is_active, delete_flag, created_by, exclusive_key)
VALUES ('UAT_SUP_PHASE2', 'UAT Import Supplier', '0987654301', 'uat-supplier@example.com', true, false, 'admin', 0);

COMMIT;
