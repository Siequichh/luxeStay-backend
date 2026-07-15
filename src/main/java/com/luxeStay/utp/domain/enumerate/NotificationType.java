package com.luxeStay.utp.domain.enumerate;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum NotificationType implements DisplayableEnum {
    BOOKING_CONFIRMED("01", "Reserva Confirmada", true),
    BOOKING_CANCELLED("02", "Reserva Cancelada", true),
    PAYMENT_COMPLETED("03", "Pago Completado", true),
    REMINDER("04", "Recordatorio", true),
    NEW_BOOKING("05", "Nueva Reserva", true);

    private final String code;
    private final String displayName;
    private final boolean available;
}
