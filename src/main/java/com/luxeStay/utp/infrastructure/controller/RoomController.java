package com.luxeStay.utp.infrastructure.controller;

import com.luxeStay.utp.application.dto.room.RoomResponse;
import com.luxeStay.utp.application.dto.room.RoomSearchRequest;
import com.luxeStay.utp.domain.service.RoomService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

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
}
