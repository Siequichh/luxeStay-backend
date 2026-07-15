package com.luxeStay.utp.infrastructure.controller;

import com.luxeStay.utp.application.dto.booking.BookingResponse;
import com.luxeStay.utp.domain.entity.Notification;
import com.luxeStay.utp.domain.entity.Payment;
import com.luxeStay.utp.domain.entity.QrCode;
import com.luxeStay.utp.domain.entity.User;
import com.luxeStay.utp.domain.entity.Room;
import com.luxeStay.utp.domain.enumerate.BookingStatus;
import com.luxeStay.utp.domain.enumerate.NotificationType;
import com.luxeStay.utp.domain.enumerate.PaymentMethod;
import com.luxeStay.utp.domain.enumerate.PaymentStatus;
import com.luxeStay.utp.domain.enumerate.RoomStatus;
import com.luxeStay.utp.domain.enumerate.UserRole;
import com.luxeStay.utp.domain.repository.BookingRepository;
import com.luxeStay.utp.domain.repository.HotelRepository;
import com.luxeStay.utp.domain.repository.NotificationRepository;
import com.luxeStay.utp.domain.repository.PaymentRepository;
import com.luxeStay.utp.domain.repository.RoomRepository;
import com.luxeStay.utp.domain.repository.UserRepository;
import com.luxeStay.utp.domain.service.QrCodeService;
import com.luxeStay.utp.infrastructure.exception.ResourceNotFoundException;
import com.luxeStay.utp.infrastructure.mapper.BookingMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Reservas visibles para HOTEL_MANAGER — solo sus propios hoteles.
 * ADMIN usa AdminController que ve todas.
 */
@RestController
@RequestMapping("/api/v1/manager")
@RequiredArgsConstructor
public class ManagerBookingController {

    private final BookingRepository      bookingRepository;
    private final HotelRepository        hotelRepository;
    private final UserRepository         userRepository;
    private final BookingMapper          bookingMapper;
    private final QrCodeService          qrCodeService;
    private final NotificationRepository notificationRepository;
    private final PaymentRepository      paymentRepository;
    private final RoomRepository         roomRepository;

