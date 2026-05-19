package com.luxeStay.utp.domain.entity;

import com.luxeStay.utp.domain.audit.AuditableEntity;
import com.luxeStay.utp.domain.enumerate.RoomStatus;
import com.luxeStay.utp.infrastructure.util.converter.RoomStatusConverter;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.util.ArrayList;
import java.util.List;

/**
 * Instancia física de habitación (p.ej. habitación "101", piso 1).
 * Cada Room pertenece a un RoomType (catálogo) y a un Hotel.
 * room_number es único por hotel (enforced por la restricción única en DB).
 */
@Entity
@Table(name = "rooms", uniqueConstraints = {
        @UniqueConstraint(name = "uq_rooms_hotel_room_number", columnNames = {"hotel_id", "room_number"})
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
public class Room extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "room_type_id", nullable = false)
    private RoomType roomType;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "hotel_id", nullable = false)
    private Hotel hotel;

    /** p.ej. "101", "201-A". Único por hotel (restricción DB). */
    @Column(name = "room_number", length = 10)
    private String roomNumber;

    @Column(name = "floor", nullable = false)
    private Short floor;

    @Convert(converter = RoomStatusConverter.class)
    @Column(name = "status", nullable = false, length = 2)
    @Builder.Default
    private RoomStatus status = RoomStatus.AVAILABLE;

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private boolean active = true;

    @Column(name = "notes", columnDefinition = "text")
    private String notes;

    @OneToMany(mappedBy = "room", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<VelocityBlock> velocityBlocks = new ArrayList<>();

    @OneToMany(mappedBy = "room", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<RoomAvailability> availability = new ArrayList<>();
}
