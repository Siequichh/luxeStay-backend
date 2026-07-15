package com.luxeStay.utp.domain.service;

import com.luxeStay.utp.application.dto.room.RoomResponse;
import com.luxeStay.utp.application.dto.room.RoomSearchRequest;
import com.luxeStay.utp.domain.enumerate.BookingType;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public interface RoomService {

    List<RoomResponse> searchAvailable(RoomSearchRequest request);

    RoomResponse findById(Long roomId);

    List<RoomResponse> findSimilar(Long roomId, int limit);

    /** true si la habitación no tiene reservas CONFIRMED/PENDING que se solapen con el rango/horario dado. */
    boolean checkAvailability(Long roomId, LocalDate checkIn, LocalDate checkOut,
                               BookingType bookingType, LocalTime checkInTime, LocalTime checkOutTime);
}
