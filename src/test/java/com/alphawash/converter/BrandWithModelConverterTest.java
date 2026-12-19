package com.alphawash.converter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.alphawash.constant.Size;
import com.alphawash.dto.BrandWithModelDto;
import java.util.List;
import org.junit.jupiter.api.Test;

class BrandWithModelConverterTest {

    @Test
    void mapsGetModelsByBrandCodeResultUsingFunctionColumnOrder() {
        List<Object[]> rows = List.of(
                new Object[] {"M0001", "Civic", "L", "B0001", "Honda"},
                new Object[] {"M0002", "CR-V", Size.XL, "B0001", "Honda"});

        BrandWithModelDto result = BrandWithModelConverter.map(rows);

        assertEquals("B0001", result.getCode());
        assertEquals("Honda", result.getBrandName());
        assertEquals(2, result.getModels().size());
        assertEquals("M0001", result.getModels().get(0).getCode());
        assertEquals("L", result.getModels().get(0).getSize());
        assertEquals("XL", result.getModels().get(1).getSize());
    }

    @Test
    void returnsNullWhenBrandFunctionHasNoRows() {
        assertNull(BrandWithModelConverter.map(List.of()));
        assertEquals(List.of(), BrandWithModelConverter.mapList(List.of()));
    }
}
