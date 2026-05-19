package com.luxeStay.utp.domain.repository;

import com.luxeStay.utp.domain.entity.Hotel;
import com.luxeStay.utp.domain.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface HotelRepository extends JpaRepository<Hotel, Long> {

    List<Hotel> findByActiveTrue();

    /** Hoteles gestionados por un HOTEL_MANAGER concreto. */
    List<Hotel> findByManager(User manager);

    /** Hoteles activos en un distrito concreto (ubigeo). */
    List<Hotel> findByUbigeo_IdAndActiveTrue(Long ubigeoId);
}
