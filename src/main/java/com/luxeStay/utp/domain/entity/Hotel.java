package com.luxeStay.utp.domain.entity;

import com.luxeStay.utp.domain.audit.AuditableEntity;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Hotel / hostal registrado en la plataforma LuxeStay.
 * Multi-tenant: múltiples hoteles pueden coexistir. Cada hotel gestiona sus propios tipos de habitación.
 */
@Entity
@Table(name = "hotels")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
public class Hotel extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name", length = 200, nullable = false)
    private String name;

    @Column(name = "description", columnDefinition = "text", nullable = false)
    private String description;

    @Column(name = "address", length = 300, nullable = false)
    private String address;

    /** Ubicación geográfica (Departamento → Provincia → Distrito). Reemplaza city/country. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ubigeo_id", nullable = false)
    private Ubigeo ubigeo;

    /**
     * Gestor del hotel (HOTEL_MANAGER). NULL hasta que el ADMIN lo vincule.
     * Un usuario puede gestionar múltiples hoteles → FK en hotels, no en users.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "manager_id")
    private User manager;

    /** IANA timezone. p.ej. America/Lima — usado en la programación de Luxe Velocity. */
    @Column(name = "timezone", length = 60, nullable = false)
    @Builder.Default
    private String timezone = "America/Lima";

    @Column(name = "latitude", precision = 9, scale = 6)
    private BigDecimal latitude;

    @Column(name = "longitude", precision = 9, scale = 6)
    private BigDecimal longitude;

    @Column(name = "star_rating")
    private Short starRating;

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private boolean active = true;

    @OneToMany(mappedBy = "hotel", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<RoomType> roomTypes = new ArrayList<>();

    @OneToMany(mappedBy = "hotel", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<Room> rooms = new ArrayList<>();
}
