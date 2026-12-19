package com.alphawash.appointment;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.alphawash.exception.BusinessException;
import com.alphawash.integration.AiIntegrationTokenService;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class AiIntegrationTokenServiceTest {
    @Test
    void acceptsOnlyTheConfiguredToken() {
        AiIntegrationTokenService service = new AiIntegrationTokenService("phase2-test-token");

        assertDoesNotThrow(() -> service.requireValid("phase2-test-token"));
        BusinessException exception = assertThrows(BusinessException.class, () -> service.requireValid("wrong"));
        assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatus());
    }

    @Test
    void refusesAnUnsetTokenConfiguration() {
        AiIntegrationTokenService service = new AiIntegrationTokenService("");

        BusinessException exception = assertThrows(BusinessException.class, () -> service.requireValid("anything"));
        assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatus());
    }
}
