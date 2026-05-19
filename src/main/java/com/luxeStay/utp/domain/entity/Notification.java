package com.luxeStay.utp.domain.entity;

import com.luxeStay.utp.domain.audit.AuditableEntity;
import com.luxeStay.utp.domain.enumerate.NotificationType;
import com.luxeStay.utp.infrastructure.util.converter.NotificationTypeConverter;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.time.OffsetDateTime;

/**
 * Notificación dentro de la aplicación para un usuario.
 * Disparada por eventos del sistema: reserva confirmada, pago completado, recordatorio, etc.
 */
@Entity
@Table(name = "notifications")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
public class Notification extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Convert(converter = NotificationTypeConverter.class)
    @Column(name = "type", nullable = false, length = 2)
    private NotificationType type;

    @Column(name = "title", length = 200, nullable = false)
    private String title;

    @Column(name = "message", columnDefinition = "text", nullable = false)
    private String message;

    /** ID de la reserva o entidad relacionada. */
    @Column(name = "reference_id")
    private Long referenceId;

    @Column(name = "is_read", nullable = false)
    @Builder.Default
    private boolean read = false;

    @Column(name = "read_at")
    private OffsetDateTime readAt;
}
