package com.luxeStay.utp.application.dto.hotel;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record CreateHotelRequest(

        @NotBlank @Size(max = 200)
        String name,

        @NotBlank
        String description,

        @NotBlank @Size(max = 300)
        String address,

        /** Código RENIEC de 6 dígitos del distrito donde se ubica el hotel. */
        @NotBlank @Pattern(regexp = "^\\d{6}$", message = "El código RENIEC debe tener exactamente 6 dígitos")
        String reniecCode,

        @Min(1) @Max(5)
        Short starRating,

        /** Coordenadas del hotel para el mapa (copiar de Google Maps). Opcionales. */
        @DecimalMin(value = "-90")  @DecimalMax(value = "90")
        BigDecimal latitude,

        @DecimalMin(value = "-180") @DecimalMax(value = "180")
        BigDecimal longitude,

        /** IANA timezone. Por defecto America/Lima. */
        String timezone
) {
    public String timezoneOrDefault() {
        return (timezone == null || timezone.isBlank()) ? "America/Lima" : timezone;
    }
}
