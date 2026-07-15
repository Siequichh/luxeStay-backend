package com.luxeStay.utp.application.dto.roomtype;

import com.luxeStay.utp.domain.entity.RoomImage;
import com.luxeStay.utp.domain.entity.RoomType;

import java.math.BigDecimal;
import java.util.List;

public record RoomTypeResponse(
        Long        id,
        Long        hotelId,
        String      hotelName,
        String      name,
        String      category,
        String      categoryDisplay,
        String      description,
        Short       maxGuests,
        BigDecimal  areaSqm,
        BigDecimal  basePriceNight,
        BigDecimal  basePriceHour,
        boolean     allowsVelocity,
        String      thumbnailUrl,
        boolean     active,
        List<String> amenities,
        List<String> images,
        int         roomCount
) {
    public static RoomTypeResponse from(RoomType rt) {
        String thumbnail = rt.getThumbnailUrl();
        if (thumbnail == null) {
            thumbnail = rt.getImages().stream()
                    .filter(RoomImage::isPrimary)
                    .map(RoomImage::getImageUrl)
                    .findFirst()
                    .orElse(null);
        }
        return new RoomTypeResponse(
                rt.getId(),
                rt.getHotel().getId(),
                rt.getHotel().getName(),
                rt.getName(),
                rt.getCategory().name(),
                rt.getCategory().getDisplayName(),
                rt.getDescription(),
                rt.getMaxGuests(),
                rt.getAreaSqm(),
                rt.getBasePriceNight(),
                rt.getBasePriceHour(),
                rt.isAllowsVelocity(),
                thumbnail,
                rt.isActive(),
                rt.getAmenities().stream()
                        .map(a -> a.getAmenity().getName())
                        .toList(),
                rt.getImages().stream()
                        .sorted(java.util.Comparator.comparingInt(i -> i.getDisplayOrder()))
                        .map(RoomImage::getImageUrl)
                        .toList(),
                rt.getRooms().size()
        );
    }
}
