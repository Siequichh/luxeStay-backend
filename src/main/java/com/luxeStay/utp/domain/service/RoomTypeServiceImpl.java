package com.luxeStay.utp.domain.service;

import com.luxeStay.utp.application.dto.roomtype.RoomTypeRequest;
import com.luxeStay.utp.application.dto.roomtype.RoomTypeResponse;
import com.luxeStay.utp.domain.entity.*;
import com.luxeStay.utp.domain.enumerate.UserRole;
import com.luxeStay.utp.domain.repository.*;
import com.luxeStay.utp.infrastructure.exception.BusinessException;
import com.luxeStay.utp.infrastructure.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class RoomTypeServiceImpl implements RoomTypeService {

    private final RoomTypeRepository roomTypeRepository;
    private final HotelRepository    hotelRepository;
    private final AmenityRepository  amenityRepository;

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

    private RoomType resolveOwned(Long roomTypeId, User caller) {
        RoomType rt = roomTypeRepository.findById(roomTypeId)
                .orElseThrow(() -> new ResourceNotFoundException("RoomType", roomTypeId));
        resolveHotel(rt.getHotel().getId(), caller);
        return rt;
    }

    @Override
    @Transactional(readOnly = true)
    public List<RoomTypeResponse> listByHotel(Long hotelId, User caller) {
        resolveHotel(hotelId, caller);
        return roomTypeRepository.findByHotelId(hotelId).stream()
                .map(RoomTypeResponse::from)
                .toList();
    }

    @Override
    @Transactional
    public RoomTypeResponse create(Long hotelId, RoomTypeRequest req, User caller) {
        Hotel hotel = resolveHotel(hotelId, caller);

        if (req.allowsVelocity() && req.basePriceHour() == null) {
            throw new BusinessException("basePriceHour es requerido cuando allowsVelocity=true");
        }

        RoomType rt = RoomType.builder()
                .hotel(hotel)
                .name(req.name())
                .category(req.category())
                .description(req.description())
                .maxGuests(req.maxGuests())
                .areaSqm(req.areaSqm())
                .basePriceNight(req.basePriceNight())
                .basePriceHour(req.basePriceHour())
                .allowsVelocity(req.allowsVelocity())
                .active(true)
                .build();

        applyAmenities(rt, req.amenityIds());
        applyImages(rt, req.imageUrls(), req.primaryImageIndex());

        roomTypeRepository.save(rt);
        return RoomTypeResponse.from(rt);
    }

    @Override
    @Transactional
    public RoomTypeResponse update(Long roomTypeId, RoomTypeRequest req, User caller) {
        RoomType rt = resolveOwned(roomTypeId, caller);

        if (req.allowsVelocity() && req.basePriceHour() == null) {
            throw new BusinessException("basePriceHour es requerido cuando allowsVelocity=true");
        }

        rt.setName(req.name());
        rt.setCategory(req.category());
        rt.setDescription(req.description());
        rt.setMaxGuests(req.maxGuests());
        rt.setAreaSqm(req.areaSqm());
        rt.setBasePriceNight(req.basePriceNight());
        rt.setBasePriceHour(req.basePriceHour());
        rt.setAllowsVelocity(req.allowsVelocity());

        rt.getAmenities().clear();
        applyAmenities(rt, req.amenityIds());

        rt.getImages().clear();
        applyImages(rt, req.imageUrls(), req.primaryImageIndex());

        roomTypeRepository.save(rt);
        return RoomTypeResponse.from(rt);
    }

    @Override
    @Transactional
    public void deactivate(Long roomTypeId, User caller) {
        RoomType rt = resolveOwned(roomTypeId, caller);
        rt.setActive(false);
        roomTypeRepository.save(rt);
    }

    private void applyAmenities(RoomType rt, List<Long> amenityIds) {
        if (amenityIds == null || amenityIds.isEmpty()) return;
        amenityRepository.findAllByIdIn(amenityIds).forEach(amenity ->
                rt.getAmenities().add(RoomTypeAmenity.builder()
                        .id(new RoomTypeAmenityId())
                        .roomType(rt)
                        .amenity(amenity)
                        .build()));
    }

    private void applyImages(RoomType rt, List<String> urls, Integer primaryIndex) {
        if (urls == null || urls.isEmpty()) return;
        int primary = (primaryIndex != null) ? primaryIndex : 0;
        for (int i = 0; i < urls.size(); i++) {
            boolean isPrimary = (i == primary);
            RoomImage img = RoomImage.builder()
                    .roomType(rt)
                    .imageUrl(urls.get(i))
                    .displayOrder((short) i)
                    .primary(isPrimary)
                    .build();
            rt.getImages().add(img);
            if (isPrimary) rt.setThumbnailUrl(urls.get(i));
        }
    }
}
