package com.alphawash.repository;

import com.alphawash.entity.BonusPeriod;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BonusPeriodRepository extends JpaRepository<BonusPeriod, String> {

    Optional<BonusPeriod> findFirstByMonthLessThanOrderByMonthDesc(String month);
}
