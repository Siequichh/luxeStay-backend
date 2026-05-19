package com.luxeStay.utp.application.dto.admin;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Cuerpo de la petición para creación de usuario por administrador.
 * Permite especificar un rol (ADMIN o HOTEL_MANAGER).
 */
public record AdminCreateUserRequest(

        @NotBlank(message = "El nombre completo es requerido")
        @Size(min = 3, max = 120)
        String fullName,

        @NotBlank(message = "El email es requerido")
        @Email(message = "Formato de email inválido")
        String email,

        @NotBlank(message = "La contraseña es requerida")
        @Size(min = 8, message = "Mínimo 8 caracteres")
        @Pattern(
                regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d).+$",
                message = "La contraseña debe tener mayúscula, minúscula y número"
        )
        String password,

        @Pattern(regexp = "^\\+?[0-9\\s\\-]{7,20}$", message = "Formato de teléfono inválido")
        String phone,

        // ADMIN or HOTEL_MANAGER
        @NotBlank(message = "El rol es requerido")
        String role
) {}
