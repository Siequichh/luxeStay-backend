package com.luxeStay.utp.domain.entity;

import com.luxeStay.utp.domain.audit.AuditableEntity;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.time.LocalDate;

/**
 * Pre-cache de disponibilidad diaria por habitación.
 * Evita JOINs costosos en cada búsqueda de disponibilidad (HU-003).
 */
@Entity
@Table(name = "room_availability")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
public class RoomAvailability extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "room_id", nullable = false)
    private Room room;

    @Column(name = "available_date", nullable = false)
    private LocalDate availableDate;

    @Column(name = "is_available", nullable = false)
    @Builder.Default
    private boolean available = true;

    /** La reserva que bloquea esta fecha. NULL cuando está disponible. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "booking_id")
    private Booking booking;

    @Column(name = "blocked_reason", length = 200)
    private String blockedReason;
}
