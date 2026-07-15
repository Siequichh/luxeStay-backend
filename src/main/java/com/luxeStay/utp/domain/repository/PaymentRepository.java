package com.luxeStay.utp.domain.repository;

import com.luxeStay.utp.domain.entity.Payment;
import com.luxeStay.utp.domain.enumerate.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    boolean existsByBookingIdAndStatus(Long bookingId, PaymentStatus status);
}
