package com.alphawash.endpoint;

import com.alphawash.constant.Constant;
import com.alphawash.dto.BasicVehicleServiceUsedSearchDto;
import com.alphawash.dto.CarSizeDto;
import com.alphawash.dto.VehicleDto;
import com.alphawash.request.BasicCarSizeRequest;
import com.alphawash.request.CarSizeCreateRequest;
import com.alphawash.request.VehicleRequest;
import com.alphawash.response.BasicCustomerVehicleDetailResponse;
import com.alphawash.response.VehiclePlateCheckResponse;
import com.alphawash.service.VehicleService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(Constant.API_VEHICLE)
@RequiredArgsConstructor
@Tag(name = "Vehicle", description = "Vehicle management operations")
public class VehicleController {

    private final VehicleService vehicleService;
    private final com.alphawash.service.impl.VehicleManagementService vehicleManagementService;

    @GetMapping(Constant.SEARCH_ENDPOINT)
    public ResponseEntity<List<VehicleDto>> search() {
        var result = vehicleService.search();
        return ResponseEntity.ok(result);
    }

    @PostMapping(Constant.INSERT_ENDPOINT)
    public ResponseEntity<VehicleDto> insert(@RequestBody VehicleRequest request) {
        var result = vehicleService.insert(request);
        return ResponseEntity.ok(result);
    }

    @PatchMapping(Constant.UPDATE_WITH_PATH_PARAMETER)
    public ResponseEntity<Void> update(@RequestBody VehicleRequest request) {
        vehicleService.update(request);
        return ResponseEntity.noContent().build();
    }

    @ApiResponses(
            value = {
                @ApiResponse(responseCode = "200", description = "Vehicle found"),
                @ApiResponse(responseCode = "404", description = "Vehicle not found"),
                @ApiResponse(responseCode = "400", description = "Invalid request data"),
                @ApiResponse(responseCode = "500", description = "Internal server error")
            })
    @GetMapping(Constant.ID_PATH_PARAMETER)
    public ResponseEntity<VehicleDto> findById(@PathVariable UUID id) {
        return ResponseEntity.ok(vehicleService.findById(id));
    }

    @Operation(summary = "Car size list retrieval")
    @ApiResponses(
            value = {
                @ApiResponse(responseCode = "200", description = "Vehicle found"),
                @ApiResponse(responseCode = "404", description = "Vehicle not found"),
                @ApiResponse(responseCode = "500", description = "Internal server error")
            })
    @GetMapping("/size")
    public ResponseEntity<List<CarSizeDto>> getCarSizes() {
        return ResponseEntity.ok(vehicleService.getCarSizes());
    }

    @Operation(summary = "Update car size")
    @ApiResponses(
            value = {
                @ApiResponse(responseCode = "200", description = "Vehicle found"),
                @ApiResponse(responseCode = "404", description = "Vehicle not found"),
                @ApiResponse(responseCode = "400", description = "Invalid request data"),
                @ApiResponse(responseCode = "500", description = "Internal server error")
            })
    @PostMapping("/size/update")
    public ResponseEntity<CarSizeDto> updateCarSize(@RequestBody BasicCarSizeRequest request) {
        return ResponseEntity.ok(vehicleService.updateCarSize(request));
    }

    @Operation(summary = "Create car size")
    @ApiResponses(
            value = {
                @ApiResponse(responseCode = "200", description = "Vehicle found"),
                @ApiResponse(responseCode = "404", description = "Vehicle not found"),
                @ApiResponse(responseCode = "400", description = "Invalid request data"),
                @ApiResponse(responseCode = "500", description = "Internal server error")
            })
    @PostMapping("/size/create")
    public ResponseEntity<CarSizeDto> createCarSize(@RequestBody CarSizeCreateRequest request) {
        return ResponseEntity.ok(vehicleService.createCarSize(request));
    }

