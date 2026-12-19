package com.alphawash.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.alphawash.converter.OrderConverter;
import com.alphawash.entity.*;
import com.alphawash.exception.BusinessException;
import com.alphawash.repository.*;
import com.alphawash.request.OrderCreateRequest;
import com.alphawash.request.OrderUpdateRequest;
import com.alphawash.service.impl.OrderServiceImpl;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class OrderServiceBridgeTest {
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

    final UUID itemId = UUID.fromString("10000000-0000-0000-0000-000000000001");
    final UUID orderId = UUID.fromString("20000000-0000-0000-0000-000000000001");
    Vehicle vehicle;

    @BeforeEach
    void prepareVehicle() {
        vehicle = Vehicle.builder().licensePlate("TEST123")
                .brand(new Brand()).model(new Model()).build();
        lenient().when(vehicles.findActiveByLicensePlate("TEST123")).thenReturn(Optional.of(vehicle));
        lenient().when(orders.save(any())).thenAnswer(invocation -> {
            Order order = invocation.getArgument(0);
            if (order.getId() == null) order.setId(orderId);
            return order;
        });
        lenient().when(serviceDetails.generateOrderServiceDtlSequenceCode()).thenReturn("OSD-TEST");
    }

    @Test
    void createsNewCatalogServiceWithItsSalePriceAndQuantityEvenWithoutAdjustmentFlag() {
        activeItem();
        var request = new OrderCreateRequest.ServiceCreateRequest(null, itemId.toString(),
                new BigDecimal("125.50"), false, null, 2);

        assertEquals(orderId, service.createOrder(createRequest(List.of(request))));

        var saved = ArgumentCaptor.forClass(OrderServiceDtl.class);
        verify(serviceDetails).save(saved.capture());
        assertEquals("SI_" + itemId, saved.getValue().getServiceCatalogCode());
        assertEquals(new BigDecimal("125.50"), saved.getValue().getAdjustedPrice());
        assertEquals(2, saved.getValue().getQuantity());
        assertFalse(saved.getValue().getAdjustedPriceFlag());
        verifyNoInteractions(catalogs, inventory);
    }

    @Test
    void legacyCreateKeepsCatalogValidationAndAdjustmentFields() {
        when(catalogs.findByCode("SC001")).thenReturn(Optional.of(new ServiceCatalog()));
        var request = new OrderCreateRequest.ServiceCreateRequest("SC001", new BigDecimal("80"),
                true, "Agreed price", 3);
        service.createOrder(createRequest(List.of(request)));

        var saved = ArgumentCaptor.forClass(OrderServiceDtl.class);
        verify(serviceDetails).save(saved.capture());
        assertEquals("SC001", saved.getValue().getServiceCatalogCode());
        assertTrue(saved.getValue().getAdjustedPriceFlag());
        assertEquals("Agreed price", saved.getValue().getAdjustedPriceReason());
        assertEquals(3, saved.getValue().getQuantity());
        verifyNoInteractions(items);
    }

    @Test
    void rejectsMalformedMissingInactiveAndDeletedNewServices() {
        var malformed = new OrderCreateRequest.ServiceCreateRequest(null, "not-a-uuid", BigDecimal.ONE,
                false, null, 1);
        assertThrows(BusinessException.class, () -> service.createOrder(createRequest(List.of(malformed))));
        var request = new OrderCreateRequest.ServiceCreateRequest(null, itemId.toString(), BigDecimal.ONE,
                false, null, 1);
        when(items.findById(itemId)).thenReturn(Optional.empty());
        assertThrows(BusinessException.class, () -> service.createOrder(createRequest(List.of(request))));
        var item = ServiceItem.builder().id(itemId).active(false).build();
        when(items.findById(itemId)).thenReturn(Optional.of(item));
        assertThrows(BusinessException.class, () -> service.createOrder(createRequest(List.of(request))));
        item.setActive(true);
        item.setDeleteFlag(true);
        assertThrows(BusinessException.class, () -> service.createOrder(createRequest(List.of(request))));
        verify(serviceDetails, never()).save(any());
    }

    @Test
    void rejectsMissingAndNegativePricesOnCreate() {
        activeItem();
        for (BigDecimal price : new BigDecimal[] {null, new BigDecimal("-1")}) {
            var request = new OrderCreateRequest.ServiceCreateRequest(null, itemId.toString(), price,
                    false, null, 1);
            BusinessException error = assertThrows(BusinessException.class,
                    () -> service.createOrder(createRequest(List.of(request))));
            assertTrue(error.getMessage().contains("không được để trống hoặc âm"));
        }
        verify(serviceDetails, never()).save(any());
    }

    @Test
    void rejectsConflictingLegacyAndNewIdentifiersBeforeSavingServiceLine() {
        var request = new OrderCreateRequest.ServiceCreateRequest("SC001", itemId.toString(),
                BigDecimal.ONE, false, null, 1);
        BusinessException error = assertThrows(BusinessException.class,
                () -> service.createOrder(createRequest(List.of(request))));
        assertTrue(error.getMessage().contains("một nguồn"));
        verify(serviceDetails, never()).save(any());
        verifyNoInteractions(catalogs, items);
    }

    @Test
    void updatesExistingSiCodeInPlaceInsteadOfDeletingOrDuplicatingInvoiceLine() {
        activeItem();
        Order order = ownedDetail();
        OrderServiceDtl existing = OrderServiceDtl.builder().code("EXISTING")
                .serviceCatalogCode("SI_" + itemId).build();
        when(serviceDetails.findByOrderDetailCode("OD-TEST")).thenReturn(List.of(existing));
        var request = new OrderUpdateRequest.ServiceUpdateRequest("SI_" + itemId, null,
                new BigDecimal("300"), true, "Updated", 4);

        service.updateOrder(updateRequest(order.getId(), "OD-TEST", List.of(request)));

        verify(serviceDetails).save(existing);
        verify(serviceDetails, never()).deleteByOrderDetailCodeAndServiceCatalogCodes(anyString(), anySet());
        assertEquals(new BigDecimal("300"), existing.getAdjustedPrice());
        assertEquals(4, existing.getQuantity());
        assertTrue(existing.getAdjustedPriceFlag());
        assertEquals("Updated", existing.getAdjustedPriceReason());
    }

    @Test
    void acceptsZeroPriceAsGiftedServiceOnUpdate() {
        activeItem();
        Order order = ownedDetail();
        OrderServiceDtl existing = OrderServiceDtl.builder().code("EXISTING")
                .serviceCatalogCode("SI_" + itemId).build();
        when(serviceDetails.findByOrderDetailCode("OD-TEST")).thenReturn(List.of(existing));
        var request = new OrderUpdateRequest.ServiceUpdateRequest("SI_" + itemId, null,
                BigDecimal.ZERO, true, "Tặng dịch vụ", 1);

        service.updateOrder(updateRequest(order.getId(), "OD-TEST", List.of(request)));

        verify(serviceDetails).save(existing);
        assertEquals(0, BigDecimal.ZERO.compareTo(existing.getAdjustedPrice()));
        assertEquals("Tặng dịch vụ", existing.getAdjustedPriceReason());
    }

    @Test
    void rejectsInvalidPriceAndInactiveItemBeforeRemovingAnyExistingLinesOnUpdate() {
        activeItem();
        Order order = ownedDetail();
        when(serviceDetails.findByOrderDetailCode("OD-TEST")).thenReturn(List.of(
                OrderServiceDtl.builder().code("OLD").serviceCatalogCode("SC001").build()));
        for (BigDecimal price : new BigDecimal[] {null, new BigDecimal("-1")}) {
            var request = new OrderUpdateRequest.ServiceUpdateRequest(null, itemId.toString(), price,
                    false, null, 1);
            BusinessException error = assertThrows(BusinessException.class,
                    () -> service.updateOrder(updateRequest(order.getId(), "OD-TEST", List.of(request))));
            assertTrue(error.getMessage().contains("không được để trống hoặc âm"));
        }
        when(items.findById(itemId)).thenReturn(Optional.of(ServiceItem.builder().id(itemId).active(false).build()));
        var inactive = new OrderUpdateRequest.ServiceUpdateRequest(null, itemId.toString(), BigDecimal.ONE,
                false, null, 1);
        BusinessException error = assertThrows(BusinessException.class,
                () -> service.updateOrder(updateRequest(order.getId(), "OD-TEST", List.of(inactive))));
        assertTrue(error.getMessage().contains("không tồn tại hoặc đã ẩn"));
        verify(serviceDetails, never()).deleteByOrderDetailCodeAndServiceCatalogCodes(anyString(), anySet());
        verify(serviceDetails, never()).save(any());
    }

    @Test
    void preventsEditingDetailOwnedByAnotherOrder() {
        Order order = Order.builder().id(orderId).code("ORDER").build();
        when(orders.findByIdAndDeleteFlagFalse(orderId)).thenReturn(Optional.of(order));
        Order another = Order.builder().id(UUID.randomUUID()).code("OTHER").build();
        when(details.findByCode("OD-TEST")).thenReturn(Optional.of(
                OrderDetail.builder().code("OD-TEST").order(another).build()));
        BusinessException error = assertThrows(BusinessException.class,
                () -> service.updateOrder(updateRequest(order.getId(), "OD-TEST", List.of())));
        assertTrue(error.getMessage().contains("không thuộc đơn hàng"));
        verifyNoInteractions(serviceDetails, inventory);
    }

    @Test
    void retainedInvoiceCanEditHiddenOrSoftDeletedServiceButCannotAddItElsewhere() {
        Order order = ownedDetail();
        OrderServiceDtl existing = OrderServiceDtl.builder().code("EXISTING")
                .serviceCatalogCode("SI_" + itemId).build();
        when(serviceDetails.findByOrderDetailCode("OD-TEST")).thenReturn(List.of(existing));
        ServiceItem item = ServiceItem.builder().id(itemId).active(false).build();
        when(items.findById(itemId)).thenReturn(Optional.of(item));
        var request = new OrderUpdateRequest.ServiceUpdateRequest(null, itemId.toString(),
                new BigDecimal("150"), true, "Existing agreed price", 1);
        service.updateOrder(updateRequest(order.getId(), "OD-TEST", List.of(request)));
        item.setActive(true);
        item.setDeleteFlag(true);
        service.updateOrder(updateRequest(order.getId(), "OD-TEST", List.of(request)));
        verify(serviceDetails, times(2)).save(existing);

        when(serviceDetails.findByOrderDetailCode("OD-TEST")).thenReturn(List.of());
        BusinessException error = assertThrows(BusinessException.class,
                () -> service.updateOrder(updateRequest(order.getId(), "OD-TEST", List.of(request))));
        assertTrue(error.getMessage().contains("đã ẩn"));
        var create = new OrderCreateRequest.ServiceCreateRequest(null, itemId.toString(),
                BigDecimal.ONE, false, null, 1);
        assertThrows(BusinessException.class, () -> service.createOrder(createRequest(List.of(create))));
    }

    @Test
    void duplicateNewServiceAliasesAreRejectedBeforeWritingInvoiceLines() {
        activeItem();
        var byId = new OrderCreateRequest.ServiceCreateRequest(null, itemId.toString(),
                BigDecimal.ONE, false, null, 1);
        var byCode = new OrderCreateRequest.ServiceCreateRequest("SI_" + itemId, null,
                BigDecimal.ONE, false, null, 1);
        BusinessException createError = assertThrows(BusinessException.class,
                () -> service.createOrder(createRequest(List.of(byId, byCode))));
        assertTrue(createError.getMessage().contains("bị trùng"));
        Order order = ownedDetail();
        var update = new OrderUpdateRequest.ServiceUpdateRequest(null, itemId.toString(),
                BigDecimal.ONE, false, null, 1);
        BusinessException updateError = assertThrows(BusinessException.class,
                () -> service.updateOrder(updateRequest(order.getId(), "OD-TEST", List.of(update, update))));
        assertTrue(updateError.getMessage().contains("bị trùng"));
        verify(serviceDetails, never()).save(any());
    }

    @Test
    void fillsMissingCrmVehicleMetadataWhenCreatingOrder() {
        vehicle.setBrand(null);
        vehicle.setModel(null);
        Brand brand = Brand.builder().code("B001").build();
        Model model = Model.builder().code("M001").build();
        when(brands.findByCode("B001")).thenReturn(Optional.of(brand));
        when(models.findByCode("M001")).thenReturn(Optional.of(model));

        service.createOrder(createRequest(List.of()));

        assertSame(brand, vehicle.getBrand());
        assertSame(model, vehicle.getModel());
        verify(vehicles).save(vehicle);
    }

    @Test
    void secondCancellationCannotReturnInventoryAgain() {
        Order order = Order.builder().id(orderId).code("ORDER").build();
        order.setDeleteFlag(false);
        when(orders.findByIdAndDeleteFlagFalse(orderId)).thenAnswer(invocation ->
                order.getDeleteFlag() ? Optional.empty() : Optional.of(order));
        OrderDetail detail = OrderDetail.builder().code("OD-TEST").order(order).build();
        Product product = Product.builder().code("P001").trackInventory(true).build();
        when(details.findByOrder_CodeAndDeleteFlagFalse("ORDER")).thenReturn(List.of(detail));
        when(productDetails.findByOrderDetail_CodeAndDeleteFlagFalse("OD-TEST")).thenReturn(List.of(
                OrderProductDtl.builder().product(product).quantity(2).build()));

        service.cancelOrderById(orderId);
        assertThrows(BusinessException.class, () -> service.cancelOrderById(orderId));
        verify(inventory, times(1)).addStock("P001", 2, "ORDER");
    }

    private void activeItem() {
        when(items.findById(itemId)).thenReturn(Optional.of(ServiceItem.builder()
                .id(itemId).name("Film service").active(true).build()));
    }

    private Order ownedDetail() {
        Order order = Order.builder().id(orderId).code("ORDER").build();
        when(orders.findByIdAndDeleteFlagFalse(orderId)).thenReturn(Optional.of(order));
        when(details.findByCode("OD-TEST")).thenReturn(Optional.of(
                OrderDetail.builder().code("OD-TEST").order(order).vehicle(vehicle).build()));
        return order;
    }

    private OrderCreateRequest createRequest(List<OrderCreateRequest.ServiceCreateRequest> services) {
        var detail = new OrderCreateRequest.OrderDetailRequest(List.of(), services, null, "PENDING", null,
                "TEST123", "B001", "M001", null, null);
        return new OrderCreateRequest(null, null, null, null, null, null, LocalDateTime.now(), null, null,
                "CASH", "DONE", BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                new BigDecimal("251"), null, List.of(detail));
    }

    private OrderUpdateRequest updateRequest(UUID id, String detailCode,
            List<OrderUpdateRequest.ServiceUpdateRequest> services) {
        var detail = new OrderUpdateRequest.OrderDetailUpdateRequest(detailCode, "TEST123", "B001", "M001",
                null, null, "PENDING", null, List.of(), services, null);
        return new OrderUpdateRequest(id, null, null, null, null, null, null, "DONE", "CASH", null, null,
                LocalDateTime.now(), BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                new BigDecimal("300"), null, List.of(detail));
    }
}
