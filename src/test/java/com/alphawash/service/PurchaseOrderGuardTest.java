package com.alphawash.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.alphawash.constant.PurchaseOrderStatus;
import com.alphawash.entity.*;
import com.alphawash.exception.BusinessException;
import com.alphawash.repository.*;
import com.alphawash.request.PurchaseOrderReceiveRequest;
import com.alphawash.service.impl.PurchaseOrderServiceImpl;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PurchaseOrderGuardTest {
    @Mock PurchaseOrderRepository orders;
    @Mock PurchaseOrderItemRepository items;
    @Mock ProductRepository products;
    @Mock SupplierRepository suppliers;
    @Mock InventoryService inventory;
    @InjectMocks PurchaseOrderServiceImpl service;

    @Test
    void receivingOneCompleteLineLeavesOtherLinesPartialAndRejectsOverReceipt() {
        PurchaseOrder order = PurchaseOrder.builder().code("PO-TEST").status(PurchaseOrderStatus.ORDERED).build();
        var first = line("A");
        var second = line("B");
        when(orders.findByCodeAndDeleteFlagFalse("PO-TEST")).thenReturn(Optional.of(order));
        when(items.findByPurchaseOrder_CodeAndDeleteFlagFalse("PO-TEST")).thenReturn(List.of(first, second));
        when(orders.save(order)).thenReturn(order);

        service.receive("PO-TEST", new PurchaseOrderReceiveRequest(List.of(
                new PurchaseOrderReceiveRequest.ReceiveItem("A", 10))));
        assertEquals(PurchaseOrderStatus.PARTIAL_RECEIVED, order.getStatus());
        assertEquals(10, first.getReceivedQuantity());
        assertEquals(0, second.getReceivedQuantity());
        assertThrows(BusinessException.class, () -> service.receive("PO-TEST",
                new PurchaseOrderReceiveRequest(List.of(new PurchaseOrderReceiveRequest.ReceiveItem("A", 1)))));
        verify(inventory, times(1)).addStock("A", 10, "PO-TEST");
        verifyNoMoreInteractions(inventory);
    }

    @Test
    void cancelledAndCompletedOrdersCannotReceiveInventoryAgain() {
        PurchaseOrder order = PurchaseOrder.builder().code("PO-TEST").status(PurchaseOrderStatus.CANCELLED).build();
        when(orders.findByCodeAndDeleteFlagFalse("PO-TEST")).thenReturn(Optional.of(order));
        var request = new PurchaseOrderReceiveRequest(List.of(new PurchaseOrderReceiveRequest.ReceiveItem("A", 1)));
        assertThrows(BusinessException.class, () -> service.receive("PO-TEST", request));
        order.setStatus(PurchaseOrderStatus.RECEIVED);
        assertThrows(BusinessException.class, () -> service.receive("PO-TEST", request));
        verifyNoInteractions(inventory, items);
        verify(orders, never()).save(any());
    }

    private PurchaseOrderItem line(String code) {
        return PurchaseOrderItem.builder().product(Product.builder().code(code).build())
                .quantity(10).receivedQuantity(0).build();
    }
}
