package com.alphawash.appointment.request;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

public record ConfirmAppointmentRequest(
        Integer version,
        @JsonFormat(pattern = "yyyy-MM-dd") LocalDate requestedDate,
        @JsonFormat(pattern = "HH:mm") LocalTime requestedTime,
        BigDecimal confirmedPrice) {}
