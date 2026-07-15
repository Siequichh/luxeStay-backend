package com.luxeStay.utp.infrastructure.controller;

import com.luxeStay.utp.application.dto.admin.AdminCreateUserRequest;
import com.luxeStay.utp.application.dto.admin.UserSummaryResponse;
import com.luxeStay.utp.application.dto.booking.BookingResponse;
import com.luxeStay.utp.application.dto.hotel.CreateHotelRequest;
import com.luxeStay.utp.application.dto.hotel.HotelResponse;
import com.luxeStay.utp.application.dto.hotel.UpdateHotelRequest;
import com.luxeStay.utp.domain.entity.Hotel;
import com.luxeStay.utp.domain.entity.Ubigeo;
import com.luxeStay.utp.domain.entity.User;
import com.luxeStay.utp.domain.enumerate.AuthProvider;
import com.luxeStay.utp.domain.enumerate.UserRole;
import com.luxeStay.utp.domain.repository.HotelRepository;
import com.luxeStay.utp.domain.repository.UbigeoRepository;
import com.luxeStay.utp.domain.repository.UserRepository;
import com.luxeStay.utp.domain.service.BookingService;
import com.luxeStay.utp.infrastructure.exception.BusinessException;
import com.luxeStay.utp.infrastructure.exception.ResourceNotFoundException;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.annotation.Secured;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Endpoints exclusivos para administradores.
 * Todas las rutas bajo /api/v1/admin/** requieren ROLE_ADMIN (enforzado en SecurityConfig).
 *
 * GET    /api/v1/admin/bookings                          → lista paginada de todas las reservas
 * GET    /api/v1/admin/bookings/{id}                    → detalle de reserva
 * GET    /api/v1/admin/users                            → listar todos los usuarios
 * POST   /api/v1/admin/users                            → crear usuario con rol ADMIN o HOTEL_MANAGER
 * GET    /api/v1/admin/hotels                           → listar todos los hoteles
 * GET    /api/v1/admin/hotels/{id}                      → detalle de un hotel
 * PUT    /api/v1/admin/hotels/{id}                      → actualizar datos de un hotel
 * PATCH  /api/v1/admin/hotels/{hotelId}/manager/{userId} → asignar gestor a un hotel
 * DELETE /api/v1/admin/hotels/{hotelId}/manager          → desasignar gestor de un hotel
 */
@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
@Secured("ROLE_ADMIN")
public class AdminController {

    private final BookingService   bookingService;
    private final UserRepository   userRepository;
    private final HotelRepository  hotelRepository;
    private final UbigeoRepository ubigeoRepository;
    private final PasswordEncoder  passwordEncoder;

    // ── Bookings ─────────────────────────────────────────────────────────────

    @GetMapping("/bookings")
    public ResponseEntity<Page<BookingResponse>> allBookings(
            @PageableDefault(size = 20, sort = "createdAt") Pageable pageable) {
        return ResponseEntity.ok(bookingService.findAll(pageable));
    }

    @GetMapping("/bookings/{id}")
    public ResponseEntity<BookingResponse> bookingDetail(@PathVariable Long id) {
        return ResponseEntity.ok(bookingService.findByIdAdmin(id));
    }

    // ── Users ─────────────────────────────────────────────────────────────────

    @GetMapping("/users")
    public ResponseEntity<List<UserSummaryResponse>> listUsers() {
        List<UserSummaryResponse> users = userRepository.findAll()
                .stream()
                .map(UserSummaryResponse::from)
                .toList();
        return ResponseEntity.ok(users);
    }

