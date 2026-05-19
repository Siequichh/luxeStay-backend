package com.luxeStay.utp.domain.enumerate;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum BookingType implements DisplayableEnum {
    NIGHTLY("01", "Por Noche", true),
    HOURLY("02", "Luxe Velocity — Por Horas", true);

    private final String code;
    private final String displayName;
    private final boolean available;
}
