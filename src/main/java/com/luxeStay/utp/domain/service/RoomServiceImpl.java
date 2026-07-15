package com.luxeStay.utp.domain.service;

import com.luxeStay.utp.application.dto.room.RoomResponse;
import com.luxeStay.utp.application.dto.room.RoomSearchRequest;
import com.luxeStay.utp.domain.entity.Room;
import com.luxeStay.utp.domain.entity.RoomImage;
import com.luxeStay.utp.domain.enumerate.BookingType;
import com.luxeStay.utp.domain.repository.BookingRepository;
import com.luxeStay.utp.domain.repository.RoomRepository;
import com.luxeStay.utp.infrastructure.exception.ResourceNotFoundException;
import com.luxeStay.utp.infrastructure.mapper.RoomMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class RoomServiceImpl implements RoomService {

    private final RoomRepository    roomRepository;
    private final BookingRepository bookingRepository;
    private final RoomMapper        roomMapper;

    @Override
    @Transactional(readOnly = true)
    public List<RoomResponse> searchAvailable(RoomSearchRequest req) {
        if (req.checkOut() != null && !req.checkOut().isAfter(req.checkIn())) {
            throw new com.luxeStay.utp.infrastructure.exception.BusinessException(
                    "La fecha de check-out debe ser posterior al check-in");
        }

        int guests       = req.guests()       != null ? req.guests()       : 1;
        boolean velocity = req.velocityOnly() != null ? req.velocityOnly() : false;

        List<RoomResponse> results = roomRepository.findAvailableRooms(
                req.checkIn(),
                req.checkOut() != null ? req.checkOut() : req.checkIn().plusDays(1),
                guests,
                req.category(),
                req.maxPriceNight() != null
                        ? BigDecimal.valueOf(req.maxPriceNight()) : null,
                velocity,
                // Nunca null: PostgreSQL no puede inferir el tipo de un parámetro null en LOWER() (error lower(bytea))
                req.location() != null ? req.location().trim() : ""
        ).stream()
                .map(this::toResponse)
                .toList();

        if ("price_desc".equals(req.sortBy())) {
            return results.stream()
                    .sorted(Comparator.comparing(RoomResponse::basePriceNight).reversed())
                    .toList();
        }
        if ("rating".equals(req.sortBy())) {
            return results.stream()
                    .sorted(Comparator.comparing(
                            r -> r.starRating() != null ? r.starRating() : 0,
                            Comparator.reverseOrder()))
                    .toList();
        }
        return results;
    }

    @Override
    @Transactional(readOnly = true)
    public RoomResponse findById(Long roomId) {
        Room room = roomRepository.findById(roomId)
                .orElseThrow(() -> new ResourceNotFoundException("Habitación", roomId));
        return toResponse(room);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean checkAvailability(Long roomId, LocalDate checkIn, LocalDate checkOut,
                                      BookingType bookingType, LocalTime checkInTime, LocalTime checkOutTime) {
        if (!roomRepository.existsById(roomId)) {
            throw new ResourceNotFoundException("Habitación", roomId);
        }
        return !bookingRepository.existsConflict(roomId, checkIn, checkOut, bookingType, checkInTime, checkOutTime, BookingType.HOURLY);
    }

    @Override
    @Transactional(readOnly = true)
    public List<RoomResponse> findSimilar(Long roomId, int limit) {
        Room room = roomRepository.findById(roomId)
                .orElseThrow(() -> new ResourceNotFoundException("Habitación", roomId));
        return roomRepository.findSimilar(
                        room.getRoomType().getCategory(),
                        roomId,
                        PageRequest.of(0, limit))
                .stream()
                .map(this::toResponse)
                .toList();
    }

    private RoomResponse toResponse(Room room) {
        List<String> amenities = room.getRoomType().getAmenities().stream()
                .map(rta -> rta.getAmenity().getName())
                .toList();

        List<String> tags = room.getRoomType().getTags().stream()
                .map(tag -> tag.getTag().getDisplayName())
                .toList();

        String description = room.getRoomType().getDescription();

        List<String> images = room.getRoomType().getImages().stream()
                .sorted(Comparator.comparingInt(img -> img.getDisplayOrder()))
                .map(RoomImage::getImageUrl)
                .toList();

        return roomMapper.toDto(room, amenities, tags, description, images);
    }
}
