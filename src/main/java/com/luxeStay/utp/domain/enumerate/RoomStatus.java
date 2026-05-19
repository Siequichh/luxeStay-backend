package com.luxeStay.utp.domain.enumerate;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum RoomStatus implements DisplayableEnum {
    AVAILABLE("01", "Disponible", true),
    OCCUPIED("02", "Ocupada", true),
    MAINTENANCE("03", "En Mantenimiento", true),
    CLEANING("04", "En Limpieza", true);

    private final String code;
    private final String displayName;
    private final boolean available;
}
