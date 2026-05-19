package com.luxeStay.utp.domain.repository;

import com.luxeStay.utp.domain.entity.PasswordResetToken;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, Long> {

    Optional<PasswordResetToken> findByTokenAndUsedFalseAndExpiresAtAfter(
            String token, OffsetDateTime now);

    void deleteByExpiresAtBefore(OffsetDateTime now);
}
