package com.luxeStay.utp.domain.service;

import com.luxeStay.utp.domain.entity.Booking;
import com.luxeStay.utp.domain.entity.Notification;
import com.luxeStay.utp.domain.entity.Room;
import com.luxeStay.utp.domain.enumerate.BookingStatus;
import com.luxeStay.utp.domain.enumerate.BookingType;
import com.luxeStay.utp.domain.enumerate.NotificationType;
import com.luxeStay.utp.domain.enumerate.RoomStatus;
import com.luxeStay.utp.domain.repository.BookingRepository;
import com.luxeStay.utp.domain.repository.NotificationRepository;
import com.luxeStay.utp.domain.repository.RoomRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Marca como COMPLETED las reservas CONFIRMED cuyo checkout ya pasó — sin esto,
 * el gestor tendría que completar cada reserva a mano, y el huésped nunca vería
 * habilitado el botón de "Dejar reseña" (gateado por status == COMPLETED).
 * La habitación pasa a CLEANING igual que en el flujo manual — volver a AVAILABLE
 * queda a criterio del hotel (housekeeping confirma que ya se limpió).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BookingCompletionScheduler {

    private final BookingRepository      bookingRepository;
    private final RoomRepository         roomRepository;
    private final NotificationRepository notificationRepository;

    @Scheduled(fixedRate = 15 * 60 * 1000) // cada 15 minutos
    @Transactional
    public void completePastBookings() {
        LocalDate today = LocalDate.now();
        LocalDateTime now = LocalDateTime.now();

        for (Booking booking : bookingRepository.findByStatus(BookingStatus.CONFIRMED)) {
            if (!checkoutHasPassed(booking, today, now)) continue;

            booking.setStatus(BookingStatus.COMPLETED);
            bookingRepository.save(booking);

            Room room = booking.getRoom();
            room.setStatus(RoomStatus.CLEANING);
            roomRepository.save(room);

            notificationRepository.save(Notification.builder()
                    .user(booking.getUser())
                    .type(NotificationType.REMINDER)
                    .title("¡Gracias por tu estadía!")
                    .message("Tu reserva " + booking.getReferenceCode() + " finalizó. Cuéntanos cómo te fue dejando una reseña en Mis Reservas.")
                    .referenceId(booking.getId())
                    .build());

            log.info("Reserva {} auto-completada (checkout pasado)", booking.getReferenceCode());
        }
    }

    private boolean checkoutHasPassed(Booking booking, LocalDate today, LocalDateTime now) {
        if (booking.getBookingType() == BookingType.HOURLY) {
            return LocalDateTime.of(booking.getCheckInDate(), booking.getCheckOutTime()).isBefore(now);
        }
        return !booking.getCheckOutDate().isAfter(today);
    }
}
