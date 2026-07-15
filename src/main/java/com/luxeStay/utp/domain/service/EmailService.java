package com.luxeStay.utp.domain.service;

import com.luxeStay.utp.domain.entity.Booking;

public interface EmailService {
    /** Notifica al huésped que su reserva fue creada y está pendiente de pago. */
    void sendBookingCreated(Booking booking);
    /** Notifica al huésped que su reserva fue confirmada (pago recibido, QR disponible). */
    void sendBookingConfirmation(Booking booking);
}
