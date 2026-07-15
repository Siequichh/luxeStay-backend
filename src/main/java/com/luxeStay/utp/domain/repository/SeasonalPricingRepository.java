package com.luxeStay.utp.domain.repository;

import com.luxeStay.utp.domain.entity.SeasonalPricing;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SeasonalPricingRepository extends JpaRepository<SeasonalPricing, Long> {
    List<SeasonalPricing> findByRoomTypeIdOrderByStartDate(Long roomTypeId);
}
