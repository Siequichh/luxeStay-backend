package com.luxeStay.utp.domain.enumerate;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Room categories adapted to the reality of Peruvian hostales/hotels.
 * Replaces the original STANDARD|SUITE|PENTHOUSE from the DB proposal,
 * which did not reflect the actual market this platform targets.
 */
@Getter
@RequiredArgsConstructor
public enum RoomCategory implements DisplayableEnum {
    INDIVIDUAL("01", "Individual", true),       // 1 persona, cama simple
    DOBLE("02", "Doble", true),                 // 2 personas, 2 camas
    MATRIMONIAL("03", "Matrimonial", true),     // 2 personas, 1 cama doble/queen
    TRIPLE("04", "Triple", true),               // 3 personas
    FAMILIAR("05", "Familiar", true);           // 4 o más personas

    private final String code;
    private final String displayName;
    private final boolean available;
}
