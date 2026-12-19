package com.alphawash.repository;

import com.alphawash.entity.Order;
import com.alphawash.entity.Vehicle;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderRepository extends JpaRepository<Order, UUID> {

    Page<Order> findByCustomer_IdAndDeleteFlagFalseOrderByDateDesc(UUID customerId, Pageable pageable);

    /**
     * Migrate tất cả orders gắn với duplicate vehicle (qua order_detail) sang primary customer.
     * Dùng native SQL để tránh entity-state issues (detached entities) và xử lý đúng cả
     * orders có customer_id = NULL.
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(
            value = "UPDATE orders SET customer_id = :primaryCustomerId "
                    + "WHERE code IN ("
                    + "  SELECT order_code FROM order_detail "
                    + "  WHERE vehicle_id = :duplicateVehicleId AND delete_flag = false"
                    + ") AND delete_flag = false",
            nativeQuery = true)
    int reassignCustomerByVehicle(
            @Param("duplicateVehicleId") UUID duplicateVehicleId, @Param("primaryCustomerId") UUID primaryCustomerId);

    @Query(value = "SELECT * FROM get_vehicle_by_order_id(:p_order_id)", nativeQuery = true)
    Optional<Vehicle> findVehicleByOrderId(@Param("p_order_id") UUID orderId);

    Optional<Order> findByIdAndDeleteFlagFalse(UUID id);

    @Query(
            value = "SELECT \n"
                    + "    o.id AS order_id,                         \n"
                    + "    o.code AS order_code,                     \n"
                    + "    o.date,                                   \n"
                    + "    o.checkin_time,                           \n"
                    + "    o.checkout_time,                          \n"
                    + "    o.payment_status,                         \n"
                    + "    o.payment_type,                           \n"
                    + "    o.tip,                                    \n"
                    + "    o.vat,                                    \n"
                    + "    o.discount,                               \n"
                    + "    o.total_price,                            \n"
                    + "    o.note AS order_note,                     \n"
                    + "    o.delete_flag,                            \n"
                    + "\n"
                    + "    c.id AS customer_id,                      \n"
                    + "    c.customer_name,                          \n"
                    + "    c.phone,                                  \n"
                    + "\n"
                    + "    od.code AS order_detail_code,             \n"
                    + "    od.status,                                \n"
                    + "    od.note AS order_detail_note,             \n"
                    + "    od.employee_id,                           \n"
                    + "\n"
                    + "    v.id AS vehicle_id,                       \n"
                    + "    v.license_plate,                          \n"
                    + "    v.image_url,                              \n"
                    + "\n"
                    + "    b.id AS brand_id,                         \n"
                    + "    b.brand_name,                             \n"
                    + "    b.code AS brand_code,                     \n"
                    + "\n"
                    + "    m.id AS model_id,                         \n"
                    + "    m.model_name,                             \n"
                    + "    m.code AS model_code,                     \n"
                    + "    m.size,                                   \n"
                    + "\n"
                    + "    s.id AS service_id,                       \n"
                    + "    s.code AS service_code,                   \n"
                    + "    s.service_name,                           \n"
                    + "    s.service_type_code,                      \n"
                    + "\n"
                    + "    osd.adjusted_price,                       \n"
                    + "    osd.adjusted_price_flag,                  \n"
                    + "    osd.adjusted_price_reason,                \n"
                    + "    osd.quantity,                              \n"
                    + "\n"
                    + "    sc.id AS service_catalog_id,              \n"
                    + "    sc.code AS service_catalog_code,          \n"
                    + "    sc.price,                                 \n"
                    + "    sc.size AS service_catalog_size,          \n"
                    + "    osd.service_catalog_code AS osd_catalog_code \n"
                    + "\n"
                    + "FROM orders o\n"
                    + "LEFT JOIN customer c ON c.id = o.customer_id\n"
                    + "JOIN order_detail od ON od.order_code = o.code\n"
                    + "JOIN vehicle v ON v.id = od.vehicle_id\n"
                    + "JOIN brands b ON b.code = v.brand_code\n"
                    + "JOIN model m ON m.code = v.model_code\n"
                    + "LEFT JOIN order_service_dtl osd ON osd.order_detail_code = od.code AND osd.delete_flag = false\n"
                    + "LEFT JOIN service_catalog sc ON sc.code = osd.service_catalog_code AND sc.delete_flag = false\n"
                    + "LEFT JOIN service s ON s.code = sc.service_code AND s.delete_flag = false\n"
                    + "\n"
                    + "WHERE o.delete_flag = false AND od.delete_flag = false\n"
                    + "ORDER BY o.created_at DESC;",
            nativeQuery = true)
    List<Object[]> getAllOrderRaw();

    @Query(
            value = "SELECT \n"
                    + "    o.id AS order_id,\n"
                    + "    o.code AS order_code,\n"
                    + "    o.date,\n"
                    + "    o.checkin_time,\n"
                    + "    o.checkout_time,\n"
                    + "    o.payment_status,\n"
                    + "    o.payment_type,\n"
                    + "    o.tip,\n"
                    + "    o.vat,\n"
                    + "    o.discount,\n"
                    + "    o.total_price,\n"
                    + "    o.note AS order_note,\n"
                    + "    o.delete_flag,\n"
                    + "\n"
                    + "    c.id AS customer_id,\n"
                    + "    c.customer_name,\n"
                    + "    c.phone,\n"
                    + "\n"
                    + "    od.code AS order_detail_code,\n"
                    + "    od.status,\n"
                    + "    od.note AS order_detail_note,\n"
                    + "    od.employee_id,\n"
                    + "\n"
                    + "    v.id AS vehicle_id,\n"
                    + "    v.license_plate,\n"
                    + "    v.image_url,\n"
                    + "\n"
                    + "    b.id AS brand_id,\n"
                    + "    b.brand_name,\n"
                    + "    b.code AS brand_code,\n"
                    + "\n"
                    + "    m.id AS model_id,\n"
                    + "    m.model_name,\n"
                    + "    m.code AS model_code,\n"
                    + "    m.size,\n"
                    + "\n"
                    + "    s.id AS service_id,\n"
                    + "    s.code AS service_code,\n"
                    + "    s.service_name,\n"
                    + "    s.service_type_code,\n"
                    + "\n"
                    + "    osd.adjusted_price,\n"
                    + "    osd.adjusted_price_flag,\n"
                    + "    osd.adjusted_price_reason,\n"
                    + "    osd.quantity,\n"
                    + "\n"
                    + "    sc.id AS service_catalog_id,\n"
                    + "    sc.code AS service_catalog_code,\n"
                    + "    sc.price,\n"
                    + "    sc.size AS service_catalog_size,\n"
                    + "    osd.service_catalog_code AS osd_catalog_code\n"
                    + "\n"
                    + "FROM orders o\n"
                    + "LEFT JOIN customer c ON c.id = o.customer_id\n"
                    + "JOIN order_detail od ON od.order_code = o.code\n"
                    + "JOIN vehicle v ON v.id = od.vehicle_id\n"
                    + "JOIN brands b ON b.code = v.brand_code\n"
                    + "JOIN model m ON m.code = v.model_code\n"
                    + "LEFT JOIN order_service_dtl osd ON osd.order_detail_code = od.code AND osd.delete_flag = false\n"
                    + "LEFT JOIN service_catalog sc ON sc.code = osd.service_catalog_code AND sc.delete_flag = false\n"
                    + "LEFT JOIN service s ON s.code = sc.service_code AND s.delete_flag = false\n"
                    + "\n"
                    + "WHERE o.code = :code AND o.delete_flag = false AND od.delete_flag = false\n"
                    + "ORDER BY o.created_at DESC;",
            nativeQuery = true)
    List<Object[]> findFullByCode(@Param("code") String code);

    @Query(
            value = "SELECT \n"
                    + "    o.id AS order_id,\n"
                    + "    o.code AS order_code,\n"
                    + "    o.date,\n"
                    + "    o.checkin_time,\n"
                    + "    o.checkout_time,\n"
                    + "    o.payment_status,\n"
                    + "    o.payment_type,\n"
                    + "    o.tip,\n"
                    + "    o.vat,\n"
                    + "    o.discount,\n"
                    + "    o.total_price,\n"
                    + "    o.note AS order_note,\n"
                    + "    o.delete_flag,\n"
                    + "\n"
                    + "    c.id AS customer_id,\n"
                    + "    c.customer_name,\n"
                    + "    c.phone,\n"
                    + "\n"
                    + "    od.code AS order_detail_code,\n"
                    + "    od.status,\n"
                    + "    od.note AS order_detail_note,\n"
                    + "    od.employee_id,\n"
                    + "\n"
                    + "    v.id AS vehicle_id,\n"
                    + "    v.license_plate,\n"
                    + "    v.image_url,\n"
                    + "\n"
                    + "    b.id AS brand_id,\n"
                    + "    b.brand_name,\n"
                    + "    b.code AS brand_code,\n"
                    + "\n"
                    + "    m.id AS model_id,\n"
                    + "    m.model_name,\n"
                    + "    m.code AS model_code,\n"
                    + "    m.size,\n"
                    + "\n"
                    + "    s.id AS service_id,\n"
                    + "    s.code AS service_code,\n"
                    + "    s.service_name,\n"
                    + "    s.service_type_code,\n"
                    + "\n"
                    + "    osd.adjusted_price,\n"
                    + "    osd.adjusted_price_flag,\n"
                    + "    osd.adjusted_price_reason,\n"
                    + "    osd.quantity,\n"
                    + "\n"
                    + "    sc.id AS service_catalog_id,\n"
                    + "    sc.code AS service_catalog_code,\n"
                    + "    sc.price,\n"
                    + "    sc.size AS service_catalog_size,\n"
                    + "    osd.service_catalog_code AS osd_catalog_code\n"
                    + "\n"
                    + "FROM orders o\n"
                    + "LEFT JOIN customer c ON c.id = o.customer_id\n"
                    + "JOIN order_detail od ON od.order_code = o.code\n"
                    + "JOIN vehicle v ON v.id = od.vehicle_id\n"
                    + "JOIN brands b ON b.code = v.brand_code\n"
                    + "JOIN model m ON m.code = v.model_code\n"
                    + "LEFT JOIN order_service_dtl osd ON osd.order_detail_code = od.code AND osd.delete_flag = false\n"
                    + "LEFT JOIN service_catalog sc ON sc.code = osd.service_catalog_code AND sc.delete_flag = false\n"
                    + "LEFT JOIN service s ON s.code = sc.service_code AND s.delete_flag = false\n"
                    + "\n"
                    + "WHERE o.id = :id AND o.delete_flag = false AND od.delete_flag = false\n"
                    + "ORDER BY o.created_at DESC;",
            nativeQuery = true)
    List<Object[]> findFullById(@Param("id") UUID id);

    List<Order> findByIdIn(List<UUID> ids);

    @Query(
            value = "SELECT COUNT(*) FROM orders WHERE DATE(created_at) = :date AND delete_flag = false",
            nativeQuery = true)
    long countByDate(@Param("date") LocalDate date);

    // Reserve codes atomically, including cancelled orders and imported rows whose
    // created_at differs from their code date. The namespace fits daily_sequence VARCHAR(10).
    @Query(value = """
            WITH allocated AS (
                INSERT INTO daily_sequence(date_code, current_number)
                SELECT :dayKey, COALESCE(MAX(SPLIT_PART(code, '-', 2)::INTEGER), 0) + 1
                FROM orders WHERE code ~ ('^' || :dayKey || '-[0-9]+$')
                ON CONFLICT (date_code) DO UPDATE
                    SET current_number = GREATEST(daily_sequence.current_number + 1, EXCLUDED.current_number)
                RETURNING current_number
            )
            SELECT current_number FROM allocated
            """, nativeQuery = true)
    long allocateNextOrderNumber(@Param("dayKey") String dayKey);

    // Shared WHERE clause for the order list: soft-delete, optional date range and
    // optional search (:search is a lowercased "%term%" pattern or empty string).
    String ORDER_LIST_FILTER = """
            o2.delete_flag = false
              AND (CAST(NULLIF(:dateFrom, '') AS date) IS NULL OR CAST(o2.date AS date) >= CAST(NULLIF(:dateFrom, '') AS date))
              AND (CAST(NULLIF(:dateTo, '') AS date) IS NULL OR CAST(o2.date AS date) <= CAST(NULLIF(:dateTo, '') AS date))
              AND (:search = ''
                   OR LOWER(COALESCE(c2.customer_name, '')) LIKE :search
                   OR EXISTS (
                       SELECT 1 FROM order_detail od2
                       JOIN vehicle v2 ON v2.id = od2.vehicle_id
                       LEFT JOIN brands b2 ON b2.code = v2.brand_code
                       LEFT JOIN model m2 ON m2.code = v2.model_code
                       LEFT JOIN order_service_dtl osd2 ON osd2.order_detail_code = od2.code AND osd2.delete_flag = false
                       LEFT JOIN service_catalog sc2 ON sc2.code = osd2.service_catalog_code
                       LEFT JOIN service s2 ON s2.code = sc2.service_code
                       LEFT JOIN service_item si2 ON osd2.service_catalog_code = 'SI_' || CAST(si2.id AS text)
                       WHERE od2.order_code = o2.code AND od2.delete_flag = false
                         AND (LOWER(COALESCE(v2.license_plate, '')) LIKE :search
                              OR LOWER(COALESCE(b2.brand_name, '')) LIKE :search
                              OR LOWER(COALESCE(m2.model_name, '')) LIKE :search
                              OR LOWER(COALESCE(s2.service_name, '')) LIKE :search
                              OR LOWER(COALESCE(si2.name, '')) LIKE :search)))
            """;

    // :sort = 'payment' (done-but-unpaid first, then unpaid), 'time' (check-in desc), else newest first.
    String ORDER_LIST_SORT = """
            CASE WHEN :sort = 'payment' THEN
                CASE WHEN o2.payment_status IN ('PENDING', 'PROCESSING', 'UNPAID')
                      AND EXISTS (SELECT 1 FROM order_detail od3
                                  WHERE od3.order_code = o2.code AND od3.delete_flag = false AND od3.status = 'DONE')
                     THEN 0
                     WHEN o2.payment_status IN ('PENDING', 'PROCESSING', 'UNPAID') THEN 1
                     ELSE 2 END
            ELSE 0 END,
            CASE WHEN :sort IN ('payment', 'time')
                 THEN CAST(o2.date AS date) + COALESCE(o2.checkin_time, TIME '00:00') END DESC NULLS LAST,
            o2.created_at DESC
            """;

    @Query(
            value = "SELECT COUNT(*) FROM orders o2 LEFT JOIN customer c2 ON c2.id = o2.customer_id WHERE "
                    + ORDER_LIST_FILTER,
            nativeQuery = true)
    long countOrdersForPaging(
            @Param("search") String search, @Param("dateFrom") String dateFrom, @Param("dateTo") String dateTo);

    @Query(
            value = "SELECT \n"
                    + "    o.id AS order_id,                         \n"
                    + "    o.code AS order_code,                     \n"
                    + "    o.date,                                   \n"
                    + "    o.checkin_time,                           \n"
                    + "    o.checkout_time,                          \n"
                    + "    o.payment_status,                         \n"
                    + "    o.payment_type,                           \n"
                    + "    o.tip,                                    \n"
                    + "    o.vat,                                    \n"
                    + "    o.discount,                               \n"
                    + "    o.total_price,                            \n"
                    + "    o.note AS order_note,                     \n"
                    + "    o.delete_flag,                            \n"
                    + "\n"
                    + "    c.id AS customer_id,                      \n"
                    + "    c.customer_name,                          \n"
                    + "    c.phone,                                  \n"
                    + "\n"
                    + "    od.code AS order_detail_code,             \n"
                    + "    od.status,                                \n"
                    + "    od.note AS order_detail_note,             \n"
                    + "    od.employee_id,                           \n"
                    + "\n"
                    + "    v.id AS vehicle_id,                       \n"
                    + "    v.license_plate,                          \n"
                    + "    v.image_url,                              \n"
                    + "\n"
                    + "    b.id AS brand_id,                         \n"
                    + "    b.brand_name,                             \n"
                    + "    b.code AS brand_code,                     \n"
                    + "\n"
                    + "    m.id AS model_id,                         \n"
                    + "    m.model_name,                             \n"
                    + "    m.code AS model_code,                     \n"
                    + "    m.size,                                   \n"
                    + "\n"
                    + "    s.id AS service_id,                       \n"
                    + "    s.code AS service_code,                   \n"
                    + "    s.service_name,                           \n"
                    + "    s.service_type_code,                      \n"
                    + "\n"
                    + "    osd.adjusted_price,                       \n"
                    + "    osd.adjusted_price_flag,                  \n"
                    + "    osd.adjusted_price_reason,                \n"
                    + "    osd.quantity,                              \n"
                    + "\n"
                    + "    sc.id AS service_catalog_id,              \n"
                    + "    sc.code AS service_catalog_code,          \n"
                    + "    sc.price,                                 \n"
                    + "    sc.size AS service_catalog_size,          \n"
                    + "    osd.service_catalog_code AS osd_catalog_code \n"
                    + "\n"
                    + "FROM orders o\n"
                    + "LEFT JOIN customer c ON c.id = o.customer_id\n"
                    + "JOIN order_detail od ON od.order_code = o.code\n"
                    + "JOIN vehicle v ON v.id = od.vehicle_id\n"
                    + "JOIN brands b ON b.code = v.brand_code\n"
                    + "JOIN model m ON m.code = v.model_code\n"
                    + "LEFT JOIN order_service_dtl osd ON osd.order_detail_code = od.code AND osd.delete_flag = false\n"
                    + "LEFT JOIN service_catalog sc ON sc.code = osd.service_catalog_code AND sc.delete_flag = false\n"
                    + "LEFT JOIN service s ON s.code = sc.service_code AND s.delete_flag = false\n"
                    + "\n"
                    + "JOIN (\n"
                    + "    SELECT o2.code, ROW_NUMBER() OVER (ORDER BY " + ORDER_LIST_SORT + ") AS rn\n"
                    + "    FROM orders o2 LEFT JOIN customer c2 ON c2.id = o2.customer_id\n"
                    + "    WHERE " + ORDER_LIST_FILTER + "\n"
                    + "    ORDER BY rn LIMIT :limit OFFSET :offset\n"
                    + ") paged ON paged.code = o.code\n"
                    + "WHERE o.delete_flag = false AND od.delete_flag = false\n"
                    + "ORDER BY paged.rn",
            nativeQuery = true)
    List<Object[]> getAllOrderRawPaged(
            @Param("limit") int limit,
            @Param("offset") int offset,
            @Param("search") String search,
            @Param("dateFrom") String dateFrom,
            @Param("dateTo") String dateTo,
            @Param("sort") String sort);
}
