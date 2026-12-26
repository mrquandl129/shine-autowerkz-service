package com.alphawash.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

import com.alphawash.exception.BusinessException;
import com.alphawash.repository.BonusRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class BonusServiceTest {

    @ParameterizedTest
    @CsvSource({
        "1500000, 1500000, 1500000, 1500000", // một xe, không giảm giá
        "2300000, 2300000, 1495000, 1495000", // một xe, giảm 35%
        "1640000, 3920000, 2744000, 1148000", // nhiều xe chung hoá đơn, giảm 30%
        "10694000, 10694000, 11549520, 11549520", // có VAT
        "0, 0, 0, 0"
    })
    void allocatesOrderTotalToCar(BigDecimal car, BigDecimal subtotal, BigDecimal total, BigDecimal expected) {
        assertEquals(0, expected.compareTo(BonusService.carPrice(car, subtotal, total)));
    }

    @Test
    void rejectsReversedRangeAndNegativeMinPrice() {
        BonusRepository repository = mock(BonusRepository.class);
        BonusService service = new BonusService(repository);
        LocalDate day = LocalDate.of(2026, 12, 25);

        assertThrows(BusinessException.class, () -> service.getLargeServices(day, day.minusDays(1), BigDecimal.ZERO));
        assertThrows(BusinessException.class, () -> service.getLargeServices(day, day, BigDecimal.valueOf(-1)));
        verifyNoInteractions(repository);
    }
}
