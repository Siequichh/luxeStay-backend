package com.luxeStay.utp.infrastructure.controller;

import com.luxeStay.utp.application.dto.booking.BookingRequest;
import com.luxeStay.utp.application.dto.booking.BookingResponse;
import com.luxeStay.utp.domain.entity.Booking;
import com.luxeStay.utp.domain.entity.QrCode;
import com.luxeStay.utp.domain.enumerate.BookingStatus;
import com.luxeStay.utp.domain.repository.BookingRepository;
import com.luxeStay.utp.domain.service.BookingService;
import com.luxeStay.utp.domain.service.QrCodeService;
import com.luxeStay.utp.infrastructure.exception.BusinessException;
import com.luxeStay.utp.infrastructure.exception.ResourceNotFoundException;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

/**
 * Gestión de reservas para usuarios autenticados.
 *
 * POST   /api/v1/bookings           → crear reserva (HU-002)
 * GET    /api/v1/bookings           → lista de reservas del usuario
 * GET    /api/v1/bookings/{id}      → detalle de reserva
 * DELETE /api/v1/bookings/{id}      → cancelar reserva
 *
 * NOTA: JwtFilter almacena el principal como un String plano (el email del usuario),
 * por lo que @AuthenticationPrincipal se resuelve a String, no a UserDetails.
 */
@RestController
@RequestMapping("/api/v1/bookings")
@RequiredArgsConstructor
public class BookingController {

    private final BookingService    bookingService;
    private final QrCodeService     qrCodeService;
    private final BookingRepository bookingRepository;

    @PostMapping
    public ResponseEntity<BookingResponse> create(
            @Valid @RequestBody BookingRequest request,
            @AuthenticationPrincipal String email) {

        BookingResponse response = bookingService.create(request, email);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    public ResponseEntity<Page<BookingResponse>> myBookings(
            @AuthenticationPrincipal String email,
            @PageableDefault(size = 10, sort = "createdAt") Pageable pageable) {

        return ResponseEntity.ok(bookingService.findByUser(email, pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<BookingResponse> findById(
            @PathVariable Long id,
            @AuthenticationPrincipal String email) {

        return ResponseEntity.ok(bookingService.findById(id, email));
    }

    /** Busca por código de referencia — usado por la página de confirmación tras el redirect de MP (recarga completa, sin router state). */
    @GetMapping("/ref/{referenceCode}")
    public ResponseEntity<BookingResponse> findByReferenceCode(
            @PathVariable String referenceCode,
            @AuthenticationPrincipal String email) {

        return ResponseEntity.ok(bookingService.findByReferenceCode(referenceCode, email));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<BookingResponse> cancel(
            @PathVariable Long id,
            @AuthenticationPrincipal String email) {

        return ResponseEntity.ok(bookingService.cancel(id, email));
    }

    @GetMapping(value = "/{id}/qr", produces = MediaType.IMAGE_PNG_VALUE)
    @Transactional
    public ResponseEntity<byte[]> getQr(
            @PathVariable Long id,
            @AuthenticationPrincipal String email) {

        Booking booking = bookingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Reserva", id));
        if (!booking.getUser().getEmail().equalsIgnoreCase(email)) {
            throw new AccessDeniedException("No autorizado");
        }
        if (booking.getStatus() != BookingStatus.CONFIRMED && booking.getStatus() != BookingStatus.COMPLETED) {
            throw new BusinessException("QR solo disponible para reservas confirmadas");
        }
        QrCode qr = qrCodeService.getOrCreate(booking);
        return ResponseEntity.ok(qrCodeService.generatePng(qr.getToken()));
    }
}
