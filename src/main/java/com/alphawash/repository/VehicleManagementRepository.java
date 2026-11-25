package com.alphawash.repository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import jakarta.persistence.Tuple;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Repository;

/** Danh sách tất cả xe đã vào xưởng, kèm chủ xe và thống kê lượt ghé (trang Quản lý xe). */
@Repository
public class VehicleManagementRepository {

    /** linked: "linked" = đã có khách, "unlinked" = chưa có khách, khác = tất cả. */
    public record Criteria(String search, String linked, String brandCode) {}

    public record Row(
            UUID id,
            String licensePlate,
            String brandCode,
            String brandName,
            String modelCode,
            String modelName,
            String size,
            String imageUrl,
            String note,
            UUID customerId,
            String customerName,
            String customerPhone,
            String customerZaloName,
            int visitCount,
            BigDecimal totalSpending,
            LocalDateTime firstVisitDate,
            LocalDateTime lastVisitDate,
            int unassignedOrderCount,
            LocalDateTime createdAt) {}

    public record Summary(long total, long linked, long unlinked) {}

    private static final String FROM_JOIN =
            """
            FROM vehicle v
            LEFT JOIN brands b ON b.code = v.brand_code
            LEFT JOIN model m ON m.code = v.model_code
            LEFT JOIN customer c ON c.id = v.customer_id AND c.delete_flag = false
            LEFT JOIN (
                -- mỗi hoá đơn chỉ tính 1 lần cho mỗi xe (1 hoá đơn có thể có nhiều dòng chi tiết)
                SELECT x.vehicle_id,
                       COUNT(*) AS visit_count,
                       COALESCE(SUM(x.total_price), 0) AS total_spending,
                       MIN(x.date) AS first_visit,
                       MAX(x.date) AS last_visit,
                       COUNT(*) FILTER (WHERE x.customer_id IS NULL) AS unassigned_orders
                FROM (
                    SELECT DISTINCT od.vehicle_id, o.id, o.total_price, o.date, o.customer_id
                    FROM order_detail od
                    JOIN orders o ON o.code = od.order_code AND o.delete_flag = false
                    WHERE od.delete_flag = false
                ) x
                GROUP BY x.vehicle_id
            ) st ON st.vehicle_id = v.id
            """;

    @PersistenceContext
    private EntityManager em;

    public long count(Criteria criteria) {
        Map<String, Object> params = new HashMap<>();
        Query query = em.createNativeQuery("SELECT COUNT(*) " + FROM_JOIN + buildWhere(criteria, params, true));
        params.forEach(query::setParameter);
        return ((Number) query.getSingleResult()).longValue();
    }

    /** Đếm theo tab (đã có / chưa có khách), áp dụng ô tìm kiếm nhưng bỏ qua bộ lọc tab. */
    public Summary summary(Criteria criteria) {
        Map<String, Object> params = new HashMap<>();
        String sql = "SELECT COUNT(*), COUNT(*) FILTER (WHERE c.id IS NOT NULL), COUNT(*) FILTER (WHERE c.id IS NULL) "
                + FROM_JOIN
                + buildWhere(criteria, params, false);
        Query query = em.createNativeQuery(sql);
        params.forEach(query::setParameter);
        Object[] r = (Object[]) query.getSingleResult();
        return new Summary(((Number) r[0]).longValue(), ((Number) r[1]).longValue(), ((Number) r[2]).longValue());
    }

