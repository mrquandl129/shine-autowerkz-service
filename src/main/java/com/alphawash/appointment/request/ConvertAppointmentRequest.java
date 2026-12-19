package com.alphawash.appointment.request;

public record ConvertAppointmentRequest(
        Integer version, String licensePlate, String brandCode, String modelCode, String serviceCatalogCode) {}
