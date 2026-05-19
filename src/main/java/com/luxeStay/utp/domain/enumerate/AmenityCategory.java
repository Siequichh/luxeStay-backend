package com.luxeStay.utp.domain.enumerate;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum AmenityCategory implements DisplayableEnum {
    CONNECTIVITY("01", "Conectividad", true),
    FOOD("02", "Alimentación", true),
    WELLNESS("03", "Bienestar", true),
    ENTERTAINMENT("04", "Entretenimiento", true),
    COMFORT("05", "Confort", true),
    SERVICE("06", "Servicio", true);

    private final String code;
    private final String displayName;
    private final boolean available;
}
