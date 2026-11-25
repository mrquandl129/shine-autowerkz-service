package com.alphawash.response;

import com.alphawash.repository.VehicleManagementRepository.VisitGroup;
import java.util.List;

/** Thống kê hãng / dòng xe vào xưởng nhiều nhất trong khoảng thời gian. */
public record VehicleVisitStatsResponse(
        String dateFrom,
        String dateTo,
        long totalVisits,
        long totalVehicles,
        /** Lượt của xe chưa gán hãng / dòng xe — không nằm trong bảng xếp hạng. */
        long unknownBrandVisits,
        long unknownModelVisits,
        List<VisitGroup> topBrands,
        List<VisitGroup> topModels) {}
