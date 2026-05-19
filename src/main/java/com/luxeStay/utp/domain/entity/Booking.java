package com.luxeStay.utp.domain.entity;

import com.luxeStay.utp.domain.audit.AuditableEntity;
import com.luxeStay.utp.domain.enumerate.BookingStatus;
import com.luxeStay.utp.domain.enumerate.BookingType;
import com.luxeStay.utp.infrastructure.util.converter.BookingStatusConverter;
import com.luxeStay.utp.infrastructure.util.converter.BookingTypeConverter;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;

/**
 * Central booking entity. Supports two modes:
 *  - NIGHTLY: check_in_date → check_out_date (classic hotel reservation)
 *  - HOURLY:  booking_date + check_in_time → check_out_time (Luxe Velocity)
 *
 * Financial fields (base_amount, service_fee, taxes, total_amount) are frozen at
 * booking creation — price changes in room_types do NOT affect existing bookings.
 */
@Entity
@Table(name = "bookings")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
public class Booking extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Human-readable code shown to the guest. e.g. LX-8890-24S */
    @Column(name = "reference_code", length = 20, nullable = false, unique = true)
    private String referenceCode;

    /** NULL when the guest booked without an account. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "room_id", nullable = false)
    private Room room;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "room_type_id", nullable = false)
    private RoomType roomType;

    @Convert(converter = BookingTypeConverter.class)
    @Column(name = "booking_type", nullable = false, length = 2)
    private BookingType bookingType;

    @Column(name = "check_in_date", nullable = false)
    private LocalDate checkInDate;

    @Column(name = "check_out_date", nullable = false)
    private LocalDate checkOutDate;

    /** Luxe Velocity only — null for NIGHTLY bookings. */
    @Column(name = "check_in_time")
    private LocalTime checkInTime;

    /** Luxe Velocity only — null for NIGHTLY bookings. */
    @Column(name = "check_out_time")
    private LocalTime checkOutTime;

    @Column(name = "num_guests", nullable = false)
    private Short numGuests;

    @Column(name = "num_children", nullable = false)
    @Builder.Default
    private Short numChildren = 0;

    /** Base rate (price × nights or blocks) — frozen at booking time. */
    @Column(name = "base_amount", precision = 12, scale = 2, nullable = false)
    private BigDecimal baseAmount;

    @Column(name = "service_fee", precision = 10, scale = 2, nullable = false)
    @Builder.Default
    private BigDecimal serviceFee = BigDecimal.ZERO;

    @Column(name = "taxes", precision = 10, scale = 2, nullable = false)
    @Builder.Default
    private BigDecimal taxes = BigDecimal.ZERO;

    /** total_amount = base_amount + service_fee + taxes. Validated by DB CHECK. */
    @Column(name = "total_amount", precision = 12, scale = 2, nullable = false)
    private BigDecimal totalAmount;

    /** ISO 4217. Default PEN (soles). */
    @Column(name = "currency", length = 3, nullable = false)
    @Builder.Default
    private String currency = "PEN";

    @Convert(converter = BookingStatusConverter.class)
    @Column(name = "status", nullable = false, length = 2)
    @Builder.Default
    private BookingStatus status = BookingStatus.PENDING;

    @Column(name = "free_cancellation_until")
    private OffsetDateTime freeCancellationUntil;

    @Column(name = "cancellation_reason", columnDefinition = "text")
    private String cancellationReason;

    @OneToOne(mappedBy = "booking", cascade = CascadeType.ALL, orphanRemoval = true)
    private GuestDetail guestDetail;

    @OneToOne(mappedBy = "booking", cascade = CascadeType.ALL, orphanRemoval = true)
    private QrCode qrCode;

    @OneToOne(mappedBy = "booking", cascade = CascadeType.ALL, orphanRemoval = true)
    private Review review;
}
