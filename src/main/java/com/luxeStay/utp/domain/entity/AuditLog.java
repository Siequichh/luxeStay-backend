package com.luxeStay.utp.domain.entity;

import com.luxeStay.utp.domain.enumerate.AuditAction;
import com.luxeStay.utp.infrastructure.util.converter.AuditActionConverter;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;

/**
 * Registro de auditoría inmutable — cumplimiento OWASP A09.
 * Poblado por el trigger trg_audit_bookings Y por servicios del backend
 * para acciones críticas de seguridad (login, registro, restablecimiento de contraseña).
 */
@Entity
@Table(name = "audit_logs")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** NULL para acciones anónimas (peticiones no autenticadas). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    @Convert(converter = AuditActionConverter.class)
    @Column(name = "action", nullable = false, length = 2)
    private AuditAction action;

    @Column(name = "entity_name", length = 80, nullable = false)
    private String entityName;

    @Column(name = "entity_id")
    private Long entityId;

    /** Estado previo — almacenado como JSONB (texto). */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "old_values", columnDefinition = "jsonb")
    private String oldValues;

    /** Nuevo estado — almacenado como JSONB (texto). */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "new_values", columnDefinition = "jsonb")
    private String newValues;

    @Column(name = "ip_address", length = 45)
    private String ipAddress;

    @Column(name = "user_agent")
    private String userAgent;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) createdAt = OffsetDateTime.now();
    }
}
