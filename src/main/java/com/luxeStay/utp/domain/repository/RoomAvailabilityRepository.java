package com.luxeStay.utp.domain.repository;

import com.luxeStay.utp.domain.entity.RoomAvailability;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface RoomAvailabilityRepository extends JpaRepository<RoomAvailability, Long> {
    List<RoomAvailability> findByRoomIdAndAvailableDateBetweenOrderByAvailableDate(
            Long roomId, LocalDate from, LocalDate to);
    Optional<RoomAvailability> findByRoomIdAndAvailableDate(Long roomId, LocalDate date);
}
