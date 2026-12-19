package com.alphawash.configuration;

import com.alphawash.entity.Vehicle;
import com.alphawash.repository.VehicleRepository;
import com.alphawash.util.LicensePlateUtil;
import java.util.List;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Backfills normalized_license_plate for existing vehicles, reports any duplicate plates found,
 * and only applies the active-vehicle unique index once no active duplicates remain.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class VehiclePlateNormalizationMigration implements CommandLineRunner {

    private static final String LEGACY_UNIQUE_CONSTRAINT_NAME = "uq_vehicle_normalized_license_plate";
    private static final String ACTIVE_UNIQUE_INDEX_NAME = "uq_vehicle_normalized_license_plate_active";

    private final VehicleRepository vehicleRepository;
    private final JdbcTemplate jdbcTemplate;

    @Override
    public void run(String... args) {
        backfillNormalizedPlates();

        List<String> duplicatePlates = vehicleRepository.findDuplicateNormalizedPlates();
        if (duplicatePlates.isEmpty()) {
            ensureActiveUniqueIndex();
        } else {
            logDuplicates(duplicatePlates);
        }
    }

    private void backfillNormalizedPlates() {
        List<Vehicle> toUpdate = vehicleRepository.findAll().stream()
                .filter(vehicle -> vehicle.getLicensePlate() != null)
                .filter(vehicle -> !LicensePlateUtil.normalize(vehicle.getLicensePlate())
                        .equals(vehicle.getNormalizedLicensePlate()))
                .peek(vehicle ->
                        vehicle.setNormalizedLicensePlate(LicensePlateUtil.normalize(vehicle.getLicensePlate())))
                .toList();

        if (!toUpdate.isEmpty()) {
            vehicleRepository.saveAll(toUpdate);
            log.info("Backfilled normalized_license_plate for {} vehicle(s)", toUpdate.size());
        }
    }

    private void logDuplicates(List<String> duplicatePlates) {
        for (String plate : duplicatePlates) {
            List<Vehicle> duplicates = vehicleRepository.findAllByNormalizedLicensePlateAndDeleteFlagFalse(plate);
            String vehicleIds = duplicates.stream()
                    .map(vehicle -> vehicle.getId().toString())
                    .collect(Collectors.joining(", "));
            log.warn("Duplicate vehicle license plate detected [{}]: vehicle ids = [{}]", plate, vehicleIds);
        }
        log.warn(
                "{} duplicate license plate group(s) found; skipping unique constraint on"
                        + " vehicle.normalized_license_plate until duplicates are resolved via"
                        + " /api/admin/duplicate-vehicles/merge",
                duplicatePlates.size());
    }

    private void ensureActiveUniqueIndex() {
        // A regular table constraint also considers soft-deleted vehicles. That makes the
        // duplicate-merge flow fail on restart because archived rows retain their plate.
        jdbcTemplate.execute("ALTER TABLE vehicle DROP CONSTRAINT IF EXISTS " + LEGACY_UNIQUE_CONSTRAINT_NAME);
        jdbcTemplate.execute("CREATE UNIQUE INDEX IF NOT EXISTS " + ACTIVE_UNIQUE_INDEX_NAME
                + " ON vehicle (normalized_license_plate)"
                + " WHERE delete_flag = false AND normalized_license_plate IS NOT NULL");
        log.info(
                "Ensured active-vehicle unique index {} on vehicle.normalized_license_plate", ACTIVE_UNIQUE_INDEX_NAME);
    }
}
