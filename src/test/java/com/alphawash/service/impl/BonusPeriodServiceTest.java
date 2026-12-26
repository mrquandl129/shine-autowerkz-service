package com.alphawash.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.alphawash.entity.BonusPeriod;
import com.alphawash.exception.BusinessException;
import com.alphawash.repository.BonusPeriodRepository;
import com.alphawash.request.BonusPeriodRequest;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpStatus;

class BonusPeriodServiceTest {

    private final ObjectMapper mapper = new ObjectMapper();
    private final BonusPeriodRepository repository = mock(BonusPeriodRepository.class);
    private final BonusPeriodService service = new BonusPeriodService(repository, mapper);

    private static BonusPeriod stored(String month, String data, int version) {
        BonusPeriod period = BonusPeriod.builder().month(month).data(data).build();
        period.setExclusiveKey(version);
        return period;
    }

    @Test
    void newPeriodInheritsMembersOfPreviousPeriod() {
        when(repository.findFirstByMonthLessThanOrderByMonthDesc("2026-12"))
                .thenReturn(Optional.of(stored("2026-11", "{\"members\":[{\"id\":\"1\"}]}", 0)));

        var response = service.get("2026-12");

        assertNull(response.data());
        assertNull(response.version());
        assertEquals("1", response.previousMembers().get(0).get("id").asText());
    }

    @Test
    void rejectsStaleVersion() throws Exception {
        when(repository.findById("2026-12")).thenReturn(Optional.of(stored("2026-12", "{}", 3)));
        JsonNode data = mapper.readTree("{\"overtimeCars\":1}");

        for (Integer version : new Integer[] {null, 2}) {
            var error = assertThrows(
                    BusinessException.class, () -> service.save("2026-12", new BonusPeriodRequest(data, version)));
            assertEquals(HttpStatus.CONFLICT, error.getStatus());
        }
        verify(repository, never()).saveAndFlush(any());
    }

    @ParameterizedTest
    @ValueSource(strings = {"2026-13", "2026-1", "abc"})
    void rejectsInvalidMonth(String month) {
        assertThrows(BusinessException.class, () -> service.get(month));
    }
}
