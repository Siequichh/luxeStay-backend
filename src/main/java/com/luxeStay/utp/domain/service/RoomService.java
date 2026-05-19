package com.luxeStay.utp.domain.service;

import com.luxeStay.utp.application.dto.room.RoomResponse;
import com.luxeStay.utp.application.dto.room.RoomSearchRequest;

import java.util.List;

public interface RoomService {

    List<RoomResponse> searchAvailable(RoomSearchRequest request);

    RoomResponse findById(Long roomId);
}
