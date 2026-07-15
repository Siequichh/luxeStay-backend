package com.luxeStay.utp.domain.repository;

import com.luxeStay.utp.domain.entity.RoomType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RoomTypeRepository extends JpaRepository<RoomType, Long> {
    List<RoomType> findByHotelIdAndActiveTrue(Long hotelId);
    List<RoomType> findByHotelId(Long hotelId);
}
