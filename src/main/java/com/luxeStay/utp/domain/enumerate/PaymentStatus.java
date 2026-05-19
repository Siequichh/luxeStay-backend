package com.luxeStay.utp.domain.enumerate;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum PaymentStatus implements DisplayableEnum {
    PENDING("01", "Pendiente", true),
    PROCESSING("02", "Procesando", true),
    COMPLETED("03", "Completado", true),
    FAILED("04", "Fallido", true),
    REFUNDED("05", "Reembolsado", true);

    private final String code;
    private final String displayName;
    private final boolean available;
}
