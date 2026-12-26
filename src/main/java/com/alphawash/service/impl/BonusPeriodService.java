package com.alphawash.service.impl;

import com.alphawash.entity.BonusPeriod;
import com.alphawash.exception.BusinessException;
import com.alphawash.repository.BonusPeriodRepository;
import com.alphawash.request.BonusPeriodRequest;
import com.alphawash.response.BonusPeriodResponse;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class BonusPeriodService {

    private static final int MAX_DATA_LENGTH = 200_000;

    private final BonusPeriodRepository repository;
    private final ObjectMapper objectMapper;

    public BonusPeriodResponse get(String month) {
        requireMonth(month);
        return repository.findById(month).map(this::toResponse).orElseGet(() -> {
            JsonNode previousMembers = repository
                    .findFirstByMonthLessThanOrderByMonthDesc(month)
                    .map(previous -> read(previous.getData()).get("members"))
                    .orElse(null);
            return new BonusPeriodResponse(month, null, null, null, previousMembers);
        });
    }

    /** Chỉ ghi khi phiên bản trùng với bản đang lưu, để hai người cùng sửa không đè lên nhau. */
    public BonusPeriodResponse save(String month, BonusPeriodRequest request) {
        requireMonth(month);
        if (request.data() == null || !request.data().isObject()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Thiếu nội dung bảng chia thưởng");
        }
        String data = request.data().toString();
        if (data.length() > MAX_DATA_LENGTH) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Bảng chia thưởng quá lớn");
        }
        BonusPeriod period = repository.findById(month).orElse(null);
        if (!Objects.equals(period == null ? null : period.getExclusiveKey(), request.version())) {
            throw conflict();
        }
        if (period == null) {
            period = BonusPeriod.builder().month(month).build();
        } else if (data.equals(period.getData())) {
            return toResponse(period);
        }
        period.setData(data);
        try {
            return toResponse(repository.saveAndFlush(period));
        } catch (OptimisticLockingFailureException | DataIntegrityViolationException e) {
            throw conflict();
        }
    }

    private BonusPeriodResponse toResponse(BonusPeriod period) {
        LocalDateTime savedAt = period.getUpdatedAt() != null ? period.getUpdatedAt() : period.getCreatedAt();
        return new BonusPeriodResponse(
                period.getMonth(),
                read(period.getData()),
                period.getExclusiveKey(),
                savedAt.atZone(ZoneId.systemDefault()).toInstant(),
                null);
    }

    private JsonNode read(String data) {
        try {
            return objectMapper.readTree(data);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Nội dung bảng chia thưởng đã lưu không đọc được", e);
        }
    }

    private static void requireMonth(String month) {
        if (month == null || !month.matches("\\d{4}-(0[1-9]|1[0-2])")) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Kỳ thưởng phải có dạng yyyy-MM");
        }
    }

    private static BusinessException conflict() {
        return new BusinessException(
                HttpStatus.CONFLICT, "Kỳ này vừa được lưu ở nơi khác. Tải lại trang để xem bản mới nhất.");
    }
}
