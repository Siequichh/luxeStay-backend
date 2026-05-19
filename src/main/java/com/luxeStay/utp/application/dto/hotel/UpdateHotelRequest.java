package com.luxeStay.utp.application.dto.hotel;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Campos actualizables por un HOTEL_MANAGER (o ADMIN) sobre un hotel.
 * Todos son opcionales — solo se aplican los campos que no son null.
 *
 * La ubicación se expresa como un código RENIEC de 6 dígitos (p.ej. "150131").
 * El backend lo resuelve a ubigeo_id mediante UbigeoRepository.
 */
public record UpdateHotelRequest(

        @Size(max = 200)
        String name,

        String description,

        @Size(max = 300)
        String address,

        /** Código RENIEC de 6 dígitos: DDPPZZ (Departamento-Provincia-Distrito). */
        @Pattern(regexp = "^\\d{6}$", message = "El código RENIEC debe tener exactamente 6 dígitos")
        String reniecCode,

        @Min(1) @Max(5)
        Short starRating
) {}
