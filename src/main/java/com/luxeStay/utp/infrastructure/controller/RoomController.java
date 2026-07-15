package com.luxeStay.utp.infrastructure.controller;

import com.luxeStay.utp.application.dto.room.RoomResponse;
import com.luxeStay.utp.application.dto.room.RoomSearchRequest;
import com.luxeStay.utp.domain.enumerate.BookingType;
import com.luxeStay.utp.domain.service.RoomService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

/**
 * Navegación pública de habitaciones y búsqueda de disponibilidad.
 *
 * GET /api/v1/rooms             → buscar habitaciones disponibles (HU-003)
 * GET /api/v1/rooms/{id}        → detalle de habitación
 */
@RestController
@RequestMapping("/api/v1/rooms")
@RequiredArgsConstructor
public class RoomController {

    private final RoomService roomService;

    @GetMapping
    public ResponseEntity<List<RoomResponse>> search(@Valid RoomSearchRequest request) {
        return ResponseEntity.ok(roomService.searchAvailable(request));
    }

    @GetMapping("/{id}")
    public ResponseEntity<RoomResponse> findById(@PathVariable Long id) {
        return ResponseEntity.ok(roomService.findById(id));
    }

    /** Disponibilidad puntual de una habitación para las fechas/horario elegidos en el detalle. */
    @GetMapping("/{id}/availability")
    public ResponseEntity<Map<String, Boolean>> checkAvailability(
            @PathVariable Long id,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkIn,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkOut,
            @RequestParam(defaultValue = "NIGHTLY") BookingType bookingType,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime checkInTime,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime checkOutTime) {

        LocalDate effectiveCheckOut = checkOut != null ? checkOut : checkIn.plusDays(1);
        boolean available = roomService.checkAvailability(
                id, checkIn, effectiveCheckOut, bookingType, checkInTime, checkOutTime);
        return ResponseEntity.ok(Map.of("available", available));
    }

    @GetMapping("/{id}/similar")
    public ResponseEntity<List<RoomResponse>> similar(
            @PathVariable Long id,
            @RequestParam(defaultValue = "3") int limit) {
        return ResponseEntity.ok(roomService.findSimilar(id, Math.min(limit, 10)));
    }
}
