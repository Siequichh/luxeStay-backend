package com.luxeStay.utp.infrastructure.controller;

import com.luxeStay.utp.application.dto.hotel.HotelResponse;
import com.luxeStay.utp.application.dto.hotel.UpdateHotelRequest;
import com.luxeStay.utp.domain.entity.Hotel;
import com.luxeStay.utp.domain.entity.Ubigeo;
import com.luxeStay.utp.domain.entity.User;
import com.luxeStay.utp.domain.repository.HotelRepository;
import com.luxeStay.utp.domain.repository.UbigeoRepository;
import com.luxeStay.utp.domain.repository.UserRepository;
import com.luxeStay.utp.infrastructure.exception.BusinessException;
import com.luxeStay.utp.infrastructure.exception.ResourceNotFoundException;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Endpoints para HOTEL_MANAGER (y ADMIN como superusuario) sobre sus hoteles.
 * Un usuario puede gestionar múltiples hoteles → manager_id está en hotels, no en users.
 * Autorizado en SecurityConfig: /api/v1/manager/** → HOTEL_MANAGER o ADMIN.
 *
 * GET  /api/v1/manager/hotels          → listar todos los hoteles del manager autenticado
 * GET  /api/v1/manager/hotels/{id}     → detalle de un hotel (verifica propiedad)
 * PUT  /api/v1/manager/hotels/{id}     → actualizar datos del hotel (verifica propiedad)
 */
@RestController
@RequestMapping("/api/v1/manager/hotels")
@RequiredArgsConstructor
public class ManagerHotelController {

    private final UserRepository   userRepository;
    private final HotelRepository  hotelRepository;
    private final UbigeoRepository ubigeoRepository;

    // ── Helper ────────────────────────────────────────────────────────────────

    private User currentUser() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("User", 0L));
    }

    private Hotel resolveOwnedHotel(Long hotelId, User manager) {
        Hotel hotel = hotelRepository.findById(hotelId)
                .orElseThrow(() -> new ResourceNotFoundException("Hotel", hotelId));
        if (hotel.getManager() == null || !hotel.getManager().getId().equals(manager.getId())) {
            throw new BusinessException("No tienes permiso para gestionar este hotel.");
        }
        return hotel;
    }

    // ── Endpoints ─────────────────────────────────────────────────────────────

    /** Lista todos los hoteles asignados al manager autenticado. */
    @GetMapping
    @Transactional(readOnly = true)
    public ResponseEntity<List<HotelResponse>> listMyHotels() {
        User manager = currentUser();
        List<HotelResponse> hotels = hotelRepository.findByManager(manager)
                .stream()
                .map(HotelResponse::from)
                .toList();
        return ResponseEntity.ok(hotels);
    }

    /** Devuelve el detalle de un hotel propio. */
    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    public ResponseEntity<HotelResponse> getMyHotel(@PathVariable Long id) {
        Hotel hotel = resolveOwnedHotel(id, currentUser());
        return ResponseEntity.ok(HotelResponse.from(hotel));
    }

    /** Actualiza datos del hotel (solo campos enviados). */
    @PutMapping("/{id}")
    @Transactional
    public ResponseEntity<HotelResponse> updateMyHotel(
            @PathVariable Long id,
            @Valid @RequestBody UpdateHotelRequest req) {

        Hotel hotel = resolveOwnedHotel(id, currentUser());

        if (req.name()        != null) hotel.setName(req.name());
        if (req.description() != null) hotel.setDescription(req.description());
        if (req.address()     != null) hotel.setAddress(req.address());
        if (req.starRating()  != null) hotel.setStarRating(req.starRating());
        if (req.latitude()    != null) hotel.setLatitude(req.latitude());
        if (req.longitude()   != null) hotel.setLongitude(req.longitude());

        if (req.reniecCode() != null) {
            Ubigeo ubigeo = ubigeoRepository.findByReniecCode(req.reniecCode())
                    .orElseThrow(() -> new BusinessException(
                            "Código RENIEC no encontrado: " + req.reniecCode()));
            hotel.setUbigeo(ubigeo);
        }

        hotelRepository.save(hotel);
        return ResponseEntity.ok(HotelResponse.from(hotel));
    }
}
