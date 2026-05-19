package com.luxeStay.utp.domain.entity;

import com.luxeStay.utp.domain.audit.AuditableEntity;
import com.luxeStay.utp.domain.enumerate.VelocityStatus;
import com.luxeStay.utp.infrastructure.util.converter.VelocityStatusConverter;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Bloque de tiempo de 4 horas de Luxe Velocity para una habitación y fecha específica.
 * La cuadrícula de disponibilidad (Wireframe 5) se construye a partir de estas filas.
 * booking_id = NULL  → el bloque está libre.
 * booking_id != NULL → el bloque está vinculado a una reserva HORARIA activa.
 */
@Entity
@Table(name = "velocity_blocks")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
public class VelocityBlock extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "room_id", nullable = false)
    private Room room;

    /** NULL cuando el bloque está libre. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "booking_id")
    private Booking booking;

    @Column(name = "block_date", nullable = false)
    private LocalDate blockDate;

    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;

    /** Debe ser > start_time — restricción CHECK en DB. */
    @Column(name = "end_time", nullable = false)
    private LocalTime endTime;

    @Convert(converter = VelocityStatusConverter.class)
    @Column(name = "status", nullable = false, length = 2)
    @Builder.Default
    private VelocityStatus status = VelocityStatus.AVAILABLE;

    @Column(name = "price_block", precision = 10, scale = 2, nullable = false)
    private BigDecimal priceBlock;
}
