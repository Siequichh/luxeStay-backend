package com.luxeStay.utp.domain.entity;

import com.luxeStay.utp.domain.enumerate.RoomTagName;
import com.luxeStay.utp.infrastructure.util.converter.RoomTagNameConverter;
import jakarta.persistence.*;
import lombok.*;

/**
 * Insignia visual en las tarjetas de habitación: POPULAR, ECO_CERTIFIED, BEST_VALUE, etc.
 */
@Entity
@Table(name = "room_tags", uniqueConstraints = {
        @UniqueConstraint(name = "uq_room_tags_type_tag", columnNames = {"room_type_id", "tag"})
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RoomTag {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "room_type_id", nullable = false)
    private RoomType roomType;

    @Convert(converter = RoomTagNameConverter.class)
    @Column(name = "tag", nullable = false, length = 2)
    private RoomTagName tag;
}
