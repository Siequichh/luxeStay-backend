package com.luxeStay.utp.infrastructure.controller;

import com.luxeStay.utp.domain.entity.Booking;
import com.luxeStay.utp.domain.entity.Notification;
import com.luxeStay.utp.domain.entity.Payment;
import com.luxeStay.utp.domain.entity.User;
import com.luxeStay.utp.domain.enumerate.BookingStatus;
import com.luxeStay.utp.domain.enumerate.NotificationType;
import com.luxeStay.utp.domain.enumerate.PaymentMethod;
import com.luxeStay.utp.domain.enumerate.PaymentStatus;
import com.luxeStay.utp.domain.repository.BookingRepository;
import com.luxeStay.utp.domain.repository.NotificationRepository;
import com.luxeStay.utp.domain.repository.PaymentRepository;
import com.luxeStay.utp.domain.repository.UserRepository;
import com.luxeStay.utp.domain.service.EmailService;
import com.luxeStay.utp.domain.service.QrCodeService;
import com.luxeStay.utp.infrastructure.exception.BusinessException;
import com.luxeStay.utp.infrastructure.exception.ResourceNotFoundException;
import com.mercadopago.MercadoPagoConfig;
import com.mercadopago.client.common.IdentificationRequest;
import com.mercadopago.client.payment.PaymentClient;
import com.mercadopago.client.payment.PaymentCreateRequest;
import com.mercadopago.client.payment.PaymentPayerRequest;
import com.mercadopago.client.preference.PreferenceBackUrlsRequest;
import com.mercadopago.client.preference.PreferenceClient;
import com.mercadopago.client.preference.PreferenceItemRequest;
import com.mercadopago.client.preference.PreferencePayerRequest;
import com.mercadopago.client.preference.PreferenceRequest;
import com.mercadopago.core.MPRequestOptions;
import com.mercadopago.net.MPSearchRequest;
import com.mercadopago.resources.preference.Preference;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/v1/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final BookingRepository      bookingRepository;
    private final UserRepository         userRepository;
    private final QrCodeService          qrCodeService;
    private final EmailService           emailService;
    private final NotificationRepository notificationRepository;
    private final PaymentRepository      paymentRepository;

    // ponytail: MercadoPagoConfig.setAccessToken es estado ESTÁTICO global del SDK — no hay
    // forma de tener dos clientes con credenciales distintas en simultáneo. Se fija el token
    // correcto justo antes de cada llamada según el flujo. Seguro para el patrón actual
    // (un usuario, llamadas secuenciales); bajo alta concurrencia real haría falta un
    // cliente MP por request en vez de configuración global.
    @Value("${mercadopago.access-token:}")
    private String mpToken;

    @Value("${mercadopago.test-access-token:}")
    private String mpTestToken;

    @Value("${app.frontend.base-url:http://localhost:5173}")
    private String frontendUrl;

    /**
     * Crea una Preference de MercadoPago Checkout Pro para la reserva.
     * Devuelve { preferenceId, initPoint } — el frontend redirige a initPoint.
     */
    @PostMapping("/preference")
    @Transactional
    public ResponseEntity<Map<String, String>> createPreference(
            @RequestBody Map<String, Long> body) {

        if (mpToken == null || mpToken.isBlank()) {
            log.warn("Intento de pago con MP_ACCESS_TOKEN vacío — configurar en .env");
            throw new BusinessException(
                    "El pago en línea no está disponible por el momento. "
                    + "Puedes pagar directamente en el hotel al hacer check-in.");
        }

        Long bookingId = body.get("bookingId");
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Reserva", bookingId));

        User caller = currentUser();
        if (!booking.getUser().getId().equals(caller.getId())) {
            throw new AccessDeniedException("No autorizado");
        }
        if (booking.getStatus() != BookingStatus.PENDING) {
            throw new BusinessException("La reserva ya fue procesada");
        }

        try {
            MercadoPagoConfig.setAccessToken(mpToken);

            PreferenceItemRequest item = PreferenceItemRequest.builder()
                    .id(booking.getReferenceCode())
                    .title("LuxeStay — " + booking.getRoomType().getName())
                    .quantity(1)
                    .unitPrice(booking.getTotalAmount())
                    .currencyId("PEN")
                    .build();

            String successUrl = frontendUrl + "/booking/confirmation/" + booking.getReferenceCode() + "?payment=success";
            String failureUrl = frontendUrl + "/booking/confirmation/" + booking.getReferenceCode() + "?payment=failure";

            String payerEmail = booking.getGuestDetail() != null
                    ? booking.getGuestDetail().getEmail()
                    : booking.getUser().getEmail();
            String payerName = booking.getGuestDetail() != null
                    ? booking.getGuestDetail().getFirstName()
                    : booking.getUser().getFullName();

            PreferenceRequest req = PreferenceRequest.builder()
                    .items(List.of(item))
                    .payer(PreferencePayerRequest.builder()
                            .email(payerEmail)
                            .name(payerName)
                            .build())
                    .externalReference(booking.getReferenceCode())
                    .backUrls(PreferenceBackUrlsRequest.builder()
                            .success(successUrl)
                            .failure(failureUrl)
                            .pending(failureUrl)
                            .build())
                    .build();

            Preference pref = new PreferenceClient().create(req);
            return ResponseEntity.ok(Map.of(
                    "preferenceId", pref.getId(),
                    "initPoint", pref.getSandboxInitPoint()
            ));
        } catch (com.mercadopago.exceptions.MPApiException e) {
            log.error("MP API error status={} body={}", e.getStatusCode(),
                      e.getApiResponse() != null ? e.getApiResponse().getContent() : "sin cuerpo");
            throw new BusinessException(
                "No se pudo iniciar el pago. Puedes pagar directamente en el hotel al hacer check-in.");
        } catch (Exception e) {
            log.error("Error creando preferencia MP ({}): {}", e.getClass().getSimpleName(), e.getMessage());
            throw new BusinessException(
                "No se pudo iniciar el pago. Puedes pagar directamente en el hotel al hacer check-in.");
        }
    }

    /**
     * Webhook IPN de MercadoPago → consulta pago → si approved → CONFIRMED + genera QR.
     * Sin URL pública en dev: el frontend usa GET /payments/{bookingId} para polling.
     */
    @PostMapping("/webhook")
    public ResponseEntity<Void> webhook(
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String id,
            @RequestBody(required = false) Map<String, Object> payload) {

        log.info("MP webhook type={} id={}", type, id);
        // ponytail: en dev no hay URL pública para el webhook — el confirm lo hace el frontend via polling
        // En prod: usar ngrok o Render URL real y verificar la firma X-Signature-Id
        return ResponseEntity.ok().build();
    }

    /**
     * Polling de estado de pago — el frontend consulta esto al cargar la página de confirmación
     * (con o sin haber pasado por el redirect de éxito de MP). No confía en collection_status
     * de la URL — eso sería confiar en un valor que cualquiera puede escribir a mano, y además
     * no cubre el caso de que el usuario vuelva con el botón "atrás" del navegador en vez del
     * link de MP. En su lugar, verifica directamente contra la API de MP si existe un pago
     * approved para esta reserva (por external_reference = código de referencia).
     */
    @GetMapping("/{bookingId}")
    @Transactional
    public ResponseEntity<Map<String, Object>> paymentStatus(
            @PathVariable Long bookingId,
            @RequestParam(required = false) String collection_status,
            @RequestParam(required = false) String payment_id) {

        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Reserva", bookingId));

        if (booking.getStatus() == BookingStatus.PENDING && mpToken != null && !mpToken.isBlank()) {
            try {
                MercadoPagoConfig.setAccessToken(mpToken);
                com.mercadopago.resources.payment.Payment approvedPayment = null;

                // Preferir lookup directo por ID cuando MP nos lo da en el redirect — es
                // consistente al instante. El Search API es eventualmente consistente y puede
                // no reflejar el pago recién hecho todavía (por eso el polling fallaba justo
                // después de pagar con el Wallet Brick).
                if (payment_id != null && !payment_id.isBlank()) {
                    try {
                        var direct = new PaymentClient().get(Long.valueOf(payment_id));
                        if ("approved".equalsIgnoreCase(direct.getStatus())) {
                            approvedPayment = direct;
                        }
                    } catch (NumberFormatException | com.mercadopago.exceptions.MPApiException ignored) {
                        // sigue al fallback de búsqueda
                    }
                }

                if (approvedPayment == null) {
                    var searchReq = MPSearchRequest.builder()
                            .filters(Map.of("external_reference", booking.getReferenceCode()))
                            .build();
                    var results = new PaymentClient().search(searchReq);
                    approvedPayment = results.getResults().stream()
                            .filter(p -> "approved".equalsIgnoreCase(p.getStatus()))
                            .findFirst()
                            .orElse(null);
                }

                if (approvedPayment != null) {
                    confirmBookingPaid(booking, String.valueOf(approvedPayment.getId()), PaymentMethod.CREDIT_CARD);
                    log.info("Reserva {} confirmada tras verificación contra MP (payment_id={})",
                            booking.getReferenceCode(), approvedPayment.getId());
                }
            } catch (Exception e) {
                log.warn("No se pudo verificar el pago contra MP para reserva {}: {}",
                        booking.getReferenceCode(), e.getMessage());
            }
        }

        return ResponseEntity.ok(Map.of(
                "bookingId", bookingId,
                "status", booking.getStatus().name(),
                "referenceCode", booking.getReferenceCode()
        ));
    }

    /**
     * Pago directo vía Checkout API — cubre Tarjeta (CardForm) y Yape, que comparten la misma
     * forma de payload (token + payment_method_id). No hay redirect ni back_urls: la respuesta
     * de MP (approved/rejected/pending) llega en la misma llamada.
     */
    @PostMapping("/process")
    @Transactional
    public ResponseEntity<Map<String, Object>> processPayment(@RequestBody ProcessPaymentRequest req) {

        if (mpTestToken == null || mpTestToken.isBlank()) {
            throw new BusinessException(
                    "El pago en línea no está disponible por el momento. "
                    + "Puedes pagar directamente en el hotel al hacer check-in.");
        }

        Booking booking = bookingRepository.findById(req.bookingId())
                .orElseThrow(() -> new ResourceNotFoundException("Reserva", req.bookingId()));

        User caller = currentUser();
        if (!booking.getUser().getId().equals(caller.getId())) {
            throw new AccessDeniedException("No autorizado");
        }
        if (booking.getStatus() != BookingStatus.PENDING) {
            throw new BusinessException("La reserva ya fue procesada");
        }

        // MP (para pruebas) exige que el email del pagador sea distinto al de tu cuenta de
        // MercadoPago. Se prioriza el email que el usuario escribió en el formulario de pago;
        // si no vino, se cae al de la reserva.
        String payerEmail = (req.email() != null && !req.email().isBlank())
                ? req.email()
                : (booking.getGuestDetail() != null
                        ? booking.getGuestDetail().getEmail()
                        : booking.getUser().getEmail());

        try {
            MercadoPagoConfig.setAccessToken(mpTestToken);

            PaymentPayerRequest.PaymentPayerRequestBuilder payerBuilder =
                    PaymentPayerRequest.builder().email(payerEmail);
            if (req.identificationType() != null && req.identificationNumber() != null) {
                payerBuilder.identification(IdentificationRequest.builder()
                        .type(req.identificationType())
                        .number(req.identificationNumber())
                        .build());
            }

            PaymentCreateRequest paymentReq = PaymentCreateRequest.builder()
                    .transactionAmount(booking.getTotalAmount())
                    .token(req.token())
                    .description("LuxeStay — " + booking.getRoomType().getName())
                    .installments(req.installments() != null ? req.installments() : 1)
                    .paymentMethodId(req.paymentMethodId())
                    .issuerId(req.issuerId())
                    .payer(payerBuilder.build())
                    // Sin esto, MP puede dejar el pago en in_process/pending_contingency para
                    // revisión asíncrona en vez de decidir approved/rejected al instante — es
                    // lo que estaba pasando con las tarjetas y Yape de prueba.
                    .binaryMode(true)
                    .build();

            MPRequestOptions options = MPRequestOptions.builder()
                    .customHeaders(Map.of("x-idempotency-key", UUID.randomUUID().toString()))
                    .build();

            com.mercadopago.resources.payment.Payment mpPayment =
                    new PaymentClient().create(paymentReq, options);

            String status = mpPayment.getStatus();
            if ("approved".equalsIgnoreCase(status)) {
                PaymentMethod method = "yape".equalsIgnoreCase(req.paymentMethodId())
                        ? PaymentMethod.YAPE
                        : "debit_card".equalsIgnoreCase(mpPayment.getPaymentTypeId())
                                ? PaymentMethod.DEBIT_CARD
                                : PaymentMethod.CREDIT_CARD;
                confirmBookingPaid(booking, String.valueOf(mpPayment.getId()), method);
                log.info("Reserva {} confirmada vía pago directo ({})", booking.getReferenceCode(), req.paymentMethodId());
            } else {
                log.info("Pago directo no aprobado — reserva {} status={} detail={}",
                        booking.getReferenceCode(), status, mpPayment.getStatusDetail());
            }

            return ResponseEntity.ok(Map.of(
                    "status", status,
                    "statusDetail", mpPayment.getStatusDetail() != null ? mpPayment.getStatusDetail() : "",
                    "bookingStatus", booking.getStatus().name()
            ));
        } catch (com.mercadopago.exceptions.MPApiException e) {
            log.error("MP API error status={} body={}", e.getStatusCode(),
                      e.getApiResponse() != null ? e.getApiResponse().getContent() : "sin cuerpo");
            throw new BusinessException(
                "No se pudo procesar el pago. Verifica los datos o intenta con otro medio de pago.");
        } catch (Exception e) {
            log.error("Error procesando pago directo ({}): {}", e.getClass().getSimpleName(), e.getMessage());
            throw new BusinessException(
                "No se pudo procesar el pago. Verifica los datos o intenta con otro medio de pago.");
        }
    }

    /** Marca la reserva como pagada — usado tanto por el redirect de Checkout Pro como por /process. */
    private void confirmBookingPaid(Booking booking, String paymentId, PaymentMethod method) {
        booking.setStatus(BookingStatus.CONFIRMED);
        bookingRepository.save(booking);
        paymentRepository.save(Payment.builder()
                .booking(booking)
                .transactionId(paymentId)
                .amount(booking.getTotalAmount())
                .currency(booking.getCurrency())
                .method(method)
                .status(PaymentStatus.COMPLETED)
                .gatewayName("MERCADOPAGO")
                .paidAt(java.time.OffsetDateTime.now())
                .build());
        qrCodeService.getOrCreate(booking);
        emailService.sendBookingConfirmation(booking);
        notificationRepository.save(Notification.builder()
                .user(booking.getUser())
                .type(NotificationType.PAYMENT_COMPLETED)
                .title("Pago completado")
                .message("Tu pago de la reserva " + booking.getReferenceCode()
                        + " fue procesado. Tu QR de check-in ya está disponible.")
                .referenceId(booking.getId())
                .build());
    }

    private User currentUser() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado"));
    }

    record ProcessPaymentRequest(
            Long bookingId,
            String token,
            String paymentMethodId,
            Integer installments,
            String issuerId,
            String identificationType,
            String identificationNumber,
            String email
    ) {}
}
