package com.luxeStay.utp.application.dto.roomtype;

import com.luxeStay.utp.domain.enumerate.RoomCategory;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.util.List;

public record RoomTypeRequest(

        @NotBlank @Size(max = 100)
        String name,

        @NotNull
        RoomCategory category,

        @NotBlank
        String description,

        @NotNull @Min(1) @Max(10)
        Short maxGuests,

        @NotNull @DecimalMin("1.00")
        BigDecimal areaSqm,

        @NotNull @DecimalMin("0.01")
        BigDecimal basePriceNight,

        /** Requerido cuando allowsVelocity = true. */
        BigDecimal basePriceHour,

        boolean allowsVelocity,

        /** IDs del catálogo de amenidades. */
        List<Long> amenityIds,

        /** URLs ya subidas vía POST /manager/images. */
        List<String> imageUrls,

        /** Índice (0-based) dentro de imageUrls que será la imagen primaria. Por defecto 0. */
        Integer primaryImageIndex
) {}
