package com.alphawash.repository;

import com.alphawash.entity.Vehicle;
import com.alphawash.util.LicensePlateUtil;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface VehicleRepository extends JpaRepository<Vehicle, UUID> {
    Optional<Vehicle> findById(UUID id);

    List<Vehicle> findByCustomerId(UUID customerId);

    List<Vehicle> findByCustomerIdAndDeleteFlagFalse(UUID customerId);

    List<Vehicle> findByCustomerIdInAndDeleteFlagFalse(List<UUID> customerIds);

    List<Vehicle> findAllByLicensePlateAndDeleteFlagFalse(String licensePlate);

    List<Vehicle> findAllByNormalizedLicensePlateAndDeleteFlagFalse(String normalizedLicensePlate);

    /**
     * Xe đang dùng (chưa xoá) theo biển số chuẩn hoá. Dữ liệu cũ có thể còn nhiều bản ghi trùng
     * biển số (khác hoa/thường, dấu cách); khi đó chọn xe đã có chủ, rồi xe tạo sớm nhất,
     * thay vì ném lỗi "Query did not return a unique result".
     */
    default Optional<Vehicle> findByNormalizedLicensePlateAndDeleteFlagFalse(String normalizedLicensePlate) {
        if (normalizedLicensePlate == null || normalizedLicensePlate.isBlank()) {
            return Optional.empty();
        }
        return pickPreferred(findAllByNormalizedLicensePlateAndDeleteFlagFalse(normalizedLicensePlate));
    }

    /**
     * Xe đang dùng theo biển số nhập vào: khớp đúng chuỗi trước, sau đó khớp theo biển số chuẩn hoá.
     * Bỏ qua xe đã xoá mềm.
     */
    default Optional<Vehicle> findActiveByLicensePlate(String licensePlate) {
        if (licensePlate == null || licensePlate.isBlank()) {
            return Optional.empty();
        }
        Optional<Vehicle> exact = pickPreferred(findAllByLicensePlateAndDeleteFlagFalse(licensePlate));
        if (exact.isPresent()) {
            return exact;
        }
        return findByNormalizedLicensePlateAndDeleteFlagFalse(LicensePlateUtil.normalize(licensePlate));
    }

    private static Optional<Vehicle> pickPreferred(List<Vehicle> vehicles) {
        return vehicles.stream()
                .min(Comparator.comparing((Vehicle v) -> v.getCustomer() == null)
                        .thenComparing(Vehicle::getCreatedAt, Comparator.nullsLast(Comparator.<LocalDateTime>naturalOrder())));
    }

    @Query(
            value =
                    """
            select normalized_license_plate
            from vehicle
            where delete_flag = false and normalized_license_plate is not null
            group by normalized_license_plate
            having count(*) > 1""",
            nativeQuery = true)
    List<String> findDuplicateNormalizedPlates();

    @Query(
            value =
                    """
            select
                b.code as brand_code,
                m.code as model_code,
                b.brand_name,
                m.model_name,
                m.size,
                m.note
            from model m
            join brands b on m.brand_code = b.code""",
            nativeQuery = true)
    List<Object[]> findCar();

    @Query(value = "select * from get_customer_vehicle_services_used()", nativeQuery = true)
    List<Object[]> getVehicleServiceUsed();

    @Query(value = "select * from get_customer_vehicle_services_used()", nativeQuery = true)
    List<Object[]> searchVehicleServiceUsage();

    @Query(value = "select * from get_customer_vehicle_services_used_detail(:p_license_plate)", nativeQuery = true)
    List<Object[]> searchVehicleServiceUsageDetail(@Param("p_license_plate") String licensePlate);
}
