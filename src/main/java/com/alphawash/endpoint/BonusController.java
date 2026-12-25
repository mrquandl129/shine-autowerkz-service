package com.alphawash.endpoint;

import static com.alphawash.constant.Constant.API_BONUS;

import com.alphawash.request.BonusPeriodRequest;
import com.alphawash.response.ApiResponse;
import com.alphawash.response.BonusPeriodResponse;
import com.alphawash.response.BonusServicesResponse;
import com.alphawash.service.impl.BonusPeriodService;
import com.alphawash.service.impl.BonusService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(API_BONUS)
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Bonus", description = "Thống kê dịch vụ lớn để chia thưởng")
public class BonusController {

    private final BonusService bonusService;
    private final BonusPeriodService bonusPeriodService;

    @GetMapping("/large-services")
    @Operation(summary = "Xe làm dịch vụ lớn trong kỳ", description = "Xe có tổng dịch vụ từ minPrice, ngày yyyy-MM-dd")
    public ResponseEntity<ApiResponse<BonusServicesResponse>> getLargeServices(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFrom,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateTo,
            @RequestParam(defaultValue = "790000") BigDecimal minPrice) {
        return ResponseEntity.ok(ApiResponse.success(bonusService.getLargeServices(dateFrom, dateTo, minPrice)));
    }

    @GetMapping("/periods/{month}")
    @Operation(summary = "Bảng chia thưởng đã lưu của kỳ yyyy-MM")
    public ResponseEntity<ApiResponse<BonusPeriodResponse>> getPeriod(@PathVariable String month) {
        return ResponseEntity.ok(ApiResponse.success(bonusPeriodService.get(month)));
    }

    @PutMapping("/periods/{month}")
    @Operation(summary = "Lưu bảng chia thưởng của kỳ yyyy-MM")
    public ResponseEntity<ApiResponse<BonusPeriodResponse>> savePeriod(
            @PathVariable String month, @RequestBody BonusPeriodRequest request) {
        return ResponseEntity.ok(ApiResponse.success(bonusPeriodService.save(month, request)));
    }
}
