package com.luxeStay.utp.domain.entity;

import com.luxeStay.utp.domain.audit.AuditableEntity;
import com.luxeStay.utp.domain.enumerate.AmenityCategory;
import com.luxeStay.utp.infrastructure.util.converter.AmenityCategoryConverter;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;

/**
 * Catálogo maestro de amenidades. p.ej. "Wi-Fi Ultra Rápido", "Agua Caliente", "TV Cable".
 * Relacionado con tipos de habitación mediante la tabla pivot room_type_amenities.
 */
@Entity
@Table(name = "amenities")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
public class Amenity extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name", length = 100, nullable = false, unique = true)
    private String name;

    /** Nombre del ícono (Lucide/Material) para el frontend. */
    @Column(name = "icon", length = 80, nullable = false)
    private String icon;

    @Convert(converter = AmenityCategoryConverter.class)
    @Column(name = "category", nullable = false, length = 2)
    private AmenityCategory category;

    @Column(name = "description", length = 255)
    private String description;
}
