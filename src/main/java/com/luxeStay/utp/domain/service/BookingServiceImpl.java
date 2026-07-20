package com.luxeStay.utp.domain.service;

import com.luxeStay.utp.application.dto.booking.BookingRequest;
import com.luxeStay.utp.application.dto.booking.BookingResponse;
import com.luxeStay.utp.domain.entity.*;
import com.luxeStay.utp.domain.enumerate.AuditAction;
import com.luxeStay.utp.domain.enumerate.BookingStatus;
import com.luxeStay.utp.domain.enumerate.BookingType;
import com.luxeStay.utp.domain.enumerate.NotificationType;
import com.luxeStay.utp.domain.repository.BookingRepository;
import com.luxeStay.utp.domain.repository.NotificationRepository;
import com.luxeStay.utp.domain.repository.RoomRepository;
import com.luxeStay.utp.domain.repository.UserRepository;
import com.luxeStay.utp.infrastructure.exception.BusinessException;
import com.luxeStay.utp.infrastructure.exception.ResourceNotFoundException;
import com.luxeStay.utp.infrastructure.mapper.BookingMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class BookingServiceImpl implements BookingService {

    private static final BigDecimal SERVICE_FEE_RATE = new BigDecimal("0.05"); // 5%
    private static final BigDecimal IGV_RATE          = new BigDecimal("0.18"); // 18%

    private final BookingRepository      bookingRepository;
    private final RoomRepository         roomRepository;
    private final UserRepository         userRepository;
    private final BookingMapper          bookingMapper;
    private final AuditLogService        auditLogService;
    private final EmailService           emailService;
    private final NotificationRepository notificationRepository;

    @Override
    @Transactional
    public BookingResponse create(BookingRequest req, String userEmail) {
        // Lock de fila: serializa reservas concurrentes de la misma habitación para que el
        // chequeo de conflicto de abajo no pueda pasar dos veces con la misma disponibilidad.
        Room room = roomRepository.findByIdForUpdate(req.roomId())
                .orElseThrow(() -> new ResourceNotFoundException("Habitación", req.roomId()));

        if (!room.isActive()) {
            throw new BusinessException("La habitación no está disponible");
        }

        validateDates(req);

        LocalDate checkOut = resolveCheckOut(req);

        if (bookingRepository.existsConflict(room.getId(), req.checkInDate(), checkOut,
                req.bookingType(), req.checkInTime(), req.checkOutTime(), BookingType.HOURLY)) {
            throw new BusinessException(
                    "La habitación no está disponible para las fechas seleccionadas",
                    HttpStatus.CONFLICT);
        }

        User user = userRepository.findByEmailIgnoreCase(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado"));

        BigDecimal baseAmount = calculateBaseAmount(req, room.getRoomType());
        BigDecimal serviceFee = baseAmount.multiply(SERVICE_FEE_RATE).setScale(2, RoundingMode.HALF_UP);
        BigDecimal taxes      = baseAmount.add(serviceFee).multiply(IGV_RATE).setScale(2, RoundingMode.HALF_UP);
        BigDecimal total      = baseAmount.add(serviceFee).add(taxes);

        GuestDetail guestDetail = GuestDetail.builder()
                .firstName(req.guestDetail().firstName())
                .lastName(req.guestDetail().lastName())
                .email(req.guestDetail().email())
                .phone(req.guestDetail().phone())
                .saveForFuture(req.guestDetail().saveForFuture())
                .build();

        Booking booking = Booking.builder()
                .referenceCode(generateReferenceCode())
                .user(user)
                .room(room)
                .roomType(room.getRoomType())
                .bookingType(req.bookingType())
                .checkInDate(req.checkInDate())
                .checkOutDate(checkOut)
                .checkInTime(req.checkInTime())
                .checkOutTime(req.checkOutTime())
                .numGuests((short) req.numGuests())
                .numChildren((short) req.numChildren())
                .baseAmount(baseAmount)
                .serviceFee(serviceFee)
                .taxes(taxes)
                .totalAmount(total)
                .currency("PEN")
                .status(BookingStatus.PENDING)
                .freeCancellationUntil(
                        req.checkInDate().atStartOfDay().toInstant(
                                OffsetDateTime.now().getOffset())
                                .atOffset(OffsetDateTime.now().getOffset())
                                .minusHours(24)
                )
                .guestDetail(guestDetail)
                .build();

        guestDetail.setBooking(booking);
        Booking saved = bookingRepository.save(booking);

        log.info("Reserva creada: {} para usuario {}", saved.getReferenceCode(), userEmail);
        auditLogService.audit(AuditAction.BOOKING_CREATE, "Booking", saved.getId(), user);
        emailService.sendBookingCreated(saved);

        // Notificar al gestor del hotel sobre la nueva reserva
        User manager = saved.getRoom().getHotel().getManager();
        if (manager != null) {
            notificationRepository.save(Notification.builder()
                    .user(manager)
                    .type(NotificationType.NEW_BOOKING)
                    .title("Nueva reserva recibida")
                    .message("El huésped " + saved.getGuestDetail().getFirstName() + " "
                            + saved.getGuestDetail().getLastName()
                            + " reservó la habitación " + saved.getRoom().getRoomNumber()
                            + " — " + saved.getReferenceCode())
                    .referenceId(saved.getId())
                    .build());
        }

        return bookingMapper.toDto(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public BookingResponse findById(Long bookingId, String userEmail) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Reserva", bookingId));

        if (booking.getUser() != null && !booking.getUser().getEmail().equalsIgnoreCase(userEmail)) {
            throw new AccessDeniedException("No tienes acceso a esta reserva");
        }
        return bookingMapper.toDto(booking);
    }

    @Override
    @Transactional(readOnly = true)
    public BookingResponse findByReferenceCode(String referenceCode, String userEmail) {
        Booking booking = bookingRepository.findByReferenceCode(referenceCode)
                .orElseThrow(() -> new ResourceNotFoundException("Reserva", 0L));

        if (booking.getUser() != null && !booking.getUser().getEmail().equalsIgnoreCase(userEmail)) {
            throw new AccessDeniedException("No tienes acceso a esta reserva");
        }
        return bookingMapper.toDto(booking);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<BookingResponse> findByUser(String userEmail, Pageable pageable) {
        User user = userRepository.findByEmailIgnoreCase(userEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado"));
        return bookingRepository.findByUserOrderByCreatedAtDesc(user, pageable)
                .map(bookingMapper::toDto);
    }

    @Override
    @Transactional
    public BookingResponse cancel(Long bookingId, String userEmail) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Reserva", bookingId));

        if (booking.getUser() != null && !booking.getUser().getEmail().equalsIgnoreCase(userEmail)) {
            throw new AccessDeniedException("No tienes acceso a esta reserva");
        }

        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw new BusinessException("La reserva ya está cancelada");
        }
        if (booking.getStatus() == BookingStatus.COMPLETED) {
            throw new BusinessException("No se puede cancelar una reserva completada");
        }

        booking.setStatus(BookingStatus.CANCELLED);
        booking.setCancellationReason("Cancelado por el usuario");

        Booking cancelled = bookingRepository.save(booking);
        log.info("Reserva cancelada: {}", cancelled.getReferenceCode());
        auditLogService.audit(AuditAction.BOOKING_CANCEL, "Booking", cancelled.getId(), cancelled.getUser());
        return bookingMapper.toDto(cancelled);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<BookingResponse> findAll(Pageable pageable) {
        return bookingRepository.findAllByOrderByCreatedAtDesc(pageable)
                .map(bookingMapper::toDto);
    }

    @Override
    @Transactional(readOnly = true)
    public BookingResponse findByIdAdmin(Long bookingId) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Reserva", bookingId));
        return bookingMapper.toDto(booking);
    }

    // ── Helpers ─────────────────────────────────────────────────────────────

    private void validateDates(BookingRequest req) {
        if (req.bookingType() == BookingType.NIGHTLY) {
            if (req.checkOutDate() == null) {
                throw new BusinessException("La fecha de check-out es requerida para reservas por noche");
            }
            if (!req.checkOutDate().isAfter(req.checkInDate())) {
                throw new BusinessException("El check-out debe ser posterior al check-in");
            }
        }
        if (req.bookingType() == BookingType.HOURLY) {
            if (req.checkInTime() == null || req.checkOutTime() == null) {
                throw new BusinessException("Los horarios son requeridos para Luxe Velocity");
            }
            if (!req.checkOutTime().isAfter(req.checkInTime())) {
                throw new BusinessException("El horario de salida debe ser posterior al de entrada");
            }
        }
    }

    private LocalDate resolveCheckOut(BookingRequest req) {
        if (req.bookingType() == BookingType.HOURLY) {
            return req.checkInDate();
        }
        return req.checkOutDate();
    }

    private BigDecimal calculateBaseAmount(BookingRequest req, RoomType rt) {
        if (req.bookingType() == BookingType.NIGHTLY) {
            long nights = ChronoUnit.DAYS.between(req.checkInDate(), req.checkOutDate());
            return rt.getBasePriceNight().multiply(BigDecimal.valueOf(nights));
        }
        if (rt.getBasePriceHour() == null) {
            throw new BusinessException("Este tipo de habitación no admite reserva por horas");
        }
        long totalHours = ChronoUnit.HOURS.between(req.checkInTime(), req.checkOutTime());
        long blocks     = Math.max(1, (long) Math.ceil(totalHours / 4.0));
        return rt.getBasePriceHour().multiply(BigDecimal.valueOf(blocks));
    }

    private String generateReferenceCode() {
        String uid = UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
        return "LXS-" + uid;
    }
}
