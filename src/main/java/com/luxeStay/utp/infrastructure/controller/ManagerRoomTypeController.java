package com.luxeStay.utp.infrastructure.controller;

import com.luxeStay.utp.application.dto.roomtype.RoomTypeRequest;
import com.luxeStay.utp.application.dto.roomtype.RoomTypeResponse;
import com.luxeStay.utp.domain.entity.User;
import com.luxeStay.utp.domain.repository.UserRepository;
import com.luxeStay.utp.domain.service.RoomTypeService;
import com.luxeStay.utp.infrastructure.exception.ResourceNotFoundException;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * CRUD de tipos de habitación para HOTEL_MANAGER y ADMIN.
 * La comprobación de propiedad del hotel está en RoomTypeService.resolveHotel().
 */
@RestController
@RequiredArgsConstructor
public class ManagerRoomTypeController {

    private final RoomTypeService  roomTypeService;
    private final UserRepository   userRepository;

    private User currentUser() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("User", 0L));
    }

    @GetMapping("/api/v1/manager/hotels/{hotelId}/room-types")
    public ResponseEntity<List<RoomTypeResponse>> list(@PathVariable Long hotelId) {
        return ResponseEntity.ok(roomTypeService.listByHotel(hotelId, currentUser()));
    }

    @PostMapping("/api/v1/manager/hotels/{hotelId}/room-types")
    public ResponseEntity<RoomTypeResponse> create(
            @PathVariable Long hotelId,
            @Valid @RequestBody RoomTypeRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(roomTypeService.create(hotelId, req, currentUser()));
    }

    @PutMapping("/api/v1/manager/room-types/{id}")
    public ResponseEntity<RoomTypeResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody RoomTypeRequest req) {
        return ResponseEntity.ok(roomTypeService.update(id, req, currentUser()));
    }

    @DeleteMapping("/api/v1/manager/room-types/{id}")
    public ResponseEntity<Void> deactivate(@PathVariable Long id) {
        roomTypeService.deactivate(id, currentUser());
        return ResponseEntity.noContent().build();
    }
}
