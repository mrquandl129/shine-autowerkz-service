package com.alphawash.service.impl;

import com.alphawash.dto.FavoriteServiceRevenueDto;
import com.alphawash.dto.RevenueDto;
import com.alphawash.repository.RevenueRepository;
import com.alphawash.service.RevenueService;
import com.alphawash.util.DateTimeUtils;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class RevenueServiceImpl implements RevenueService {

    private final RevenueRepository revenueRepository;

    @Override
    public List<RevenueDto> getRevenue(String startDate, String endDate, String orderStatus) {
        LocalDate convertedStartDate = parseDate(startDate, "Ngày bắt đầu");
        LocalDate convertedEndDate = parseDate(endDate, "Ngày kết thúc");
        validateRange(convertedStartDate, convertedEndDate);
        return revenueRepository.getRevenue(convertedStartDate, convertedEndDate, orderStatus);
    }

    @Override
    public List<FavoriteServiceRevenueDto> getFavoriteServiceRevenue(String startDate, String endDate) {
        LocalDate convertedStartDate = parseDate(startDate, "Ngày bắt đầu");
        LocalDate convertedEndDate = parseDate(endDate, "Ngày kết thúc");
        validateRange(convertedStartDate, convertedEndDate);
        return revenueRepository.getFavoriteServiceRevenue(convertedStartDate, convertedEndDate);
    }

    private LocalDate parseDate(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new com.alphawash.exception.BusinessException(
                    HttpStatus.BAD_REQUEST, fieldName + " không được để trống");
        }
        try {
            return DateTimeUtils.convertToLocalDate(value);
        } catch (DateTimeParseException ex) {
            throw new com.alphawash.exception.BusinessException(
                    HttpStatus.BAD_REQUEST, fieldName + " phải có định dạng yyyyMMdd");
        }
    }

    private void validateRange(LocalDate startDate, LocalDate endDate) {
        if (startDate.isAfter(endDate)) {
            throw new com.alphawash.exception.BusinessException(
                    HttpStatus.BAD_REQUEST, "Ngày bắt đầu không được lớn hơn ngày kết thúc");
        }
    }
}
