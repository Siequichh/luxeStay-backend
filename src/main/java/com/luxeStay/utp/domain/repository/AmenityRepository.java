package com.luxeStay.utp.domain.repository;

import com.luxeStay.utp.domain.entity.Amenity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AmenityRepository extends JpaRepository<Amenity, Long> {
    List<Amenity> findAllByIdIn(List<Long> ids);
}
