package com.alphawash.appointment.request;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

public record CreateAppointmentRequest(
        String customerName,
        String phone,
        String vehicleDescription,
        String serviceCatalogCode,
        String requestedService,
        @JsonFormat(pattern = "yyyy-MM-dd") LocalDate requestedDate,
        @JsonFormat(pattern = "HH:mm") LocalTime requestedTime,
        String timezone,
        BigDecimal estimatedPrice,
        String note) {}
