package com.luxeStay.utp.application.dto.booking;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record GuestDetailRequest(

        @NotBlank(message = "El nombre es requerido")
        String firstName,

        @NotBlank(message = "El apellido es requerido")
        String lastName,

        @NotBlank(message = "El email del huésped es requerido")
        @Email(message = "Formato de email inválido")
        String email,

        @NotBlank(message = "El teléfono es requerido")
        String phone,

        boolean saveForFuture
) {}
