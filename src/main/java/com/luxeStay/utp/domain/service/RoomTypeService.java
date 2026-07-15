package com.luxeStay.utp.domain.service;

import com.luxeStay.utp.application.dto.roomtype.RoomTypeRequest;
import com.luxeStay.utp.application.dto.roomtype.RoomTypeResponse;
import com.luxeStay.utp.domain.entity.User;

import java.util.List;

public interface RoomTypeService {
    List<RoomTypeResponse> listByHotel(Long hotelId, User caller);
    RoomTypeResponse create(Long hotelId, RoomTypeRequest req, User caller);
    RoomTypeResponse update(Long roomTypeId, RoomTypeRequest req, User caller);
    void deactivate(Long roomTypeId, User caller);
}
