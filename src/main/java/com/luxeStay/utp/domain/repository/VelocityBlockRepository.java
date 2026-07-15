package com.luxeStay.utp.domain.repository;

import com.luxeStay.utp.domain.entity.VelocityBlock;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface VelocityBlockRepository extends JpaRepository<VelocityBlock, Long> {
    List<VelocityBlock> findByRoomIdAndBlockDateOrderByStartTime(Long roomId, LocalDate date);
    List<VelocityBlock> findByRoomIdAndBlockDateBetweenOrderByBlockDateAscStartTimeAsc(
            Long roomId, LocalDate from, LocalDate to);
}
