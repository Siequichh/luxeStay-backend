package com.luxeStay.utp.domain.service;

import com.luxeStay.utp.application.dto.booking.BookingRequest;
import com.luxeStay.utp.application.dto.booking.BookingResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface BookingService {

    BookingResponse create(BookingRequest request, String userEmail);

    BookingResponse findById(Long bookingId, String userEmail);

    BookingResponse findByReferenceCode(String referenceCode, String userEmail);

    Page<BookingResponse> findByUser(String userEmail, Pageable pageable);

    BookingResponse cancel(Long bookingId, String userEmail);

    /** Admin: todas las reservas */
    Page<BookingResponse> findAll(Pageable pageable);

    /** Admin: obtener cualquier reserva sin verificar propiedad */
    BookingResponse findByIdAdmin(Long bookingId);
}