    @PostMapping("/users")
    public ResponseEntity<UserSummaryResponse> createUser(
            @Valid @RequestBody AdminCreateUserRequest req) {

        if (userRepository.existsByEmailIgnoreCase(req.email())) {
            throw new BusinessException("El email ya está registrado");
        }

        UserRole role;
        try {
            role = UserRole.valueOf(req.role().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BusinessException("Rol inválido. Use ADMIN o HOTEL_MANAGER");
        }

        if (role == UserRole.USER) {
            throw new BusinessException("Este endpoint no puede crear usuarios con rol USER. Use /auth/register.");
        }

        User user = User.builder()
                .email(req.email().toLowerCase())
                .passwordHash(passwordEncoder.encode(req.password()))
                .fullName(req.fullName())
                .phone(req.phone())
                .role(role)
                .authProvider(AuthProvider.LOCAL)
                .active(true)
                .emailVerified(true)
                .build();

        userRepository.save(user);
        return ResponseEntity.status(HttpStatus.CREATED).body(UserSummaryResponse.from(user));
    }

    // ── Hotels ────────────────────────────────────────────────────────────────

    @PostMapping("/hotels")
    @Transactional
    public ResponseEntity<HotelResponse> createHotel(@Valid @RequestBody CreateHotelRequest req) {
        Ubigeo ubigeo = ubigeoRepository.findByReniecCode(req.reniecCode())
                .orElseThrow(() -> new BusinessException("Código RENIEC no encontrado: " + req.reniecCode()));

        Hotel hotel = Hotel.builder()
                .name(req.name())
                .description(req.description())
                .address(req.address())
                .ubigeo(ubigeo)
                .starRating(req.starRating())
                .latitude(req.latitude())
                .longitude(req.longitude())
                .timezone(req.timezoneOrDefault())
                .active(true)
                .build();

        hotelRepository.save(hotel);
        return ResponseEntity.status(HttpStatus.CREATED).body(HotelResponse.from(hotel));
    }

    @DeleteMapping("/hotels/{id}")
    @Transactional
    public ResponseEntity<Void> deactivateHotel(@PathVariable Long id) {
        Hotel hotel = hotelRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Hotel", id));
        hotel.setActive(false);
        hotelRepository.save(hotel);
        return ResponseEntity.noContent().build();
    }

    /** Lista todos los hoteles registrados en la plataforma. */
    @GetMapping("/hotels")
    @Transactional(readOnly = true)
    public ResponseEntity<List<HotelResponse>> listHotels() {
        List<HotelResponse> hotels = hotelRepository.findAll()
                .stream()
                .map(HotelResponse::from)
                .toList();
        return ResponseEntity.ok(hotels);
    }

    @GetMapping("/hotels/{id}")
    @Transactional(readOnly = true)
    public ResponseEntity<HotelResponse> hotelDetail(@PathVariable Long id) {
        Hotel hotel = hotelRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Hotel", id));
        return ResponseEntity.ok(HotelResponse.from(hotel));
    }

    /** Actualiza los datos de un hotel (solo campos enviados). */
    @PutMapping("/hotels/{id}")
    @Transactional
    public ResponseEntity<HotelResponse> updateHotel(
            @PathVariable Long id,
            @Valid @RequestBody UpdateHotelRequest req) {

        Hotel hotel = hotelRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Hotel", id));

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

    /**
     * Asigna un HOTEL_MANAGER a un hotel.
     * La relación es manager_id en hotels (un user puede gestionar N hoteles).
     * PATCH /api/v1/admin/hotels/{hotelId}/manager/{userId}
     */
    @PatchMapping("/hotels/{hotelId}/manager/{userId}")
    @Transactional
    public ResponseEntity<HotelResponse> assignManager(
            @PathVariable Long hotelId,
            @PathVariable Long userId) {

        Hotel hotel = hotelRepository.findById(hotelId)
                .orElseThrow(() -> new ResourceNotFoundException("Hotel", hotelId));
        User manager = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));

        hotel.setManager(manager);
        hotelRepository.save(hotel);
        return ResponseEntity.ok(HotelResponse.from(hotel));
    }

    /**
     * Elimina el manager asignado a un hotel.
     * DELETE /api/v1/admin/hotels/{hotelId}/manager
     */
    @DeleteMapping("/hotels/{hotelId}/manager")
    @Transactional
    public ResponseEntity<Void> removeManager(@PathVariable Long hotelId) {
        Hotel hotel = hotelRepository.findById(hotelId)
                .orElseThrow(() -> new ResourceNotFoundException("Hotel", hotelId));
        hotel.setManager(null);
        hotelRepository.save(hotel);
        return ResponseEntity.noContent().build();
    }
}
