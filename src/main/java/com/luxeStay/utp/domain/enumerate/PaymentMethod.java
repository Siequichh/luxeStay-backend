package com.luxeStay.utp.domain.enumerate;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum PaymentMethod implements DisplayableEnum {
    CREDIT_CARD("01", "Tarjeta de Crédito", true),
    DEBIT_CARD("02", "Tarjeta de Débito", true),
    PAYPAL("03", "PayPal", true),
    STRIPE("04", "Stripe", true),
    BANK_TRANSFER("05", "Transferencia Bancaria", true),
    CASH("06", "Efectivo (presencial)", true),
    YAPE("07", "Yape", true);

    private final String code;
    private final String displayName;
    private final boolean available;
}
