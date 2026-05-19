package com.luxeStay.utp.domain.entity;

import com.luxeStay.utp.domain.audit.AuditableEntity;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Precio estacional dinámico aplicado además del precio base del tipo de habitación.
 * price_multiplier: 1.5 = recargo 50%, 0.8 = descuento 20%.
 * Aplicado mediante el patrón Strategy en PricingService.
 */
@Entity
@Table(name = "seasonal_pricing")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
public class SeasonalPricing extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "room_type_id", nullable = false)
    private RoomType roomType;

    @Column(name = "name", length = 100, nullable = false)
    private String name;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    /** Debe ser > start_date — aplicado por restricción CHECK en DB. */
    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;

    /** Factor: 0.1 – 10.0. Validado por restricción CHECK en DB. */
    @Column(name = "price_multiplier", precision = 4, scale = 2, nullable = false)
    private BigDecimal priceMultiplier;

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private boolean active = true;
}
