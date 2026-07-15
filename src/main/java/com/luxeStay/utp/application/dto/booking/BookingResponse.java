package com.luxeStay.utp.application.dto.booking;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;

public record BookingResponse(
        Long id,
        String referenceCode,
        String status,
        String bookingType,
        LocalDate checkInDate,
        LocalDate checkOutDate,
        LocalTime checkInTime,
        LocalTime checkOutTime,
        int numGuests,
        int numChildren,
        BigDecimal baseAmount,
        BigDecimal serviceFee,
        BigDecimal taxes,
        BigDecimal totalAmount,
        String currency,
        String roomNumber,
        String roomTypeName,
        String hotelName,
        String guestName,
        String guestEmail,
        String guestPhone,
        LocalDateTime createdAt,
        OffsetDateTime freeCancellationUntil,
        boolean qrAvailable
) {}
