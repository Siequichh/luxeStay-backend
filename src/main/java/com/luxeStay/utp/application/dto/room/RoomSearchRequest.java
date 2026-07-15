package com.luxeStay.utp.application.dto.room;

import com.luxeStay.utp.domain.enumerate.RoomCategory;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

public record RoomSearchRequest(

        @NotNull(message = "La fecha de check-in es requerida")
        @FutureOrPresent(message = "La fecha de check-in no puede ser en el pasado")
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        LocalDate checkIn,

        @NotNull(message = "La fecha de check-out es requerida")
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        LocalDate checkOut,

        @Min(value = 1, message = "Debe haber al menos 1 huésped")
        Integer guests,

        /** Filtro opcional por categoría de habitación */
        RoomCategory category,

        /** Filtro opcional: precio máximo por noche (PEN) */
        Double maxPriceNight,

        /** Opcional: incluir habitaciones que soportan Luxe Velocity (reservas por hora) */
        Boolean velocityOnly,

        /** Filtro opcional: nombre de distrito, provincia o departamento (match parcial) */
        String location,

        /** Ordenamiento: price_asc (defecto), price_desc, rating */
        String sortBy
) {}
