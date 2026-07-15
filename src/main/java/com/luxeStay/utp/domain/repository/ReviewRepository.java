package com.luxeStay.utp.domain.repository;

import com.luxeStay.utp.domain.entity.Review;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ReviewRepository extends JpaRepository<Review, Long> {
    boolean existsByBookingId(Long bookingId);
    Page<Review> findByRoomTypeIdAndPublishedTrue(Long roomTypeId, Pageable pageable);
    Optional<Review> findByBookingIdAndUserId(Long bookingId, Long userId);
}
