package com.alphawash.repository;

import com.alphawash.dto.FavoriteServiceRevenueDto;
import com.alphawash.dto.RevenueDto;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Tuple;
import java.math.BigDecimal;
import java.sql.Date;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Repository;

@Repository
@SuppressWarnings("unchecked")
public class RevenueRepository {
    @PersistenceContext
    private EntityManager em;

    public List<RevenueDto> getRevenue(LocalDate startDate, LocalDate endDate, String orderStatus) {
        List<Tuple> tuples = em.createNativeQuery(
                        "SELECT * FROM get_daily_revenue_by_service_type_full_range(:p_start_date, :p_end_date, :p_order_status)",
                        Tuple.class)
                .setParameter("p_start_date", startDate)
                .setParameter("p_end_date", endDate)
                .setParameter("p_order_status", orderStatus)
                .getResultList();
        return tuples.stream()
                .map(t -> new RevenueDto(
                        toLocalDate(t.get("order_date")),
                        text(t.get("service_type_code")),
                        text(t.get("service_name")),
                        text(t.get("service_type_name")),
                        toBigDecimal(t.get("net_revenue")),
                        toBigDecimal(t.get("gross_revenue"))))
                .toList();
    }

    public List<FavoriteServiceRevenueDto> getFavoriteServiceRevenue(LocalDate startDate, LocalDate endDate) {
        List<Tuple> tuples = em.createNativeQuery(
                        "SELECT * FROM get_favorite_service(:p_start_date, :p_end_date)", Tuple.class)
                .setParameter("p_start_date", startDate)
                .setParameter("p_end_date", endDate)
                .getResultList();
        return tuples.stream()
                .map(t -> new FavoriteServiceRevenueDto(
                        text(t.get("service_code")),
                        text(t.get("service_name")),
                        toLong(t.get("usage_count")),
                        toBigDecimal(t.get("total_revenue"))))
                .toList();
    }

    private static LocalDate toLocalDate(Object value) {
        if (value instanceof LocalDate localDate) return localDate;
        if (value instanceof Date date) return date.toLocalDate();
        return value == null ? null : LocalDate.parse(value.toString());
    }

    private static BigDecimal toBigDecimal(Object value) {
        if (value == null) return BigDecimal.ZERO;
        if (value instanceof BigDecimal decimal) return decimal;
        return new BigDecimal(value.toString());
    }

    private static long toLong(Object value) {
        if (value == null) return 0L;
        if (value instanceof Number number) return number.longValue();
        return Long.parseLong(value.toString());
    }

    private static String text(Object value) {
        return value == null ? null : value.toString();
    }
}
