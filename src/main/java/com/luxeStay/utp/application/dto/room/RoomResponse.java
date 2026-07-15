package com.luxeStay.utp.application.dto.room;

import java.math.BigDecimal;
import java.util.List;

public record RoomResponse(
        Long roomId,
        String roomNumber,
        Integer floor,
        String status,
        Long roomTypeId,
        String roomTypeName,
        String category,
        String categoryDisplay,
        Integer maxGuests,
        BigDecimal areaSqm,
        BigDecimal basePriceNight,
        BigDecimal basePriceHour,
        boolean allowsVelocity,
        String thumbnailUrl,
        Long hotelId,
        String hotelName,
        String hotelDistrict,
        String hotelAddress,
        BigDecimal latitude,
        BigDecimal longitude,
        Integer starRating,
        List<String> amenities,
        List<String> tags,
        String description,
        List<String> images
) {}
