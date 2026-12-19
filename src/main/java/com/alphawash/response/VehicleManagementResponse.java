package com.alphawash.response;

import com.alphawash.repository.VehicleManagementRepository;

public record VehicleManagementResponse(
        PageResponse<VehicleManagementRepository.Row> page, VehicleManagementRepository.Summary summary) {}