    @GetMapping("/services-used")
    public ResponseEntity<List<BasicVehicleServiceUsedSearchDto>> getVehicleServiceUsed() {
        return ResponseEntity.ok(vehicleService.searchVehicleServiceUsage());
    }

    @PostMapping("/services-used/detail")
    public ResponseEntity<BasicCustomerVehicleDetailResponse> getVehicleServiceUsedDetail(
            @RequestBody Map<String, String> request) {
        UUID customerId = UUID.fromString(request.get("customerId"));
        return ResponseEntity.ok(vehicleService.searchVehicleServiceUsageDetail(customerId));
    }

    @Operation(summary = "Check if a license plate already exists")
    @GetMapping(Constant.CHECK_PLATE_ENDPOINT)
    public ResponseEntity<VehiclePlateCheckResponse> checkPlate(@RequestParam String plate) {
        return ResponseEntity.ok(vehicleService.checkPlate(plate));
    }

    @GetMapping("/management")
    @Operation(
            summary = "Danh sách xe đã vào xưởng",
            description = "linked=linked|unlinked|all; tìm theo biển số, hãng, dòng xe, tên/SĐT/Zalo chủ xe")
    public ResponseEntity<com.alphawash.response.VehicleManagementResponse> management(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String linked,
            @RequestParam(required = false) String brandCode,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(vehicleManagementService.list(search, linked, brandCode, page, size));
    }

    @GetMapping("/management/stats")
    @Operation(
            summary = "Hãng / dòng xe vào xưởng nhiều nhất",
            description = "Một lượt = một hoá đơn có xe đó. dateFrom/dateTo dạng yyyy-MM-dd, bỏ trống = toàn bộ")
    public ResponseEntity<com.alphawash.response.VehicleVisitStatsResponse> visitStats(
            @RequestParam(required = false) String dateFrom,
            @RequestParam(required = false) String dateTo,
            @RequestParam(defaultValue = "10") int limit) {
        return ResponseEntity.ok(vehicleManagementService.visitStats(dateFrom, dateTo, limit));
    }

    @PatchMapping("/{vehicleId}/info")
    @Operation(summary = "Sửa thông tin xe (hãng, dòng xe, ảnh, ghi chú) — không đổi biển số")
    public ResponseEntity<VehicleDto> updateInfo(
            @PathVariable UUID vehicleId, @RequestBody com.alphawash.request.VehicleInfoUpdateRequest request) {
        return ResponseEntity.ok(vehicleManagementService.updateInfo(vehicleId, request));
    }

    @PostMapping("/{vehicleId}/assign-customer/{customerId}")
    @Operation(summary = "Gắn xe cho khách, tuỳ chọn gán luôn hoá đơn cũ chưa có khách")
    public ResponseEntity<java.util.Map<String, Integer>> assignCustomer(
            @PathVariable UUID vehicleId,
            @PathVariable UUID customerId,
            @RequestParam(defaultValue = "false") boolean includeOrders) {
        int orders = vehicleManagementService.assignCustomer(vehicleId, customerId, includeOrders);
        return ResponseEntity.ok(java.util.Map.of("ordersAssigned", orders));
    }

    @Operation(summary = "Link an unowned vehicle to a customer")
    @PostMapping(Constant.LINK_CUSTOMER_ENDPOINT)
    public ResponseEntity<VehicleDto> linkCustomer(@PathVariable UUID vehicleId, @PathVariable UUID customerId) {
        return ResponseEntity.ok(vehicleService.linkCustomer(vehicleId, customerId));
    }

    @Operation(summary = "Transfer vehicle ownership to another customer")
    @PostMapping(Constant.TRANSFER_OWNERSHIP_ENDPOINT)
    public ResponseEntity<VehicleDto> transferOwnership(
            @PathVariable UUID vehicleId, @PathVariable UUID newCustomerId) {
        return ResponseEntity.ok(vehicleService.transferOwnership(vehicleId, newCustomerId));
    }
}
