package com.luxeStay.utp.domain.service;

import com.luxeStay.utp.application.dto.room.RoomResponse;
import com.luxeStay.utp.application.dto.room.RoomSearchRequest;
import com.luxeStay.utp.domain.entity.Room;
import com.luxeStay.utp.domain.repository.RoomRepository;
import com.luxeStay.utp.infrastructure.exception.ResourceNotFoundException;
import com.luxeStay.utp.infrastructure.mapper.RoomMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class RoomServiceImpl implements RoomService {

    private final RoomRepository roomRepository;
    private final RoomMapper     roomMapper;

    @Override
    @Transactional(readOnly = true)
    public List<RoomResponse> searchAvailable(RoomSearchRequest req) {
        if (req.checkOut() != null && !req.checkOut().isAfter(req.checkIn())) {
            throw new com.luxeStay.utp.infrastructure.exception.BusinessException(
                    "La fecha de check-out debe ser posterior al check-in");
        }

        int guests       = req.guests()       != null ? req.guests()       : 1;
        boolean velocity = req.velocityOnly() != null ? req.velocityOnly() : false;

        return roomRepository.findAvailableRooms(
                req.checkIn(),
                req.checkOut() != null ? req.checkOut() : req.checkIn().plusDays(1),
                guests,
                req.category(),
                req.maxPriceNight() != null
                        ? java.math.BigDecimal.valueOf(req.maxPriceNight()) : null,
                velocity
        ).stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public RoomResponse findById(Long roomId) {
        Room room = roomRepository.findById(roomId)
                .orElseThrow(() -> new ResourceNotFoundException("Habitación", roomId));
        return toResponse(room);
    }

    private RoomResponse toResponse(Room room) {
        List<String> amenities = room.getRoomType().getAmenities().stream()
                .map(rta -> rta.getAmenity().getName())
                .toList();

        List<String> tags = room.getRoomType().getTags().stream()
                .map(tag -> tag.getTag().getDisplayName())
                .toList();

        return roomMapper.toDto(room, amenities, tags);
    }
}
