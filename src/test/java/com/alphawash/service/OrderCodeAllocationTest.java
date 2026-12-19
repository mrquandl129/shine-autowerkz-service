package com.alphawash.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.alphawash.converter.OrderConverter;
import com.alphawash.entity.*;
import com.alphawash.repository.*;
import com.alphawash.request.OrderCreateRequest;
import com.alphawash.service.impl.OrderServiceImpl;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class OrderCodeAllocationTest {
    @Mock OrderRepository orders;
    @Mock EmployeeRepository employees;
    @Mock CustomerRepository customers;
    @Mock ServiceCatalogRepository catalogs;
    @Mock ServiceItemRepository items;
    @Mock ModelRepository models;
    @Mock BrandRepository brands;
    @Mock VehicleRepository vehicles;
    @Mock OrderDetailRepository details;
    @Mock OrderServiceDtlRepository serviceDetails;
    @Mock OrderProductDtlRepository productDetails;
    @Mock ProductRepository products;
    @Mock InventoryService inventory;
    @Mock OrderConverter converter;
    @InjectMocks OrderServiceImpl service;

    @Test
    void creatingAfterCancellationUsesReservedNumbersAndKeepsExistingCodeFormat() {
        String date = LocalDate.now().format(DateTimeFormatter.ofPattern("ddMMyyyy"));
        AtomicLong orderNumbers = new AtomicLong(3);
        AtomicLong detailNumbers = new AtomicLong(7);
        when(orders.allocateNextOrderNumber("O" + date)).thenAnswer(i -> orderNumbers.incrementAndGet());
        when(details.allocateNextDetailNumber("D" + date, "OD-" + date))
                .thenAnswer(i -> detailNumbers.incrementAndGet());
        Vehicle vehicle = Vehicle.builder().licensePlate("TEST123").brand(new Brand()).model(new Model()).build();
        when(vehicles.findActiveByLicensePlate("TEST123")).thenReturn(Optional.of(vehicle));
        List<Order> savedOrders = new ArrayList<>();
        when(orders.save(any())).thenAnswer(invocation -> {
            Order order = invocation.getArgument(0);
            if (order.getId() == null) {
                order.setId(UUID.randomUUID());
                savedOrders.add(order);
            }
            return order;
        });
        UUID firstId = service.createOrder(request());
        Order first = savedOrders.get(0);
        when(orders.findByIdAndDeleteFlagFalse(firstId)).thenReturn(Optional.of(first));
        when(details.findByOrder_CodeAndDeleteFlagFalse(first.getCode())).thenReturn(List.of());
        service.cancelOrderById(firstId);
        service.createOrder(request());

        assertTrue(first.getDeleteFlag());
        assertEquals("O" + date + "-004", first.getCode());
        assertEquals("O" + date + "-005", savedOrders.get(1).getCode());
        var savedDetails = org.mockito.ArgumentCaptor.forClass(OrderDetail.class);
        verify(details, times(2)).save(savedDetails.capture());
        assertEquals("OD-" + date + "-008", savedDetails.getAllValues().get(0).getCode());
        assertEquals("OD-" + date + "-009", savedDetails.getAllValues().get(1).getCode());
        verify(orders, never()).countByDate(any());
        verify(details, never()).countByDay(any());
    }

    @Test
    void reservedNumberBeyondThreeDigitsIsNotTruncated() {
        when(orders.allocateNextOrderNumber(anyString())).thenReturn(1000L);
        assertTrue(service.generateOrderCode().endsWith("-1000"));
    }

    private OrderCreateRequest request() {
        var detail = new OrderCreateRequest.OrderDetailRequest(List.of(), List.of(), null, "PENDING", null,
                "TEST123", "B001", "M001", null, null);
        return new OrderCreateRequest(null, null, null, null, null, null, LocalDateTime.now(), null, null,
                "CASH", "PENDING", BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                BigDecimal.ZERO, null, List.of(detail));
    }
}
