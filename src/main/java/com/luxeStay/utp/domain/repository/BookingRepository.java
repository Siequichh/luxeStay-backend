package com.luxeStay.utp.domain.repository;

import com.luxeStay.utp.domain.entity.Booking;
import com.luxeStay.utp.domain.entity.User;
import com.luxeStay.utp.domain.enumerate.BookingStatus;
import com.luxeStay.utp.domain.enumerate.BookingType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    Optional<Booking> findByReferenceCode(String referenceCode);

    Page<Booking> findByUserOrderByCreatedAtDesc(User user, Pageable pageable);

    Page<Booking> findAllByOrderByCreatedAtDesc(Pageable pageable);

    List<Booking> findByUserAndStatus(User user, BookingStatus status);

    List<Booking> findByStatus(BookingStatus status);

    /** Reservas de un conjunto de hoteles — para vista del HOTEL_MANAGER. */
    Page<Booking> findByRoom_Hotel_IdInOrderByCreatedAtDesc(List<Long> hotelIds, Pageable pageable);

    /**
     * Comprueba si una habitación ya está reservada (CONFIRMED o PENDING) para el rango dado.
     * Para dos reservas HOURLY (Luxe Velocity) del mismo día, compara por bloque horario en vez
     * de por fecha — de lo contrario checkInDate==checkOutDate hace que la comparación de fechas
     * nunca detecte conflicto entre bloques distintos del mismo día.
     */
    @Query("""
            SELECT COUNT(b) > 0 FROM Booking b
            WHERE b.room.id = :roomId
              AND b.status IN ('CONFIRMED', 'PENDING')
              AND (
                    (
                      NOT (b.bookingType = :hourly AND :bookingType = :hourly AND b.checkInDate = :checkIn)
                      AND b.checkInDate  < :checkOut
                      AND b.checkOutDate > :checkIn
                    )
                    OR
                    (
                      b.bookingType = :hourly
                      AND :bookingType = :hourly
                      AND b.checkInDate = :checkIn
                      AND b.checkInTime  < :checkOutTime
                      AND b.checkOutTime > :checkInTime
                    )
              )
            """)
    boolean existsConflict(@Param("roomId") Long roomId,
                           @Param("checkIn") LocalDate checkIn,
                           @Param("checkOut") LocalDate checkOut,
                           @Param("bookingType") BookingType bookingType,
                           @Param("checkInTime") LocalTime checkInTime,
                           @Param("checkOutTime") LocalTime checkOutTime,
                           @Param("hourly") BookingType hourly);
}
