package com.luxeStay.utp.infrastructure.controller;

import com.luxeStay.utp.domain.entity.*;
import com.luxeStay.utp.domain.enumerate.UserRole;
import com.luxeStay.utp.domain.enumerate.VelocityStatus;
import com.luxeStay.utp.domain.repository.*;
import com.luxeStay.utp.infrastructure.exception.BusinessException;
import com.luxeStay.utp.infrastructure.exception.ResourceNotFoundException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

/**
 * Disponibilidad diaria, bloques Luxe Velocity y precios de temporada — solo HOTEL_MANAGER / ADMIN.
 */
@RestController
@RequestMapping("/api/v1/manager")
@RequiredArgsConstructor
public class ManagerAvailabilityController {

    private final RoomRepository             roomRepository;
    private final RoomTypeRepository         roomTypeRepository;
    private final HotelRepository            hotelRepository;
    private final UserRepository             userRepository;
    private final RoomAvailabilityRepository availabilityRepository;
    private final VelocityBlockRepository    velocityBlockRepository;
    private final SeasonalPricingRepository  seasonalPricingRepository;

    // ── Auth helpers ──────────────────────────────────────────────────────────

    private User currentUser() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("User", 0L));
    }

    private Room resolveRoom(Long roomId, User caller) {
        Room room = roomRepository.findById(roomId)
                .orElseThrow(() -> new ResourceNotFoundException("Room", roomId));
        Hotel hotel = room.getHotel();
        if (caller.getRole() != UserRole.ADMIN) {
            if (hotel.getManager() == null || !hotel.getManager().getId().equals(caller.getId())) {
                throw new BusinessException("No tienes permiso para gestionar esta habitación.");
            }
        }
        return room;
    }

    private RoomType resolveRoomType(Long roomTypeId, User caller) {
        RoomType rt = roomTypeRepository.findById(roomTypeId)
                .orElseThrow(() -> new ResourceNotFoundException("RoomType", roomTypeId));
        Hotel hotel = rt.getHotel();
        if (caller.getRole() != UserRole.ADMIN) {
            if (hotel.getManager() == null || !hotel.getManager().getId().equals(caller.getId())) {
                throw new BusinessException("No tienes permiso para gestionar este tipo de habitación.");
            }
        }
        return rt;
    }

    // ── RoomAvailability ─────────────────────────────────────────────────────

    /** Lista el calendario de disponibilidad de una habitación en un rango de fechas. */
    @GetMapping("/rooms/{roomId}/availability")
    @Transactional(readOnly = true)
    public ResponseEntity<List<Map<String, Object>>> getAvailability(
            @PathVariable Long roomId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {

        resolveRoom(roomId, currentUser());
        var records = availabilityRepository
                .findByRoomIdAndAvailableDateBetweenOrderByAvailableDate(roomId, from, to);
        return ResponseEntity.ok(records.stream()
                .map(a -> Map.<String, Object>of(
                        "id",             a.getId(),
                        "date",           a.getAvailableDate(),
                        "available",      a.isAvailable(),
                        "blockedReason",  a.getBlockedReason() != null ? a.getBlockedReason() : ""))
                .toList());
    }

    public record AvailabilityEntry(
            @NotNull LocalDate date,
            boolean available,
            String blockedReason) {}

    /** Crea o actualiza entradas de disponibilidad (upsert por fecha). */
    @PutMapping("/rooms/{roomId}/availability")
    @Transactional
    public ResponseEntity<Void> setAvailability(
            @PathVariable Long roomId,
            @RequestBody List<@Valid AvailabilityEntry> entries) {

        Room room = resolveRoom(roomId, currentUser());
        for (AvailabilityEntry e : entries) {
            RoomAvailability rec = availabilityRepository
                    .findByRoomIdAndAvailableDate(roomId, e.date())
                    .orElseGet(() -> RoomAvailability.builder().room(room).availableDate(e.date()).build());
            rec.setAvailable(e.available());
            rec.setBlockedReason(e.blockedReason());
            availabilityRepository.save(rec);
        }
        return ResponseEntity.ok().build();
    }

    // ── VelocityBlock ─────────────────────────────────────────────────────────

    @GetMapping("/rooms/{roomId}/velocity-blocks")
    @Transactional(readOnly = true)
    public ResponseEntity<List<Map<String, Object>>> getVelocityBlocks(
            @PathVariable Long roomId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {

        resolveRoom(roomId, currentUser());
        var blocks = velocityBlockRepository.findByRoomIdAndBlockDateOrderByStartTime(roomId, date);
        return ResponseEntity.ok(blocks.stream()
                .map(b -> Map.<String, Object>of(
                        "id",         b.getId(),
                        "blockDate",  b.getBlockDate(),
                        "startTime",  b.getStartTime(),
                        "endTime",    b.getEndTime(),
                        "status",     b.getStatus().getDisplayName(),
                        "priceBlock", b.getPriceBlock()))
                .toList());
    }

    public record VelocityBlockRequest(
            @NotNull LocalDate blockDate,
            @NotNull LocalTime startTime,
            @NotNull LocalTime endTime,
            @NotNull @DecimalMin("0.01") BigDecimal priceBlock) {}

    @PostMapping("/rooms/{roomId}/velocity-blocks")
    @Transactional
    public ResponseEntity<Map<String, Object>> createVelocityBlock(
            @PathVariable Long roomId,
            @Valid @RequestBody VelocityBlockRequest req) {

        Room room = resolveRoom(roomId, currentUser());
        if (!req.endTime().isAfter(req.startTime())) {
            throw new BusinessException("endTime debe ser posterior a startTime");
        }

        VelocityBlock block = VelocityBlock.builder()
                .room(room)
                .blockDate(req.blockDate())
                .startTime(req.startTime())
                .endTime(req.endTime())
                .priceBlock(req.priceBlock())
                .status(VelocityStatus.AVAILABLE)
                .build();

        velocityBlockRepository.save(block);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("id", block.getId(), "status", "AVAILABLE"));
    }

    @DeleteMapping("/velocity-blocks/{blockId}")
    @Transactional
    public ResponseEntity<Void> deleteVelocityBlock(@PathVariable Long blockId) {
        VelocityBlock block = velocityBlockRepository.findById(blockId)
                .orElseThrow(() -> new ResourceNotFoundException("VelocityBlock", blockId));
        resolveRoom(block.getRoom().getId(), currentUser());
        if (block.getBooking() != null) {
            throw new BusinessException("No se puede eliminar un bloque con reserva activa.");
        }
        velocityBlockRepository.delete(block);
        return ResponseEntity.noContent().build();
    }

    // ── SeasonalPricing ───────────────────────────────────────────────────────

    @GetMapping("/room-types/{roomTypeId}/seasonal-pricing")
    @Transactional(readOnly = true)
    public ResponseEntity<List<Map<String, Object>>> getSeasonalPricing(@PathVariable Long roomTypeId) {
        resolveRoomType(roomTypeId, currentUser());
        var seasons = seasonalPricingRepository.findByRoomTypeIdOrderByStartDate(roomTypeId);
        return ResponseEntity.ok(seasons.stream()
                .map(s -> Map.<String, Object>of(
                        "id",              s.getId(),
                        "name",            s.getName(),
                        "startDate",       s.getStartDate(),
                        "endDate",         s.getEndDate(),
                        "priceMultiplier", s.getPriceMultiplier(),
                        "active",          s.isActive()))
                .toList());
    }

    public record SeasonalPricingRequest(
            @NotBlank @Size(max = 100) String name,
            @NotNull LocalDate startDate,
            @NotNull LocalDate endDate,
            @NotNull @DecimalMin("0.1") @DecimalMax("10.0") BigDecimal priceMultiplier) {}

    @PostMapping("/room-types/{roomTypeId}/seasonal-pricing")
    @Transactional
    public ResponseEntity<Map<String, Object>> createSeasonalPricing(
            @PathVariable Long roomTypeId,
            @Valid @RequestBody SeasonalPricingRequest req) {

        RoomType rt = resolveRoomType(roomTypeId, currentUser());
        if (!req.endDate().isAfter(req.startDate())) {
            throw new BusinessException("endDate debe ser posterior a startDate");
        }

        SeasonalPricing sp = SeasonalPricing.builder()
                .roomType(rt)
                .name(req.name())
                .startDate(req.startDate())
                .endDate(req.endDate())
                .priceMultiplier(req.priceMultiplier())
                .active(true)
                .build();

        seasonalPricingRepository.save(sp);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("id", sp.getId(), "name", sp.getName()));
    }

    @PutMapping("/seasonal-pricing/{id}")
    @Transactional
    public ResponseEntity<Map<String, Object>> updateSeasonalPricing(
            @PathVariable Long id,
            @Valid @RequestBody SeasonalPricingRequest req) {

        SeasonalPricing sp = seasonalPricingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("SeasonalPricing", id));
        resolveRoomType(sp.getRoomType().getId(), currentUser());

        if (!req.endDate().isAfter(req.startDate())) {
            throw new BusinessException("endDate debe ser posterior a startDate");
        }

        sp.setName(req.name());
        sp.setStartDate(req.startDate());
        sp.setEndDate(req.endDate());
        sp.setPriceMultiplier(req.priceMultiplier());
        seasonalPricingRepository.save(sp);

        return ResponseEntity.ok(Map.of("id", sp.getId(), "name", sp.getName()));
    }

    @DeleteMapping("/seasonal-pricing/{id}")
    @Transactional
    public ResponseEntity<Void> deleteSeasonalPricing(@PathVariable Long id) {
        SeasonalPricing sp = seasonalPricingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("SeasonalPricing", id));
        resolveRoomType(sp.getRoomType().getId(), currentUser());
        sp.setActive(false);
        seasonalPricingRepository.save(sp);
        return ResponseEntity.noContent().build();
    }
}
