package com.luxeStay.utp.domain.entity;

import com.luxeStay.utp.domain.audit.AuditableEntity;
import com.luxeStay.utp.domain.enumerate.PaymentMethod;
import com.luxeStay.utp.domain.enumerate.PaymentStatus;
import com.luxeStay.utp.infrastructure.util.converter.PaymentMethodConverter;
import com.luxeStay.utp.infrastructure.util.converter.PaymentStatusConverter;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * Registro de transacción de pago.
 * Se permiten múltiples intentos de pago por reserva (p. ej. fallo y reintento).
 * gateway_response almacena el JSON bruto de Stripe/PayPal para trazabilidad.
 */
@Entity
@Table(name = "payments")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
public class Payment extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "booking_id", nullable = false)
    private Booking booking;

    /** ID externo del gateway de pago (Stripe charge ID, PayPal order ID, etc.). */
    @Column(name = "transaction_id", length = 200, unique = true)
    private String transactionId;

    @Column(name = "amount", precision = 12, scale = 2, nullable = false)
    private BigDecimal amount;

    @Column(name = "currency", length = 3, nullable = false)
    @Builder.Default
    private String currency = "PEN";

    @Convert(converter = PaymentMethodConverter.class)
    @Column(name = "method", nullable = false, length = 2)
    private PaymentMethod method;

    @Convert(converter = PaymentStatusConverter.class)
    @Column(name = "status", nullable = false, length = 2)
    @Builder.Default
    private PaymentStatus status = PaymentStatus.PENDING;

    @Column(name = "gateway_name", length = 50)
    private String gatewayName;

    /** Respuesta JSON cruda del gateway — almacenada como JSONB. */
    @Column(name = "gateway_response", columnDefinition = "jsonb")
    private String gatewayResponse;

    @Column(name = "failure_reason", columnDefinition = "text")
    private String failureReason;

    @Column(name = "paid_at")
    private OffsetDateTime paidAt;

    @Column(name = "refund_amount", precision = 12, scale = 2)
    private BigDecimal refundAmount;
}
