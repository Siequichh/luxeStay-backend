package com.luxeStay.utp.domain.enumerate;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum VelocityStatus implements DisplayableEnum {
    AVAILABLE("01", "Disponible", true),
    OCCUPIED("02", "Ocupado", true),
    RESERVED("03", "Reservado", true),
    BLOCKED("04", "Bloqueado", true);

    private final String code;
    private final String displayName;
    private final boolean available;
}
