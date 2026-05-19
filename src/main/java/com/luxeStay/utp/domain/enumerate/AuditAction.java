package com.luxeStay.utp.domain.enumerate;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum AuditAction implements DisplayableEnum {
    CREATE("01", "Creación", true),
    UPDATE("02", "Actualización", true),
    DELETE("03", "Eliminación", true),
    LOGIN("04", "Inicio de Sesión", true),
    LOGOUT("05", "Cierre de Sesión", true),
    REGISTER("06", "Registro", true),
    BOOKING_CREATE("07", "Reserva Creada", true),
    BOOKING_CANCEL("08", "Reserva Cancelada", true),
    PAYMENT_COMPLETE("09", "Pago Completado", true),
    PASSWORD_RESET("10", "Restablecimiento de Contraseña", true);

    private final String code;
    private final String displayName;
    private final boolean available;
}