    @SuppressWarnings("unchecked")
    public List<Row> search(Criteria criteria, int page, int size) {
        Map<String, Object> params = new HashMap<>();
        String sql =
                """
                SELECT v.id AS id, v.license_plate AS license_plate,
                       v.brand_code AS brand_code, b.brand_name AS brand_name,
                       v.model_code AS model_code, m.model_name AS model_name, m.size AS size,
                       v.image_url AS image_url, v.note AS note,
                       c.id AS customer_id, c.customer_name AS customer_name, c.phone AS customer_phone,
                       c.zalo_name AS customer_zalo_name,
                       COALESCE(st.visit_count, 0) AS visit_count,
                       COALESCE(st.total_spending, 0) AS total_spending,
                       st.first_visit AS first_visit, st.last_visit AS last_visit,
                       COALESCE(st.unassigned_orders, 0) AS unassigned_orders,
                       v.created_at AS created_at
                """
                        + FROM_JOIN
                        + buildWhere(criteria, params, true)
                        + " ORDER BY st.last_visit DESC NULLS LAST, v.created_at DESC NULLS LAST"
                        + " LIMIT :limit OFFSET :offset";
        Query query = em.createNativeQuery(sql, Tuple.class);
        params.forEach(query::setParameter);
        query.setParameter("limit", size);
        query.setParameter("offset", (long) page * size);

        List<Tuple> tuples = query.getResultList();
        return tuples.stream()
                .map(t -> new Row(
                        (UUID) t.get("id"),
                        (String) t.get("license_plate"),
                        (String) t.get("brand_code"),
                        (String) t.get("brand_name"),
                        (String) t.get("model_code"),
                        (String) t.get("model_name"),
                        (String) t.get("size"),
                        (String) t.get("image_url"),
                        (String) t.get("note"),
                        (UUID) t.get("customer_id"),
                        (String) t.get("customer_name"),
                        (String) t.get("customer_phone"),
                        (String) t.get("customer_zalo_name"),
                        toInt(t.get("visit_count")),
                        toBigDecimal(t.get("total_spending")),
                        toLocalDateTime(t.get("first_visit")),
                        toLocalDateTime(t.get("last_visit")),
                        toInt(t.get("unassigned_orders")),
                        toLocalDateTime(t.get("created_at"))))
                .toList();
    }

    private String buildWhere(Criteria c, Map<String, Object> params, boolean applyLinkedFilter) {
        StringBuilder sb = new StringBuilder(" WHERE v.delete_flag = false ");
        if (c.search() != null && !c.search().isBlank()) {
            sb.append(
                    """
                     AND (REPLACE(REPLACE(UPPER(v.license_plate), '-', ''), '.', '') LIKE :plate
                          OR UPPER(v.license_plate) LIKE :plate
                          OR b.brand_name ILIKE :search
                          OR m.model_name ILIKE :search
                          OR c.customer_name ILIKE :search
                          OR c.phone ILIKE :search
                          OR c.zalo_name ILIKE :search)
                    """);
            String term = c.search().trim();
            params.put("search", "%" + term + "%");
            params.put("plate", "%" + term.toUpperCase().replaceAll("[\\s.\\-]", "") + "%");
        }
        if (c.brandCode() != null && !c.brandCode().isBlank()) {
            sb.append(" AND v.brand_code = :brandCode ");
            params.put("brandCode", c.brandCode());
        }
        if (applyLinkedFilter && "linked".equalsIgnoreCase(c.linked())) {
            sb.append(" AND c.id IS NOT NULL ");
        } else if (applyLinkedFilter && "unlinked".equalsIgnoreCase(c.linked())) {
            sb.append(" AND c.id IS NULL ");
        }
        return sb.toString();
    }

    // ── Thống kê hãng / dòng xe vào xưởng nhiều nhất ─────────────────────────────

    /** Một nhóm (hãng hoặc dòng xe) với số lượt vào xưởng và số xe khác nhau. */
    public record VisitGroup(String code, String name, String brandName, String size, long visits, long vehicles) {}

    public record VisitTotals(long visits, long vehicles, long unknownBrandVisits, long unknownModelVisits) {}

    /**
     * Một lượt vào xưởng = một hoá đơn (chưa xoá) có chiếc xe đó. Hoá đơn 2 xe → 2 lượt.
     * from/to dạng yyyy-MM-dd, chuỗi rỗng = không giới hạn.
     */
    private static final String VISITS_CTE =
            """
            WITH visits AS (
                SELECT DISTINCT o.id AS order_id, od.vehicle_id
                FROM order_detail od
                JOIN orders o ON o.code = od.order_code AND o.delete_flag = false
                WHERE od.delete_flag = false AND od.vehicle_id IS NOT NULL
                  AND (CAST(NULLIF(:dateFrom, '') AS date) IS NULL OR CAST(o.date AS date) >= CAST(NULLIF(:dateFrom, '') AS date))
                  AND (CAST(NULLIF(:dateTo, '') AS date) IS NULL OR CAST(o.date AS date) <= CAST(NULLIF(:dateTo, '') AS date))
            )
            """;

