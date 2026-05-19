package com.luxeStay.utp.domain.entity;

import com.luxeStay.utp.domain.audit.AuditableEntity;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;

/**
 * Galería de fotos para un tipo de habitación.
 * La imagen primaria (is_primary = true) se usa como miniatura en la tarjeta de búsqueda.
 */
@Entity
@Table(name = "room_images")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
public class RoomImage extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "room_type_id", nullable = false)
    private RoomType roomType;

    @Column(name = "image_url", columnDefinition = "text", nullable = false)
    private String imageUrl;

    @Column(name = "alt_text", length = 200)
    private String altText;

    /** Orden en la galería (ascendente). */
    @Column(name = "display_order", nullable = false)
    @Builder.Default
    private Short displayOrder = 0;

    /** Solo 1 TRUE por room_type — aplicado por trigger de PostgreSQL. */
    @Column(name = "is_primary", nullable = false)
    @Builder.Default
    private boolean primary = false;
}
