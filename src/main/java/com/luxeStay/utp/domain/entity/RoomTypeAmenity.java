package com.luxeStay.utp.domain.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

/**
 * Pivot N:M: qué amenidades pertenecen a qué tipo de habitación.
 * is_complimentary = true  → incluido en la tarifa (sin cargo adicional).
 * is_complimentary = false → aplica extra_cost.
 */
@Entity
@Table(name = "room_type_amenities")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RoomTypeAmenity {

    @EmbeddedId
    private RoomTypeAmenityId id;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("roomTypeId")
    @JoinColumn(name = "room_type_id")
    private RoomType roomType;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("amenityId")
    @JoinColumn(name = "amenity_id")
    private Amenity amenity;

    @Column(name = "is_complimentary", nullable = false)
    @Builder.Default
    private boolean complimentary = true;

    @Column(name = "extra_cost", precision = 8, scale = 2)
    @Builder.Default
    private BigDecimal extraCost = BigDecimal.ZERO;
}