    private User currentUser() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("User", 0L));
    }

    /** Lista paginada de reservas de los hoteles del manager autenticado. */
    @GetMapping("/bookings")
    @Transactional(readOnly = true)
    public ResponseEntity<Page<BookingResponse>> listBookings(
            @PageableDefault(size = 20, sort = "createdAt") Pageable pageable) {

        User caller = currentUser();
        List<Long> hotelIds;

        if (caller.getRole() == UserRole.ADMIN) {
            // ponytail: admin can use this endpoint too — returns all hotels
            hotelIds = hotelRepository.findAll().stream().map(h -> h.getId()).toList();
        } else {
            hotelIds = hotelRepository.findByManager(caller).stream().map(h -> h.getId()).toList();
        }

        if (hotelIds.isEmpty()) {
            return ResponseEntity.ok(Page.empty(pageable));
        }

        return ResponseEntity.ok(
                bookingRepository.findByRoom_Hotel_IdInOrderByCreatedAtDesc(hotelIds, pageable)
                        .map(bookingMapper::toDto));
    }

    /** Detalle de una reserva (solo si pertenece a hotel propio). */
    @GetMapping("/bookings/{id}")
    @Transactional(readOnly = true)
    public ResponseEntity<BookingResponse> getBooking(@PathVariable Long id) {
        User caller = currentUser();
        var booking = bookingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Booking", id));

        if (caller.getRole() != UserRole.ADMIN) {
            Long hotelId = booking.getRoom().getHotel().getId();
            boolean owns = hotelRepository.findByManager(caller).stream()
                    .anyMatch(h -> h.getId().equals(hotelId));
            if (!owns) throw new AccessDeniedException("No tienes acceso a esta reserva.");
        }

        return ResponseEntity.ok(bookingMapper.toDto(booking));
    }

    /** Cambia el estado de una reserva (confirm/cancel/complete/no-show). */
    @PatchMapping("/bookings/{id}/status")
    @Transactional
    public ResponseEntity<BookingResponse> updateStatus(
            @PathVariable Long id,
            @RequestParam BookingStatus status) {

        User caller = currentUser();
        var booking = bookingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Booking", id));

        if (caller.getRole() != UserRole.ADMIN) {
            Long hotelId = booking.getRoom().getHotel().getId();
            boolean owns = hotelRepository.findByManager(caller).stream()
                    .anyMatch(h -> h.getId().equals(hotelId));
            if (!owns) throw new AccessDeniedException("No tienes acceso a esta reserva.");
        }

        booking.setStatus(status);
        bookingRepository.save(booking);

        // Confirmar desde el panel = el pago fue recibido (presencial u otro medio fuera de línea).
        // Si no hay pago COMPLETED registrado (p.ej. MercadoPago), se registra como efectivo.
        if (status == BookingStatus.CONFIRMED) {
            if (!paymentRepository.existsByBookingIdAndStatus(booking.getId(), PaymentStatus.COMPLETED)) {
                paymentRepository.save(Payment.builder()
                        .booking(booking)
                        .amount(booking.getTotalAmount())
                        .currency(booking.getCurrency())
                        .method(PaymentMethod.CASH)
                        .status(PaymentStatus.COMPLETED)
                        .gatewayName("PRESENCIAL")
                        .paidAt(java.time.OffsetDateTime.now())
                        .build());
            }
            qrCodeService.getOrCreate(booking); // el QR debe existir cuando se notifica al huésped
        }

        // Habitación pasa a En Limpieza al completar la reserva
        if (status == BookingStatus.COMPLETED) {
            Room room = booking.getRoom();
            room.setStatus(RoomStatus.CLEANING);
            roomRepository.save(room);
        }

        // Notificación in-app al huésped según el nuevo estado
        var notif = switch (status) {
            case CONFIRMED -> Notification.builder()
                    .type(NotificationType.BOOKING_CONFIRMED)
                    .title("Reserva confirmada")
                    .message("Tu reserva " + booking.getReferenceCode() + " fue confirmada. Tu QR de check-in ya está disponible.");
            case CANCELLED -> Notification.builder()
                    .type(NotificationType.BOOKING_CANCELLED)
                    .title("Reserva cancelada")
                    .message("Tu reserva " + booking.getReferenceCode() + " fue cancelada por el hotel.");
            case COMPLETED -> Notification.builder()
                    .type(NotificationType.REMINDER)
                    .title("¡Gracias por tu estadía!")
                    .message("Tu reserva " + booking.getReferenceCode() + " finalizó. Cuéntanos cómo te fue dejando una reseña en Mis Reservas.");
            default -> null; // NO_SHOW / PENDING: sin notificación
        };
        if (notif != null) {
            notificationRepository.save(notif
                    .user(booking.getUser())
                    .referenceId(booking.getId())
                    .build());
        }

        return ResponseEntity.ok(bookingMapper.toDto(booking));
    }

    /** Preview de reserva por código de referencia (LXS-XXXXXXXX). */
    @GetMapping("/checkin/by-ref/{referenceCode}")
    @Transactional(readOnly = true)
    public ResponseEntity<BookingResponse> previewByRef(@PathVariable String referenceCode) {
        com.luxeStay.utp.domain.entity.Booking b = bookingRepository.findByReferenceCode(referenceCode)
                .orElseThrow(() -> new ResourceNotFoundException("Reserva", 0L));
        return ResponseEntity.ok(bookingMapper.toDto(b));
    }

    /** Preview de reserva por token QR (antes de confirmar check-in). */
    @GetMapping("/checkin/{token}")
    @Transactional(readOnly = true)
    public ResponseEntity<BookingResponse> previewCheckin(@PathVariable String token) {
        QrCode qr = qrCodeService.findByToken(token);
        return ResponseEntity.ok(bookingMapper.toDto(qr.getBooking()));
    }

    /** Confirma el check-in escaneando el token QR. */
    @PostMapping("/checkin")
    @Transactional
    public ResponseEntity<BookingResponse> doCheckin(@RequestBody CheckinRequest req) {
        User caller = currentUser();
        QrCode qr = qrCodeService.validateAndUse(req.token(), caller);

        // Opcional: validar que la reserva pertenece a hotel propio (skip si ADMIN)
        if (caller.getRole() != UserRole.ADMIN) {
            Long hotelId = qr.getBooking().getRoom().getHotel().getId();
            boolean owns = hotelRepository.findByManager(caller).stream()
                    .anyMatch(h -> h.getId().equals(hotelId));
            if (!owns) throw new org.springframework.security.access.AccessDeniedException("QR no pertenece a tu hotel");
        }

        Room room = qr.getBooking().getRoom();
        room.setStatus(RoomStatus.OCCUPIED);
        roomRepository.save(room);

        return ResponseEntity.ok(bookingMapper.toDto(qr.getBooking()));
    }

    record CheckinRequest(String token) {}
}
