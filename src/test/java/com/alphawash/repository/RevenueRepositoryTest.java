package com.alphawash.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import jakarta.persistence.Tuple;
import java.math.BigInteger;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RevenueRepositoryTest {

    @Mock
    EntityManager entityManager;

    @Mock
    Query query;

    @Mock
    Tuple tuple;

    @InjectMocks
    RevenueRepository repository;

    @Test
    void mapsServiceItemCodeAndBigIntUsageCountWithoutAssumingJdbcLongImplementation() {
        when(entityManager.createNativeQuery(anyString(), eq(Tuple.class))).thenReturn(query);
        when(query.setParameter(anyString(), any())).thenReturn(query);
        when(query.getResultList()).thenReturn(List.of(tuple));
        String serviceItemCode = "SI_00000000-0000-0000-0000-000000000001";
        when(tuple.get("service_code")).thenReturn(serviceItemCode);
        when(tuple.get("service_name")).thenReturn("Wash");
        when(tuple.get("usage_count")).thenReturn(BigInteger.valueOf(12));
        when(tuple.get("total_revenue")).thenReturn("150000.00");

        var result = repository.getFavoriteServiceRevenue(LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 16));

        assertEquals(12L, result.get(0).getUsageCount());
        assertEquals(serviceItemCode, result.get(0).getServiceCode());
        assertEquals("150000.00", result.get(0).getTotalRevenue().toPlainString());
    }

    @Test
    void preservesDynamicCategoryInReports() {
        when(entityManager.createNativeQuery(anyString(), eq(Tuple.class))).thenReturn(query);
        when(query.setParameter(anyString(), any())).thenReturn(query);
        when(query.getResultList()).thenReturn(List.of(tuple));
        when(tuple.get("order_date")).thenReturn(java.sql.Date.valueOf("2026-10-09"));
        when(tuple.get("service_type_code")).thenReturn("CUSTOM_DETAILING");
        when(tuple.get("service_name")).thenReturn("Ceramic coating");
        when(tuple.get("service_type_name")).thenReturn("Custom detailing");
        when(tuple.get("net_revenue")).thenReturn("400000.00");
        when(tuple.get("gross_revenue")).thenReturn("400000.00");

        var result = repository.getRevenue(LocalDate.of(2026, 10, 9), LocalDate.of(2026, 10, 9), "DONE");

        assertEquals("CUSTOM_DETAILING", result.get(0).getServiceTypeCode());
        assertEquals("Custom detailing", result.get(0).getServiceTypeName());
        assertEquals("400000.00", result.get(0).getNetRevenue().toPlainString());
        assertEquals(result.get(0).getNetRevenue(), result.get(0).getGrossRevenue());
    }
}
