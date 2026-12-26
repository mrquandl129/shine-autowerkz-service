package com.alphawash.service.impl;

import com.alphawash.exception.BusinessException;
import com.alphawash.repository.BonusRepository;
import com.alphawash.response.BonusServicesResponse;
import jakarta.persistence.Tuple;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class BonusService {

    private final BonusRepository bonusRepository;

    @Transactional(readOnly = true)
    public BonusServicesResponse getLargeServices(LocalDate from, LocalDate to, BigDecimal minPrice) {
        if (from.isAfter(to)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Ngày bắt đầu không được lớn hơn ngày kết thúc");
        }
        if (minPrice.signum() < 0) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "Mức giá tối thiểu không được âm");
        }
        var cars = bonusRepository.findLargeServiceCars(from, to, minPrice).stream()
                .map(BonusService::toCar)
                .toList();
        return new BonusServicesResponse(from, to, minPrice, cars);
    }

    private static BonusServicesResponse.Car toCar(Tuple t) {
        return new BonusServicesResponse.Car(
                text(t.get("car_code")),
                UUID.fromString(text(t.get("order_id"))),
                text(t.get("order_code")),
                LocalDate.parse(text(t.get("order_date"))),
                text(t.get("payment_status")),
                text(t.get("customer_name")),
                text(t.get("license_plate")),
                text(t.get("vehicle_name")),
                text(t.get("service_names")),
                text(t.get("employee_id")),
                carPrice(
                        decimal(t.get("car_subtotal")),
                        decimal(t.get("order_subtotal")),
                        decimal(t.get("order_total"))));
    }

    /** Hoá đơn nhiều xe: chia tổng tiền hoá đơn (đã giảm giá, gồm VAT) cho từng xe theo tỉ lệ tạm tính. */
    static BigDecimal carPrice(BigDecimal carSubtotal, BigDecimal orderSubtotal, BigDecimal orderTotal) {
        if (orderSubtotal.signum() <= 0) {
            return BigDecimal.ZERO;
        }
        return carSubtotal.multiply(orderTotal).divide(orderSubtotal, 0, RoundingMode.HALF_UP);
    }

    private static BigDecimal decimal(Object value) {
        return value == null ? BigDecimal.ZERO : new BigDecimal(value.toString());
    }

    private static String text(Object value) {
        return value == null ? null : value.toString();
    }
}
