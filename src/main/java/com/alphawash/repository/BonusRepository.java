package com.alphawash.repository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Tuple;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Repository;

@Repository
public class BonusRepository {

    @PersistenceContext
    private EntityManager em;

    /**
     * Các xe (order_detail) có tổng tiền dịch vụ từ minServiceTotal trong khoảng ngày (tính cả hai đầu). Kèm tạm tính
     * (dịch vụ + sản phẩm) của xe và của cả hoá đơn để phân bổ tổng tiền hoá đơn cho từng xe.
     */
    @SuppressWarnings("unchecked")
    public List<Tuple> findLargeServiceCars(LocalDate from, LocalDate to, BigDecimal minServiceTotal) {
        String sql =
                """
            WITH cars AS (
                SELECT od.code AS car_code, od.order_code, od.vehicle_id, od.employee_id
                FROM orders o
                JOIN order_detail od ON od.order_code = o.code AND COALESCE(od.delete_flag, false) = false
                WHERE o.delete_flag = false AND o.date >= :p_from AND o.date < :p_to_exclusive
            ),
            service_lines AS (
                SELECT c.car_code, osd.code AS line_code,
                       COALESCE(si.name, s.service_name, osd.service_catalog_code) AS service_name,
                       CASE WHEN si.id IS NOT NULL OR osd.adjusted_price_flag = true
                            THEN COALESCE(osd.adjusted_price, 0)
                            ELSE COALESCE(sc.price, 0) END * GREATEST(COALESCE(osd.quantity, 1), 1) AS amount
                FROM cars c
                JOIN order_service_dtl osd ON osd.order_detail_code = c.car_code
                     AND COALESCE(osd.delete_flag, false) = false
                LEFT JOIN service_item si ON osd.service_catalog_code = 'SI_' || CAST(si.id AS text)
                LEFT JOIN service_catalog sc ON sc.code = osd.service_catalog_code
                LEFT JOIN service s ON s.code = sc.service_code
            ),
            service_totals AS (
                SELECT car_code, SUM(amount) AS total,
                       STRING_AGG(service_name, ' + ' ORDER BY amount DESC, line_code) AS service_names
                FROM service_lines GROUP BY car_code
            ),
            product_totals AS (
                SELECT c.car_code,
                       SUM(CASE WHEN opd.adjusted_price_flag = true THEN COALESCE(opd.adjusted_price, 0)
                                ELSE COALESCE(opd.unit_price, 0) END * GREATEST(COALESCE(opd.quantity, 1), 1)
                           - COALESCE(opd.discount, 0)) AS total
                FROM cars c
                JOIN order_product_dtl opd ON opd.order_detail_code = c.car_code
                     AND COALESCE(opd.delete_flag, false) = false
                GROUP BY c.car_code
            ),
            car_totals AS (
                SELECT c.*, COALESCE(st.total, 0) AS service_total, st.service_names,
                       COALESCE(st.total, 0) + COALESCE(pt.total, 0) AS car_subtotal,
                       SUM(COALESCE(st.total, 0) + COALESCE(pt.total, 0)) OVER (PARTITION BY c.order_code)
                           AS order_subtotal
                FROM cars c
                LEFT JOIN service_totals st ON st.car_code = c.car_code
                LEFT JOIN product_totals pt ON pt.car_code = c.car_code
            )
            SELECT t.car_code, CAST(o.id AS text) AS order_id, o.code AS order_code,
                   CAST(CAST(o.date AS date) AS text) AS order_date, o.payment_status,
                   cu.customer_name, v.license_plate,
                   NULLIF(TRIM(CONCAT_WS(' ', b.brand_name, m.model_name)), '') AS vehicle_name,
                   t.service_names, t.employee_id, t.car_subtotal, t.order_subtotal,
                   COALESCE(o.total_price, t.order_subtotal) AS order_total
            FROM car_totals t
            JOIN orders o ON o.code = t.order_code
            LEFT JOIN customer cu ON cu.id = o.customer_id
            LEFT JOIN vehicle v ON v.id = t.vehicle_id
            LEFT JOIN model m ON m.code = v.model_code
            LEFT JOIN brands b ON b.code = v.brand_code
            WHERE t.service_total > 0 AND t.service_total >= :p_min_total
            ORDER BY o.date, o.code, t.car_code
            """;
        return em.createNativeQuery(sql, Tuple.class)
                .setParameter("p_from", from.atStartOfDay())
                .setParameter("p_to_exclusive", to.plusDays(1).atStartOfDay())
                .setParameter("p_min_total", minServiceTotal)
                .getResultList();
    }
}
