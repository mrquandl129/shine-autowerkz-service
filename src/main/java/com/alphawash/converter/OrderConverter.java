package com.alphawash.converter;

import com.alphawash.dto.*;
import com.alphawash.entity.Employee;
import com.alphawash.entity.OrderProductDtl;
import com.alphawash.entity.ServiceItem;
import com.alphawash.repository.EmployeeRepository;
import com.alphawash.repository.OrderProductDtlRepository;
import com.alphawash.repository.ServiceItemRepository;
import java.math.BigDecimal;
import java.sql.Time;
import java.sql.Timestamp;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class OrderConverter {

    private final OrderProductDtlRepository orderProductDtlRepository;
    private final ServiceItemRepository serviceItemRepository;

    public List<OrderFullDto> mapToOrderFullDto(List<Object[]> rows, EmployeeRepository employeeRepository) {
        Map<UUID, OrderFullDto> orderMap = new LinkedHashMap<>();
        Set<Long> allEmployeeIds = new HashSet<>();

        // Bước 1: gom tất cả employee ID
        for (Object[] row : rows) {
            String empStr = (String) row[19]; // chú ý index, tùy query
            if (empStr != null && !empStr.isBlank()) {
                for (String idStr : empStr.split(",")) {
                    try {
                        allEmployeeIds.add(Long.parseLong(idStr.trim()));
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
        }

        // Bước 2: lấy map nhân viên
        Map<Long, Employee> employeeMap = employeeRepository.findAllById(allEmployeeIds).stream()
                .collect(Collectors.toMap(Employee::getId, Function.identity()));

        Set<UUID> itemIds = new HashSet<>();
        for (Object[] row : rows) {
            String code = row.length > 42 ? (String) row[42] : null;
            if (code != null && code.startsWith("SI_")) {
                try {
                    itemIds.add(UUID.fromString(code.substring(3)));
                } catch (IllegalArgumentException ignored) {
                    // A historical malformed code can still be displayed by its stored key.
                }
            }
        }
        Map<UUID, ServiceItem> itemMap = itemIds.isEmpty() ? Map.of()
                : serviceItemRepository.findAllById(itemIds).stream()
                        .collect(Collectors.toMap(ServiceItem::getId, Function.identity()));

        for (Object[] row : rows) {
            int i = 0;
            UUID orderId = (UUID) row[i++];
            String orderCode = (String) row[i++];
            Timestamp date = (Timestamp) row[i++];
            Time checkIn = (Time) row[i++];
            Time checkOut = (Time) row[i++];
            String paymentStatus = (String) row[i++];
            String paymentType = (String) row[i++];
            BigDecimal tip = (BigDecimal) row[i++];
            BigDecimal vat = (BigDecimal) row[i++];
            BigDecimal discount = (BigDecimal) row[i++];
            BigDecimal totalPrice = (BigDecimal) row[i++];
            String orderNote = (String) row[i++];
            Boolean deleteFlag = (Boolean) row[i++];

            UUID customerId = (UUID) row[i++];
            String customerName = (String) row[i++];
            String customerPhone = (String) row[i++];

            String detailCode = (String) row[i++];
            String status = (String) row[i++];
            String detailNote = (String) row[i++];
            String employeeStr = (String) row[i++];

            UUID vehicleId = (UUID) row[i++];
            String licensePlate = (String) row[i++];
            String imageUrl = (String) row[i++];
            Long brandId = row[i] != null ? ((Number) row[i]).longValue() : null;
            i++;
            String brandName = (String) row[i++];
            String brandCode = (String) row[i++];
            Long modelId = row[i] != null ? ((Number) row[i]).longValue() : null;
            i++;
            String modelName = (String) row[i++];
            String modelCode = (String) row[i++];
            String size = (String) row[i++];

            Long serviceId = row[i] != null ? ((Number) row[i]).longValue() : null;
            i++;
            String serviceCode = (String) row[i++];
            String serviceName = (String) row[i++];
            String serviceTypeCode = (String) row[i++];

            // Các cột mới từ order_service_dtl
            BigDecimal adjustedPrice = (BigDecimal) row[i++];
            Boolean adjustedPriceFlag = (Boolean) row[i++];
            String adjustedPriceReason = (String) row[i++];
            Integer quantity = row[i] != null ? ((Number) row[i]).intValue() : 1;
            i++;

            Long scId = row[i] != null ? ((Number) row[i]).longValue() : null;
            i++;
            String scCode = (String) row[i++];
            BigDecimal scPrice = (BigDecimal) row[i++];
            String scSize = (String) row[i++];
            String storedServiceCode = row.length > 42 ? (String) row[42] : null;

            // === ORDER ===
            OrderFullDto order = orderMap.computeIfAbsent(orderId, id -> {
                OrderFullDto dto = new OrderFullDto();
                dto.setId(id);
                dto.setCode(orderCode);
                dto.setDate(date);
                dto.setCheckIn(checkIn);
                dto.setCheckOut(checkOut);
                dto.setPaymentStatus(paymentStatus);
                dto.setPaymentType(paymentType);
                dto.setTip(tip);
                dto.setVat(vat);
                dto.setDiscount(discount);
                dto.setTotalPrice(totalPrice);
                dto.setNote(orderNote);
                dto.setDeleteFlag(deleteFlag);
                OrderFullDto.CustomerDTO c = new OrderFullDto.CustomerDTO();
                c.setId(customerId);
                c.setName(customerName);
                c.setPhone(customerPhone);
                dto.setCustomer(c);
                dto.setOrderDetails(new ArrayList<>());
                return dto;
            });

            // === ORDER DETAIL ===
            OrderFullDto.OrderDetailDTO detail = order.getOrderDetails().stream()
                    .filter(d -> d.getCode().equals(detailCode))
                    .findFirst()
                    .orElseGet(() -> {
                        OrderFullDto.OrderDetailDTO d = new OrderFullDto.OrderDetailDTO();
                        d.setCode(detailCode);
                        d.setStatus(status);
                        d.setNote(detailNote);

                        OrderFullDto.VehicleDTO vehicle = new OrderFullDto.VehicleDTO();
                        vehicle.setId(vehicleId);
                        vehicle.setLicensePlate(licensePlate);
                        vehicle.setImageUrl(imageUrl);
                        vehicle.setBrandId(brandId);
                        vehicle.setBrandCode(brandCode);
                        vehicle.setBrandName(brandName);
                        vehicle.setModelId(modelId);
                        vehicle.setModelCode(modelCode);
                        vehicle.setModelName(modelName);
                        vehicle.setSize(size);
                        d.setVehicle(vehicle);

                        d.setEmployees(new ArrayList<>());
                        d.setService(new ArrayList<>());
                        d.setProducts(new ArrayList<>());
                        order.getOrderDetails().add(d);
                        return d;
                    });

            // === EMPLOYEES ===
            if (employeeStr != null && !employeeStr.isBlank()) {
                for (String empIdStr : employeeStr.split(",")) {
                    try {
                        Long empId = Long.parseLong(empIdStr.trim());
                        if (detail.getEmployees().stream()
                                .noneMatch(e -> e.getId().equals(empId))) {
                            Employee emp = employeeMap.get(empId);
                            if (emp != null) {
                                OrderFullDto.EmployeeDTO dto = new OrderFullDto.EmployeeDTO();
                                dto.setId(emp.getId());
                                dto.setName(emp.getName());
                                detail.getEmployees().add(dto);
                            }
                        }
                    } catch (NumberFormatException ignored) {
                    }
                }
            }

            // === SERVICE (may be null from LEFT JOIN) ===
            if (serviceId != null) {
                OrderFullDto.ServiceDTO service = new OrderFullDto.ServiceDTO();
                service.setId(serviceId);
                service.setServiceCode(serviceCode);
                service.setServiceName(serviceName);
                service.setServiceTypeCode(serviceTypeCode);
                service.setAdjustedPrice(adjustedPrice);
                service.setAdjustedPriceFlag(adjustedPriceFlag);
                service.setAdjustedPriceReason(adjustedPriceReason);
                service.setQuantity(quantity);

                OrderFullDto.ServiceCatalogDTO sc = new OrderFullDto.ServiceCatalogDTO();
                sc.setId(scId);
                sc.setCode(scCode);
                sc.setListedPrice(scPrice);
                sc.setSize(scSize);
                service.setServiceCatalog(sc);

                detail.getService().add(service);
            } else if (storedServiceCode != null && storedServiceCode.startsWith("SI_")) {
                ServiceItem item = null;
                String itemId = storedServiceCode.substring(3);
                try {
                    item = itemMap.get(UUID.fromString(itemId));
                } catch (IllegalArgumentException ignored) {
                    // Preserve the invoice even if historical catalog metadata is unavailable.
                }
                OrderFullDto.ServiceDTO service = new OrderFullDto.ServiceDTO();
                service.setId(-1L);
                service.setServiceCode(itemId);
                service.setServiceName(item != null ? item.getName() : storedServiceCode);
                service.setServiceTypeCode(item != null ? item.getCategoryCode() : null);
                service.setAdjustedPrice(adjustedPrice);
                service.setAdjustedPriceFlag(adjustedPriceFlag);
                service.setAdjustedPriceReason(adjustedPriceReason);
                service.setQuantity(quantity);

                OrderFullDto.ServiceCatalogDTO catalog = new OrderFullDto.ServiceCatalogDTO();
                catalog.setCode(storedServiceCode);
                catalog.setListedPrice(adjustedPrice);
                catalog.setSize(size);
                service.setServiceCatalog(catalog);
                detail.getService().add(service);
            }
        }

        // === PRODUCTS — load separately to avoid cartesian product ===
        for (OrderFullDto dto : orderMap.values()) {
            for (OrderFullDto.OrderDetailDTO detail : dto.getOrderDetails()) {
                List<OrderProductDtl> productItems =
                        orderProductDtlRepository.findByOrderDetail_CodeAndDeleteFlagFalse(detail.getCode());
                List<OrderFullDto.ProductItemDTO> productDtos = new ArrayList<>();
                for (OrderProductDtl opd : productItems) {
                    OrderFullDto.ProductItemDTO p = new OrderFullDto.ProductItemDTO();
                    p.setId(opd.getId());
                    p.setProductCode(opd.getProduct() != null ? opd.getProduct().getCode() : null);
                    p.setProductName(opd.getProduct() != null ? opd.getProduct().getProductName() : null);
                    p.setUnitPrice(opd.getUnitPrice());
                    p.setQuantity(opd.getQuantity());
                    p.setAdjustedPrice(opd.getAdjustedPrice());
                    p.setAdjustedPriceFlag(opd.getAdjustedPriceFlag());
                    p.setAdjustedPriceReason(opd.getAdjustedPriceReason());
                    p.setDiscount(opd.getDiscount());
                    p.setNote(opd.getNote());
                    p.setCurrentStock(
                            opd.getProduct() != null ? opd.getProduct().getCurrentStock() : null);
                    p.setUnit(opd.getProduct() != null ? opd.getProduct().getUnit() : null);
                    productDtos.add(p);
                }
                detail.setProducts(productDtos);
            }
        }

        return new ArrayList<>(orderMap.values());
    }
}