    public VisitTotals visitTotals(String dateFrom, String dateTo) {
        Query query = em.createNativeQuery(
                VISITS_CTE
                        + """
                        SELECT COUNT(*), COUNT(DISTINCT x.vehicle_id),
                               COUNT(*) FILTER (WHERE b.code IS NULL),
                               COUNT(*) FILTER (WHERE m.code IS NULL)
                        FROM visits x
                        JOIN vehicle v ON v.id = x.vehicle_id
                        LEFT JOIN brands b ON b.code = v.brand_code
                        LEFT JOIN model m ON m.code = v.model_code
                        """);
        bindDates(query, dateFrom, dateTo);
        Object[] r = (Object[]) query.getSingleResult();
        return new VisitTotals(toLong(r[0]), toLong(r[1]), toLong(r[2]), toLong(r[3]));
    }

    @SuppressWarnings("unchecked")
    public List<VisitGroup> topBrands(String dateFrom, String dateTo, int limit) {
        Query query = em.createNativeQuery(
                VISITS_CTE
                        + """
                        SELECT b.code, b.brand_name, COUNT(*) AS visits, COUNT(DISTINCT x.vehicle_id) AS vehicles
                        FROM visits x
                        JOIN vehicle v ON v.id = x.vehicle_id
                        JOIN brands b ON b.code = v.brand_code
                        GROUP BY b.code, b.brand_name
                        ORDER BY visits DESC, vehicles DESC, b.brand_name
                        LIMIT :limit
                        """);
        bindDates(query, dateFrom, dateTo);
        query.setParameter("limit", limit);
        List<Object[]> rows = query.getResultList();
        return rows.stream()
                .map(r -> new VisitGroup((String) r[0], (String) r[1], (String) r[1], null, toLong(r[2]), toLong(r[3])))
                .toList();
    }

    @SuppressWarnings("unchecked")
    public List<VisitGroup> topModels(String dateFrom, String dateTo, int limit) {
        Query query = em.createNativeQuery(
                VISITS_CTE
                        + """
                        SELECT m.code, m.model_name, b.brand_name, m.size,
                               COUNT(*) AS visits, COUNT(DISTINCT x.vehicle_id) AS vehicles
                        FROM visits x
                        JOIN vehicle v ON v.id = x.vehicle_id
                        JOIN model m ON m.code = v.model_code
                        LEFT JOIN brands b ON b.code = v.brand_code
                        GROUP BY m.code, m.model_name, b.brand_name, m.size
                        ORDER BY visits DESC, vehicles DESC, m.model_name
                        LIMIT :limit
                        """);
        bindDates(query, dateFrom, dateTo);
        query.setParameter("limit", limit);
        List<Object[]> rows = query.getResultList();
        return rows.stream()
                .map(r -> new VisitGroup(
                        (String) r[0], (String) r[1], (String) r[2], (String) r[3], toLong(r[4]), toLong(r[5])))
                .toList();
    }

    private static void bindDates(Query query, String dateFrom, String dateTo) {
        query.setParameter("dateFrom", dateFrom == null ? "" : dateFrom.trim());
        query.setParameter("dateTo", dateTo == null ? "" : dateTo.trim());
    }

    private static long toLong(Object val) {
        return val instanceof Number n ? n.longValue() : 0L;
    }

    /** Gán khách cho các hoá đơn cũ của xe chưa có khách (hoá đơn "Khách lẻ"). */
    public int assignOrdersWithoutCustomer(UUID vehicleId, UUID customerId) {
        return em.createNativeQuery(
                        """
                        UPDATE orders o SET customer_id = :customerId, updated_at = now()
                        WHERE o.customer_id IS NULL AND o.delete_flag = false
                          AND EXISTS (SELECT 1 FROM order_detail od
                                      WHERE od.order_code = o.code AND od.vehicle_id = :vehicleId
                                        AND od.delete_flag = false)
                        """)
                .setParameter("customerId", customerId)
                .setParameter("vehicleId", vehicleId)
                .executeUpdate();
    }

    private static int toInt(Object val) {
        return val instanceof Number n ? n.intValue() : 0;
    }

    private static BigDecimal toBigDecimal(Object val) {
        if (val == null) return BigDecimal.ZERO;
        if (val instanceof BigDecimal bd) return bd;
        if (val instanceof Number n) return BigDecimal.valueOf(n.doubleValue());
        return new BigDecimal(val.toString());
    }

    private static LocalDateTime toLocalDateTime(Object val) {
        if (val instanceof LocalDateTime ldt) return ldt;
        if (val instanceof java.sql.Timestamp ts) return ts.toLocalDateTime();
        return null;
    }
}
