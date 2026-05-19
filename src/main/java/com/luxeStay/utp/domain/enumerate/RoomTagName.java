package com.luxeStay.utp.domain.enumerate;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum RoomTagName implements DisplayableEnum {
    POPULAR("01", "Popular", true),
    ECO_CERTIFIED("02", "Eco Certificado", true),
    TRENDING("03", "Tendencia", true),
    FIRMA("04", "Firma", true),
    BEST_VALUE("05", "Mejor Precio", true),
    NEW("06", "Nuevo", true);

    private final String code;
    private final String displayName;
    private final boolean available;
}
