package com.luxeStay.utp.domain.enumerate;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum BookingStatus implements DisplayableEnum {
    PENDING("01", "Pendiente", true),
    CONFIRMED("02", "Confirmada", true),
    CANCELLED("03", "Cancelada", true),
    COMPLETED("04", "Completada", true),
    NO_SHOW("05", "No Se Presentó", true);

    private final String code;
    private final String displayName;
    private final boolean available;
}
