package com.alphawash.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.alphawash.entity.Product;
import com.alphawash.exception.BusinessException;
import com.alphawash.repository.InventoryTransactionRepository;
import com.alphawash.repository.ProductRepository;
import com.alphawash.request.InventoryAdjustRequest;
import com.alphawash.service.impl.InventoryServiceImpl;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class InventoryGuardTest {
    @Mock ProductRepository products;
    @Mock InventoryTransactionRepository transactions;
    @InjectMocks InventoryServiceImpl service;

    @Test
    void invalidQuantityOverdrawAndOverflowCannotChangeStock() {
        Product product = Product.builder().code("P001").currentStock(5).build();
        when(products.findByCodeAndDeleteFlagFalse("P001")).thenReturn(Optional.of(product));
        for (var request : new InventoryAdjustRequest[] {
            new InventoryAdjustRequest("P001", -2, "STOCK_OUT", null, null),
            new InventoryAdjustRequest("P001", 8, "STOCK_OUT", null, null),
            new InventoryAdjustRequest("P001", -1, "ADJUSTMENT", null, null),
            new InventoryAdjustRequest("P001", Integer.MAX_VALUE, "STOCK_IN", null, null)
        }) {
            assertThrows(BusinessException.class, () -> service.adjust(request));
            assertEquals(5, product.getCurrentStock());
        }
        verify(products, never()).save(any());
        verifyNoInteractions(transactions);
    }
}
