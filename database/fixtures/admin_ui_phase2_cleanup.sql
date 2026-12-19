-- Restore the active-only normalized plate uniqueness after phase2/UAT tests.
-- Apply only to the phase2/UAT database, never to production.

BEGIN;

ALTER TABLE vehicle DROP CONSTRAINT IF EXISTS uq_vehicle_normalized_license_plate;
DROP INDEX IF EXISTS uq_vehicle_normalized_license_plate_active;

DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM vehicle
        WHERE delete_flag = false
          AND normalized_license_plate IS NOT NULL
        GROUP BY normalized_license_plate
        HAVING COUNT(*) > 1
    ) THEN
        RAISE EXCEPTION 'Cannot restore active vehicle plate index while active duplicates exist';
    END IF;
END $$;

CREATE UNIQUE INDEX uq_vehicle_normalized_license_plate_active
    ON vehicle (normalized_license_plate)
    WHERE delete_flag = false AND normalized_license_plate IS NOT NULL;

COMMIT;
