package com.luxeStay.utp.application.dto.booking;

import com.luxeStay.utp.domain.enumerate.BookingType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.time.LocalTime;

public record BookingRequest(

        @NotNull(message = "El ID de habitación es requerido")
        Long roomId,

        @NotNull(message = "El tipo de reserva es requerido")
        BookingType bookingType,

        @NotNull(message = "La fecha de check-in es requerida")
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        LocalDate checkInDate,

        /** Requerido solo para reservas NIGHTLY */
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        LocalDate checkOutDate,

        /** Requerido solo para reservas HOURLY (Luxe Velocity) */
        LocalTime checkInTime,

        /** Requerido solo para reservas HOURLY (Luxe Velocity) */
        LocalTime checkOutTime,

        @Min(value = 1, message = "Debe haber al menos 1 huésped")
        @Max(value = 10, message = "Máximo 10 huéspedes por reserva")
        int numGuests,

        @Min(value = 0, message = "El número de niños no puede ser negativo")
        int numChildren,

        @Valid
        @NotNull(message = "Los datos del huésped son requeridos")
        GuestDetailRequest guestDetail
) {}
