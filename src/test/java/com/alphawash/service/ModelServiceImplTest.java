package com.alphawash.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;

import com.alphawash.entity.Model;
import com.alphawash.exception.BusinessException;
import com.alphawash.repository.BrandRepository;
import com.alphawash.repository.ModelRepository;
import com.alphawash.service.impl.ModelServiceImpl;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

@ExtendWith(MockitoExtension.class)
class ModelServiceImplTest {

    @Mock
    ModelRepository modelRepository;

    @Mock
    BrandRepository brandRepository;

    @Test
    void rejectsCreateWhenBrandDoesNotExistWithClientError() {
        when(brandRepository.findById(99L)).thenReturn(Optional.empty());
        var service = new ModelServiceImpl(modelRepository, brandRepository);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> service.create(
                        com.alphawash.dto.ModelDto.builder().brandId(99L).build()));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatus());
    }

    @Test
    void mapsNullSizeWithoutThrowingWhenDatabaseRowIsIncomplete() {
        when(modelRepository.findByBrandCode("B0001"))
                .thenReturn(List.of(Model.builder()
                        .id(1L)
                        .code("M0001")
                        .modelName("Unknown")
                        .size(null)
                        .build()));
        var service = new ModelServiceImpl(modelRepository, brandRepository);

        var result = service.findByBrandCode("B0001");

        assertEquals(1, result.size());
        assertEquals("M0001", result.get(0).getCode());
        assertNull(result.get(0).getSize());
    }

    @Test
    void rejectsBlankBrandCode() {
        var service = new ModelServiceImpl(modelRepository, brandRepository);

        BusinessException exception = assertThrows(BusinessException.class, () -> service.findByBrandCode("  "));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatus());
    }

    @Test
    void generatesMissingModelCodeForNewManagementFormAndPreservesExplicitCodes() {
        var brand = com.alphawash.entity.Brand.builder().id(1L).code("B0001").build();
        when(brandRepository.findById(1L)).thenReturn(Optional.of(brand));
        when(modelRepository.generateModelCode()).thenReturn("M9001");
        when(modelRepository.save(any(Model.class))).thenAnswer(invocation -> invocation.getArgument(0));
        var service = new ModelServiceImpl(modelRepository, brandRepository);

        var generated = service.create(com.alphawash.dto.ModelDto.builder()
                .brandId(1L).modelName("New XL model").size("XL").build());
        assertEquals("M9001", generated.getCode());
        assertEquals("XL", generated.getSize());
        var explicit = service.create(com.alphawash.dto.ModelDto.builder()
                .brandId(1L).code("M9002").modelName("Explicit model").build());
        assertEquals("M9002", explicit.getCode());
        verify(modelRepository).generateModelCode();
    }
}
