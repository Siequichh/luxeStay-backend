package com.luxeStay.utp.domain.enumerate;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * code  → stored in DB via UserRoleConverter (AttributeConverter, autoApply = true)
 * name() → used by Jackson for API serialization
 */
@Getter
@RequiredArgsConstructor
public enum UserRole implements DisplayableEnum {
    USER("01", "Huésped", true),
    HOTEL_MANAGER("02", "Gestor de Hotel", true),
    ADMIN("03", "Administrador", true);

    private final String code;
    private final String displayName;
    private final boolean available;
}
