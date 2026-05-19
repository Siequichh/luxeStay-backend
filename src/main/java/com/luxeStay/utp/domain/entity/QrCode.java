package com.luxeStay.utp.domain.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.OffsetDateTime;

/**
 * Código QR único generado tras la confirmación del pago.
 * Usado para check-in rápido en el hotel (HU-005).
 * token es un UUID firmado con el secreto JWT.
 * Expira en el check-out para evitar reutilización.
 */
@Entity
@Table(name = "qr_codes")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class QrCode {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "booking_id", nullable = false, unique = true)
    private Booking booking;

    @Column(name = "token", length = 255, nullable = false, unique = true)
    private String token;

    @Column(name = "qr_image_url", columnDefinition = "text")
    private String qrImageUrl;

    @Column(name = "is_used", nullable = false)
    @Builder.Default
    private boolean used = false;

    @Column(name = "scanned_at")
    private OffsetDateTime scannedAt;

    /** HOTEL_MANAGER o ADMIN que escaneó el QR. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "scanned_by_user_id")
    private User scannedBy;

    @Column(name = "expires_at", nullable = false)
    private OffsetDateTime expiresAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) createdAt = OffsetDateTime.now();
    }
}
