package com.luxeStay.utp.application.dto.room;

import com.luxeStay.utp.domain.entity.Room;

public record RoomAdminResponse(
        Long   id,
        Long   hotelId,
        String hotelName,
        Long   roomTypeId,
        String roomTypeName,
        String roomNumber,
        Short  floor,
        String status,
        String statusDisplay,
        boolean active,
        String notes
) {
    public static RoomAdminResponse from(Room r) {
        return new RoomAdminResponse(
                r.getId(),
                r.getHotel().getId(),
                r.getHotel().getName(),
                r.getRoomType().getId(),
                r.getRoomType().getName(),
                r.getRoomNumber(),
                r.getFloor(),
                r.getStatus().getCode(),
                r.getStatus().getDisplayName(),
                r.isActive(),
                r.getNotes()
        );
    }
}
