package com.alphawash.appointment.repository;

import com.alphawash.appointment.entity.AiAppointment;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AiAppointmentRepository extends JpaRepository<AiAppointment, UUID> {
    Optional<AiAppointment> findByIdempotencyKey(String idempotencyKey);

    List<AiAppointment> findAllByOrderByCreatedAtDesc();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from AiAppointment a where a.id = :id")
    Optional<AiAppointment> findByIdForUpdate(@Param("id") UUID id);

    @Query(value = "select pg_advisory_xact_lock(hashtext(:key))", nativeQuery = true)
    void lockIdempotencyKey(@Param("key") String key);
}
