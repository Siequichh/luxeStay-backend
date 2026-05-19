package com.luxeStay.utp.domain.entity;

import com.luxeStay.utp.domain.audit.AuditableEntity;
import com.luxeStay.utp.domain.enumerate.RoomCategory;
import com.luxeStay.utp.infrastructure.util.converter.RoomCategoryConverter;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Catálogo de tipos de habitación (p.ej. "Individual con baño privado", "Matrimonial").
 * Define precios, capacidad y si Luxe Velocity (reserva por horas) está habilitado.
 * Las habitaciones físicas (entidad Room) referencian un RoomType.
 */
@Entity
@Table(name = "room_types")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
public class RoomType extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "hotel_id", nullable = false)
    private Hotel hotel;

    @Column(name = "name", length = 100, nullable = false)
    private String name;

    @Convert(converter = RoomCategoryConverter.class)
    @Column(name = "category", nullable = false, length = 2)
    private RoomCategory category;

    @Column(name = "description", columnDefinition = "text", nullable = false)
    private String description;

    @Column(name = "max_guests", nullable = false)
    private Short maxGuests;

    @Column(name = "area_sqm", precision = 6, scale = 2, nullable = false)
    private BigDecimal areaSqm;

    /** Precio por noche en PEN (soles). */
    @Column(name = "base_price_night", precision = 10, scale = 2, nullable = false)
    private BigDecimal basePriceNight;

    /** Precio por bloque de 4 horas (Luxe Velocity). NULL si allows_velocity = false. */
    @Column(name = "base_price_hour", precision = 10, scale = 2)
    private BigDecimal basePriceHour;

    /** Habilita el módulo Luxe Velocity (reserva por horas) para este tipo de habitación. */
    @Column(name = "allows_velocity", nullable = false)
    @Builder.Default
    private boolean allowsVelocity = false;

    @Column(name = "thumbnail_url", columnDefinition = "text")
    private String thumbnailUrl;

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private boolean active = true;

    @OneToMany(mappedBy = "roomType", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<Room> rooms = new ArrayList<>();

    @OneToMany(mappedBy = "roomType", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<RoomTypeAmenity> amenities = new ArrayList<>();

    @OneToMany(mappedBy = "roomType", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<RoomImage> images = new ArrayList<>();

    @OneToMany(mappedBy = "roomType", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<RoomTag> tags = new ArrayList<>();

    @OneToMany(mappedBy = "roomType", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<SeasonalPricing> seasonalPricings = new ArrayList<>();
}
