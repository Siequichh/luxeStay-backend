package com.luxeStay.utp.infrastructure.controller;

import com.luxeStay.utp.application.dto.room.RoomAdminResponse;
import com.luxeStay.utp.application.dto.room.RoomRequest;
import com.luxeStay.utp.domain.entity.Hotel;
import com.luxeStay.utp.domain.entity.Room;
import com.luxeStay.utp.domain.entity.User;
import com.luxeStay.utp.domain.enumerate.RoomStatus;
import com.luxeStay.utp.domain.enumerate.UserRole;
import com.luxeStay.utp.domain.repository.HotelRepository;
import com.luxeStay.utp.domain.repository.RoomRepository;
import com.luxeStay.utp.domain.repository.RoomTypeRepository;
import com.luxeStay.utp.domain.repository.UserRepository;
import com.luxeStay.utp.infrastructure.exception.BusinessException;
import com.luxeStay.utp.infrastructure.exception.ResourceNotFoundException;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * CRUD de habitaciones físicas (Room) para HOTEL_MANAGER y ADMIN.
 */
@RestController
@RequiredArgsConstructor
public class ManagerRoomController {

    private final RoomRepository     roomRepository;
    private final RoomTypeRepository roomTypeRepository;
    private final HotelRepository    hotelRepository;
    private final UserRepository     userRepository;

    private User currentUser() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("User", 0L));
    }

    private Hotel resolveHotel(Long hotelId, User caller) {
        Hotel hotel = hotelRepository.findById(hotelId)
                .orElseThrow(() -> new ResourceNotFoundException("Hotel", hotelId));
        if (caller.getRole() != UserRole.ADMIN) {
            if (hotel.getManager() == null || !hotel.getManager().getId().equals(caller.getId())) {
                throw new BusinessException("No tienes permiso para gestionar este hotel.");
            }
        }
        return hotel;
    }

    @GetMapping("/api/v1/manager/hotels/{hotelId}/rooms")
    @Transactional(readOnly = true)
    public ResponseEntity<List<RoomAdminResponse>> listRooms(@PathVariable Long hotelId) {
        Hotel hotel = resolveHotel(hotelId, currentUser());
        List<RoomAdminResponse> rooms = roomRepository.findByHotelIdAndActiveTrue(hotel.getId())
                .stream()
                .map(RoomAdminResponse::from)
                .toList();
        return ResponseEntity.ok(rooms);
    }

    @PostMapping("/api/v1/manager/hotels/{hotelId}/rooms")
    @Transactional
    public ResponseEntity<RoomAdminResponse> createRoom(
            @PathVariable Long hotelId,
            @Valid @RequestBody RoomRequest req) {

        Hotel hotel = resolveHotel(hotelId, currentUser());
        var roomType = roomTypeRepository.findById(req.roomTypeId())
                .orElseThrow(() -> new ResourceNotFoundException("RoomType", req.roomTypeId()));

        if (!roomType.getHotel().getId().equals(hotel.getId())) {
            throw new BusinessException("El tipo de habitación no pertenece a este hotel.");
        }

        Room room = Room.builder()
                .hotel(hotel)
                .roomType(roomType)
                .roomNumber(req.roomNumber())
                .floor(req.floor())
                .status(req.status() != null ? req.status() : RoomStatus.AVAILABLE)
                .notes(req.notes())
                .active(true)
                .build();

        roomRepository.save(room);
        return ResponseEntity.status(HttpStatus.CREATED).body(RoomAdminResponse.from(room));
    }

    @PutMapping("/api/v1/manager/rooms/{id}")
    @Transactional
    public ResponseEntity<RoomAdminResponse> updateRoom(
            @PathVariable Long id,
            @Valid @RequestBody RoomRequest req) {

        Room room = roomRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Room", id));
        resolveHotel(room.getHotel().getId(), currentUser());

        var roomType = roomTypeRepository.findById(req.roomTypeId())
                .orElseThrow(() -> new ResourceNotFoundException("RoomType", req.roomTypeId()));

        room.setRoomType(roomType);
        room.setRoomNumber(req.roomNumber());
        room.setFloor(req.floor());
        if (req.status() != null) room.setStatus(req.status());
        room.setNotes(req.notes());

        roomRepository.save(room);
        return ResponseEntity.ok(RoomAdminResponse.from(room));
    }

    @DeleteMapping("/api/v1/manager/rooms/{id}")
    @Transactional
    public ResponseEntity<Void> deactivateRoom(@PathVariable Long id) {
        Room room = roomRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Room", id));
        resolveHotel(room.getHotel().getId(), currentUser());
        room.setActive(false);
        roomRepository.save(room);
        return ResponseEntity.noContent().build();
    }
}
