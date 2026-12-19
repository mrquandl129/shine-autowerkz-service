package com.alphawash.converter;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.alphawash.entity.ServiceItem;
import com.alphawash.repository.EmployeeRepository;
import com.alphawash.repository.OrderProductDtlRepository;
import com.alphawash.repository.ServiceItemRepository;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class OrderConverterBridgeTest {
    @Mock OrderProductDtlRepository products;
    @Mock ServiceItemRepository items;
    @Mock EmployeeRepository employees;
    @InjectMocks OrderConverter converter;

    @Test
    void mixedLegacyAndNewServiceInvoicePreservesEachIdentityAndPrice() {
        UUID itemId = UUID.fromString("10000000-0000-0000-0000-000000000001");
        ServiceItem item = ServiceItem.builder().id(itemId).name("PPF package")
                .categoryCode("PPF").active(false).build();
        item.setDeleteFlag(true);
        when(items.findAllById(any())).thenReturn(List.of(item));
        Object[] legacy = row();
        legacy[30] = 5L;
        legacy[31] = "S001";
        legacy[32] = "Legacy wash";
        legacy[33] = "ST001";
        legacy[38] = 6L;
        legacy[39] = "SC001";
        legacy[40] = new BigDecimal("70");
        legacy[41] = "M";
        legacy[42] = "SC001";
        Object[] modern = row();
        modern[42] = "SI_" + itemId;

        var result = converter.mapToOrderFullDto(List.of(legacy, modern), employees);
        var services = result.get(0).getOrderDetails().get(0).getService();

        assertEquals(2, services.size());
        assertEquals("Legacy wash", services.get(0).getServiceName());
        assertEquals("SC001", services.get(0).getServiceCatalog().getCode());
        assertEquals(new BigDecimal("70"), services.get(0).getServiceCatalog().getListedPrice());
        assertEquals("PPF package", services.get(1).getServiceName());
        assertEquals(itemId.toString(), services.get(1).getServiceCode());
        assertEquals("SI_" + itemId, services.get(1).getServiceCatalog().getCode());
        assertEquals(new BigDecimal("150"), services.get(1).getServiceCatalog().getListedPrice());
        assertEquals("M", services.get(1).getServiceCatalog().getSize());
        assertEquals(2, services.get(1).getQuantity());
        assertFalse(services.get(1).getAdjustedPriceFlag());
        verify(items, times(1)).findAllById(any());
    }

    @Test
    void legacy42ColumnResultsStayReadableWithoutLoadingNewCatalog() {
        Object[] legacy = Arrays.copyOf(row(), 42);
        legacy[30] = 5L;
        legacy[31] = "S001";
        legacy[32] = "Legacy wash";
        legacy[39] = "SC001";
        var result = converter.mapToOrderFullDto(List.<Object[]>of(legacy), employees);
        assertEquals("Legacy wash", result.get(0).getOrderDetails().get(0).getService().get(0).getServiceName());
        verifyNoInteractions(items);
    }

    @Test
    void unavailableHistoricalMetadataKeepsStoredServiceAndSalePriceOnInvoice() {
        Object[] modern = row();
        modern[42] = "SI_10000000-0000-0000-0000-000000000002";
        var result = converter.mapToOrderFullDto(List.<Object[]>of(modern), employees);
        var service = result.get(0).getOrderDetails().get(0).getService().get(0);
        assertEquals(modern[42], service.getServiceName());
        assertEquals(new BigDecimal("150"), service.getServiceCatalog().getListedPrice());
    }

    private Object[] row() {
        Object[] row = new Object[43];
        row[0] = UUID.fromString("20000000-0000-0000-0000-000000000001");
        row[1] = "ORDER";
        row[5] = "DONE";
        row[10] = new BigDecimal("370");
        row[12] = false;
        row[16] = "OD-TEST";
        row[19] = "";
        row[20] = UUID.fromString("30000000-0000-0000-0000-000000000001");
        row[21] = "TEST123";
        row[29] = "M";
        row[34] = new BigDecimal("150");
        row[35] = false;
        row[37] = 2;
        return row;
    }
}
