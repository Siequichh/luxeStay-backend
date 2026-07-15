package com.luxeStay.utp.domain.repository;

import com.luxeStay.utp.domain.entity.Room;
import com.luxeStay.utp.domain.enumerate.RoomCategory;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface RoomRepository extends JpaRepository<Room, Long> {

    /**
     * Busca habitaciones activas, del hotel correcto, que no tengan reservas CONFIRMED o PENDING
     * que se solapen con [checkIn, checkOut).
     * Filtros opcionales: category, maxPrice, velocityOnly.
     *
     * HU-003: búsqueda central de disponibilidad.
     */
    @Query("""
            SELECT r FROM Room r
            JOIN r.roomType rt
            JOIN r.hotel h
            JOIN h.ubigeo u
            WHERE r.active       = true
              AND rt.active      = true
              AND h.active       = true
              AND rt.maxGuests   >= :guests
              AND (:category     IS NULL OR rt.category = :category)
              AND (:maxPrice     IS NULL OR rt.basePriceNight <= :maxPrice)
              AND (:velocityOnly = false  OR rt.allowsVelocity = true)
              AND (:location = ''
                    OR LOWER(u.districtName)   LIKE LOWER(CONCAT('%', :location, '%'))
                    OR LOWER(u.provinceName)   LIKE LOWER(CONCAT('%', :location, '%'))
                    OR LOWER(u.departmentName) LIKE LOWER(CONCAT('%', :location, '%')))
              AND NOT EXISTS (
                    SELECT 1 FROM Booking b
                    WHERE b.room = r
                      AND b.status IN ('CONFIRMED', 'PENDING')
                      AND b.checkInDate  < :checkOut
                      AND b.checkOutDate > :checkIn
              )
            ORDER BY rt.basePriceNight ASC
            """)
    List<Room> findAvailableRooms(
            @Param("checkIn")      LocalDate checkIn,
            @Param("checkOut")     LocalDate checkOut,
            @Param("guests")       int guests,
            @Param("category")     RoomCategory category,
            @Param("maxPrice")     BigDecimal maxPrice,
            @Param("velocityOnly") boolean velocityOnly,
            @Param("location")     String location
    );

    List<Room> findByHotelIdAndActiveTrue(Long hotelId);

    @Query("""
            SELECT r FROM Room r
            JOIN r.roomType rt
            JOIN r.hotel h
            WHERE rt.category = :category
              AND r.id        != :excludeId
              AND r.active    = true
              AND rt.active   = true
              AND h.active    = true
            ORDER BY rt.basePriceNight ASC
            """)
    List<Room> findSimilar(
            @Param("category")  RoomCategory category,
            @Param("excludeId") Long excludeId,
            Pageable pageable);
}
