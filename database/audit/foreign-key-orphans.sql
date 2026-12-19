-- READ-ONLY audit for deferred foreign keys and polymorphic order service references.
-- This file must not change application data.
BEGIN TRANSACTION READ ONLY;

WITH orphan_counts AS (
    SELECT
        'orders.customer_id -> customer.id' AS relationship,
        COUNT(*) FILTER (WHERE o.customer_id IS NOT NULL AND c.id IS NULL) AS orphan_count
    FROM orders o
    LEFT JOIN customer c ON c.id = o.customer_id

    UNION ALL

    SELECT
        'order_service_dtl.service_catalog_code -> service_catalog.code OR SI_<service_item.id>',
        COUNT(*) FILTER (WHERE osd.service_catalog_code IS NOT NULL AND sc.code IS NULL AND si.id IS NULL)
    FROM order_service_dtl osd
    LEFT JOIN service_catalog sc ON sc.code = osd.service_catalog_code AND LEFT(osd.service_catalog_code, 3) <> 'SI_'
    LEFT JOIN service_item si ON osd.service_catalog_code = 'SI_' || si.id::TEXT

    UNION ALL

    SELECT
        'service_combo_dtl.service_catalog_code -> service_catalog.code',
        COUNT(*) FILTER (WHERE scd.service_catalog_code IS NOT NULL AND sc.code IS NULL)
    FROM service_combo_dtl scd
    LEFT JOIN service_catalog sc ON sc.code = scd.service_catalog_code
)
SELECT relationship, orphan_count
FROM orphan_counts
ORDER BY relationship;

-- Small samples for remediation planning; still read-only.
SELECT 'orders.customer_id -> customer.id' AS relationship,
       o.id::TEXT AS child_key,
       o.customer_id::TEXT AS missing_parent_key
FROM orders o
LEFT JOIN customer c ON c.id = o.customer_id
WHERE o.customer_id IS NOT NULL
  AND c.id IS NULL
LIMIT 20;

SELECT 'order_service_dtl.service_catalog_code -> service_catalog.code OR SI_<service_item.id>' AS relationship,
       osd.code AS child_key,
       osd.service_catalog_code AS missing_parent_key
FROM order_service_dtl osd
LEFT JOIN service_catalog sc ON sc.code = osd.service_catalog_code AND LEFT(osd.service_catalog_code, 3) <> 'SI_'
LEFT JOIN service_item si ON osd.service_catalog_code = 'SI_' || si.id::TEXT
WHERE osd.service_catalog_code IS NOT NULL
  AND sc.code IS NULL
  AND si.id IS NULL
LIMIT 20;

SELECT 'service_combo_dtl.service_catalog_code -> service_catalog.code' AS relationship,
       scd.code AS child_key,
       scd.service_catalog_code AS missing_parent_key
FROM service_combo_dtl scd
LEFT JOIN service_catalog sc ON sc.code = scd.service_catalog_code
WHERE scd.service_catalog_code IS NOT NULL
  AND sc.code IS NULL
LIMIT 20;

ROLLBACK;
