package com.luxeStay.utp.domain.entity;

import jakarta.persistence.Embeddable;
import lombok.*;

import java.io.Serializable;

/**
 * Clave primaria compuesta para la tabla pivot room_type_amenities.
 */
@Embeddable
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public class RoomTypeAmenityId implements Serializable {
    private Long roomTypeId;
    private Long amenityId;
}
