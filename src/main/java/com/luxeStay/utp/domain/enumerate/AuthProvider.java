package com.luxeStay.utp.domain.enumerate;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum AuthProvider implements DisplayableEnum {
    LOCAL("01", "Email y Contraseña", true),
    GOOGLE("02", "Google OAuth2", true);

    private final String code;
    private final String displayName;
    private final boolean available;
}
