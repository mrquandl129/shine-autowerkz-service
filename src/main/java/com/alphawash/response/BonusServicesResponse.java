package com.alphawash.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Các xe làm dịch vụ lớn trong kỳ, làm căn cứ tính hoa hồng tư vấn và quỹ kỹ thuật. */
public record BonusServicesResponse(LocalDate dateFrom, LocalDate dateTo, BigDecimal minPrice, List<Car> cars) {

    /**
     * @param serviceNames tên các dịch vụ của xe, nối bằng " + "
     * @param employeeIds nhân viên ghi trên hoá đơn, cách nhau bằng dấu phẩy
     * @param price giá bán: phần của xe trong tổng tiền hoá đơn (sau giảm giá, gồm sản phẩm và VAT nếu có)
     */
    public record Car(
            String code,
            UUID orderId,
            String orderCode,
            LocalDate date,
            String paymentStatus,
            String customerName,
            String licensePlate,
            String vehicleName,
            String serviceNames,
            String employeeIds,
            BigDecimal price) {}
}
