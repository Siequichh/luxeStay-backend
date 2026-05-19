package com.luxeStay.utp.infrastructure.controller;

import com.luxeStay.utp.application.dto.booking.BookingRequest;
import com.luxeStay.utp.application.dto.booking.BookingResponse;
import com.luxeStay.utp.domain.service.BookingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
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

    private final BookingService bookingService;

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

    @DeleteMapping("/{id}")
    public ResponseEntity<BookingResponse> cancel(
            @PathVariable Long id,
            @AuthenticationPrincipal String email) {

        return ResponseEntity.ok(bookingService.cancel(id, email));
    }
}
