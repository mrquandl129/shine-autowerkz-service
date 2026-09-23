package com.alphawash.appointment.response;

import com.alphawash.appointment.entity.AiAppointment;
import com.alphawash.appointment.entity.AppointmentStatus;
import com.fasterxml.jackson.annotation.JsonFormat;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

public record AppointmentResponse(
        UUID id,
        String code,
        AppointmentStatus status,
        String customerName,
        String phone,
        String vehicleDescription,
        String serviceCatalogCode,
        String requestedService,
        @JsonFormat(pattern = "yyyy-MM-dd") LocalDate requestedDate,
        @JsonFormat(pattern = "HH:mm") LocalTime requestedTime,
        String timezone,
        BigDecimal estimatedPrice,
        BigDecimal confirmedPrice,
        String note,
        Integer version,
        UUID orderId,
        String orderCode,
        String createdAt,
        String confirmedBy) {
    public static AppointmentResponse from(AiAppointment a) {
        return new AppointmentResponse(
                a.getId(),
                a.getCode(),
                a.getStatus(),
                a.getCustomerName(),
                a.getPhone(),
                a.getVehicleDescription(),
                a.getServiceCatalogCode(),
                a.getRequestedService(),
                a.getRequestedDate(),
                a.getRequestedTime(),
                a.getTimezone(),
                a.getEstimatedPrice(),
                a.getConfirmedPrice(),
                a.getNote(),
                a.getVersion(),
                a.getOrderId(),
                a.getOrderCode(),
                a.getCreatedAt() == null ? null : a.getCreatedAt().toString(),
                a.getConfirmedBy());
    }
}
