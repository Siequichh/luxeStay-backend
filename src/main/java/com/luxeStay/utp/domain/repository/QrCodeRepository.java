package com.luxeStay.utp.domain.repository;

import com.luxeStay.utp.domain.entity.QrCode;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface QrCodeRepository extends JpaRepository<QrCode, Long> {
    Optional<QrCode> findByBookingId(Long bookingId);
    Optional<QrCode> findByToken(String token);
}
