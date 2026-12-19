package com.alphawash.service.impl;

import com.alphawash.converter.VehicleConverter;
import com.alphawash.dto.VehicleDto;
import com.alphawash.entity.Brand;
import com.alphawash.entity.Model;
import com.alphawash.entity.Vehicle;
import com.alphawash.exception.BusinessException;
import com.alphawash.repository.BrandRepository;
import com.alphawash.repository.ModelRepository;
import com.alphawash.repository.VehicleManagementRepository;
import com.alphawash.repository.VehicleRepository;
import com.alphawash.request.VehicleInfoUpdateRequest;
import com.alphawash.response.PageResponse;
import com.alphawash.response.VehicleManagementResponse;
import com.alphawash.service.VehicleService;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Trang Quản lý xe: danh sách xe đã vào xưởng, gán khách, sửa thông tin xe (không đổi biển số). */
@Service
@RequiredArgsConstructor
public class VehicleManagementService {

    private final VehicleManagementRepository managementRepository;
    private final VehicleRepository vehicleRepository;
    private final BrandRepository brandRepository;
    private final ModelRepository modelRepository;
    private final VehicleService vehicleService;

    @Transactional(readOnly = true)
    public VehicleManagementResponse list(String search, String linked, String brandCode, int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        var criteria = new VehicleManagementRepository.Criteria(search, linked, brandCode);
        long total = managementRepository.count(criteria);
        var rows = total == 0
                ? java.util.List.<VehicleManagementRepository.Row>of()
                : managementRepository.search(criteria, safePage, safeSize);
        var pageResponse = PageResponse.<VehicleManagementRepository.Row>builder()
                .content(rows)
                .page(safePage)
                .size(safeSize)
                .totalElements(total)
                .totalPages((int) Math.ceil((double) total / safeSize))
                .build();
        return new VehicleManagementResponse(pageResponse, managementRepository.summary(criteria));
    }

    @Transactional(readOnly = true)
    public com.alphawash.response.VehicleVisitStatsResponse visitStats(String dateFrom, String dateTo, int limit) {
        String from = validDate(dateFrom);
        String to = validDate(dateTo);
        int safeLimit = Math.min(Math.max(limit, 1), 50);
        var totals = managementRepository.visitTotals(from, to);
        return new com.alphawash.response.VehicleVisitStatsResponse(
                from,
                to,
                totals.visits(),
                totals.vehicles(),
                totals.unknownBrandVisits(),
                totals.unknownModelVisits(),
                managementRepository.topBrands(from, to, safeLimit),
                managementRepository.topModels(from, to, safeLimit));
    }

    /** yyyy-MM-dd hoặc rỗng; sai định dạng → 400 (tránh lỗi SQL khi ép kiểu). */
    private static String validDate(String value) {
        if (value == null || value.isBlank()) return "";
        try {
            return java.time.LocalDate.parse(value.trim()).toString();
        } catch (java.time.format.DateTimeParseException e) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Ngày không hợp lệ (yyyy-MM-dd): " + value);
        }
    }

    @Transactional
    public VehicleDto updateInfo(UUID vehicleId, VehicleInfoUpdateRequest request) {
        Vehicle vehicle = vehicleRepository
                .findById(vehicleId)
                .filter(v -> !Boolean.TRUE.equals(v.getDeleteFlag()))
                .orElseThrow(
                        () -> new BusinessException(HttpStatus.NOT_FOUND, "Không tìm thấy xe với id: " + vehicleId));

        Brand brand = vehicle.getBrand();
        if (request.brandCode() != null && !request.brandCode().isBlank()) {
            brand = brandRepository
                    .findByCode(request.brandCode())
                    .orElseThrow(() -> new BusinessException(
                            HttpStatus.BAD_REQUEST, "Hãng xe không tồn tại: " + request.brandCode()));
        }
        Model model = vehicle.getModel();
        if (request.modelCode() != null && !request.modelCode().isBlank()) {
            model = modelRepository
                    .findByCode(request.modelCode())
                    .orElseThrow(() -> new BusinessException(
                            HttpStatus.BAD_REQUEST, "Dòng xe không tồn tại: " + request.modelCode()));
        }
        if (brand != null
                && model != null
                && model.getBrand() != null
                && !model.getBrand().getCode().equals(brand.getCode())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Dòng xe không thuộc hãng đã chọn");
        }
        vehicle.setBrand(brand);
        vehicle.setModel(model);
        if (request.imageUrl() != null) {
            vehicle.setImageUrl(
                    request.imageUrl().isBlank() ? null : request.imageUrl().trim());
        }
        if (request.note() != null) {
            vehicle.setNote(request.note().isBlank() ? null : request.note().trim());
        }
        // Biển số cố ý không được cập nhật ở đây.
        return VehicleConverter.INSTANCE.toDto(vehicleRepository.save(vehicle));
    }

    /**
     * Gắn xe cho khách (xe chưa có chủ, hoặc đã thuộc đúng khách này). Xe của khách khác → 409,
     * phải dùng chuyển quyền sở hữu. includeOrders: gán luôn các hoá đơn "Khách lẻ" của xe cho khách.
     */
    @Transactional
    public int assignCustomer(UUID vehicleId, UUID customerId, boolean includeOrders) {
        vehicleService.linkCustomer(vehicleId, customerId);
        return includeOrders ? managementRepository.assignOrdersWithoutCustomer(vehicleId, customerId) : 0;
    }
}
