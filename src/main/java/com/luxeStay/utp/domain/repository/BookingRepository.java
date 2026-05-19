package com.luxeStay.utp.domain.repository;

import com.luxeStay.utp.domain.entity.Booking;
import com.luxeStay.utp.domain.entity.User;
import com.luxeStay.utp.domain.enumerate.BookingStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    Optional<Booking> findByReferenceCode(String referenceCode);

    Page<Booking> findByUserOrderByCreatedAtDesc(User user, Pageable pageable);

    Page<Booking> findAllByOrderByCreatedAtDesc(Pageable pageable);

    List<Booking> findByUserAndStatus(User user, BookingStatus status);

    /** Comprueba si una habitación ya está reservada (CONFIRMED o PENDING) para el rango dado. */
    @Query("""
            SELECT COUNT(b) > 0 FROM Booking b
            WHERE b.room.id = :roomId
              AND b.status IN ('CONFIRMED', 'PENDING')
              AND b.checkInDate  < :checkOut
              AND b.checkOutDate > :checkIn
            """)
    boolean existsConflict(@Param("roomId") Long roomId,
                           @Param("checkIn") LocalDate checkIn,
                           @Param("checkOut") LocalDate checkOut);
}
