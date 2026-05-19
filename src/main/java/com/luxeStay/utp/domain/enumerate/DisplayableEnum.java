package com.luxeStay.utp.domain.enumerate;

/**
 * Contrato para todos los enums de LuxeStay que necesitan un nombre legible
 * por humanos (display name) y un código estable para la serialización en la API.
 *
 * Ejemplo de uso:
 *   DisplayableEnum.fromCode(UserRole.class, "ADMIN") → UserRole.ADMIN
 */
public interface DisplayableEnum {

    String getCode();
    String getDisplayName();
    boolean isAvailable();

    /**
     * Fábrica segura: encuentra la constante enum por código, ignorando valores no disponibles.
     *
     * @throws IllegalArgumentException si el código no se encuentra o el valor no está disponible
     */
    static <E extends Enum<E> & DisplayableEnum> E fromCode(Class<E> enumClass, String code) {
        for (E e : enumClass.getEnumConstants()) {
            if (e.getCode().equals(code) && e.isAvailable()) {
                return e;
            }
        }
        throw new IllegalArgumentException(
                "Código inválido para " + enumClass.getSimpleName() + ": " + code
        );
    }
}
