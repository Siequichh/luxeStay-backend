package com.luxeStay.utp.domain.service;

import com.luxeStay.utp.domain.entity.Booking;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmailServiceImpl implements EmailService {

    private final JavaMailSender mailSender;
    private final QrCodeService  qrCodeService;

    @Value("${spring.mail.username:}")
    private String from;

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    @Override
    @Async
    public void sendBookingCreated(Booking booking) {
        sendMail(booking,
                "Reserva registrada — " + booking.getReferenceCode() + " | LuxeStay",
                "Reserva registrada",
                "Tu reserva ha sido registrada. Completa el pago para confirmarla.",
                "Total a pagar",
                false);
    }

    @Override
    @Async
    public void sendBookingConfirmation(Booking booking) {
        sendMail(booking,
                "Reserva confirmada — " + booking.getReferenceCode() + " | LuxeStay",
                "Reserva confirmada",
                "Tu reserva ha sido confirmada. Presenta tu QR al llegar al hotel.",
                "Total pagado",
                true);
    }

    private void sendMail(Booking booking, String subject, String emailTitle, String statusText, String totalLabel, boolean includeQr) {
        if (from == null || from.isBlank()) {
            log.info("Email no configurado — omitiendo para reserva {}", booking.getReferenceCode());
            return;
        }
        try {
            String html = loadTemplate(booking, emailTitle, statusText, totalLabel, includeQr);
            String to = booking.getGuestDetail() != null
                    ? booking.getGuestDetail().getEmail()
                    : booking.getUser().getEmail();

            var msg = mailSender.createMimeMessage();
            // multipart=true requerido para adjuntar la imagen inline del QR
            var helper = new MimeMessageHelper(msg, true, "UTF-8");
            helper.setFrom(from);
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(html, true);
            if (includeQr) {
                var qr = qrCodeService.getOrCreate(booking);
                byte[] png = qrCodeService.generatePng(qr.getToken());
                helper.addInline("qrCode", new ByteArrayResource(png), "image/png");
            }
            mailSender.send(msg);
            log.info("Email enviado a {} — asunto: {}", to, subject);
        } catch (Exception e) {
            // ponytail: best-effort, no rompe la reserva
            log.warn("No se pudo enviar email: {}", e.getMessage());
        }
    }

    private String loadTemplate(Booking booking, String emailTitle, String statusText, String totalLabel, boolean includeQr) throws IOException {
        var resource = new ClassPathResource("templates/booking-confirmation.html");
        String html = resource.getContentAsString(StandardCharsets.UTF_8);

        String qrBlock = includeQr ? """
                <div class="qr-block">
                  <p class="qr-label">Tu código QR de check-in</p>
                  <img src="cid:qrCode" alt="Código QR" width="180" height="180" />
                </div>
                """ : "";

        String guestName = booking.getGuestDetail() != null
                ? booking.getGuestDetail().getFirstName() + " " + booking.getGuestDetail().getLastName()
                : booking.getUser().getFullName();

        String checkOut = booking.getCheckOutDate() != null
                ? booking.getCheckOutDate().format(DATE_FMT)
                : (booking.getCheckOutTime() != null ? booking.getCheckOutTime().toString() : "—");

        return html
                .replace("{{emailTitle}}",    emailTitle)
                .replace("{{statusText}}",    statusText)
                .replace("{{totalLabel}}",    totalLabel)
                .replace("{{qrBlock}}",       qrBlock)
                .replace("{{guestName}}",     guestName)
                .replace("{{referenceCode}}", booking.getReferenceCode())
                .replace("{{hotelName}}",     booking.getRoom().getHotel().getName())
                .replace("{{roomType}}",      booking.getRoomType().getName())
                .replace("{{roomNumber}}",    booking.getRoom().getRoomNumber())
                .replace("{{checkIn}}",       booking.getCheckInDate() != null
                        ? booking.getCheckInDate().format(DATE_FMT)
                        : (booking.getCheckInTime() != null ? booking.getCheckInTime().toString() : "—"))
                .replace("{{checkOut}}",      checkOut)
                .replace("{{guests}}",        String.valueOf(booking.getNumGuests()))
                .replace("{{bookingType}}",   booking.getBookingType().name().equals("NIGHTLY") ? "Por noche" : "Luxe Velocity")
                .replace("{{total}}",         booking.getTotalAmount().toPlainString());
    }
}
