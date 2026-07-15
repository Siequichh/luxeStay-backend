package com.luxeStay.utp.domain.service;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.luxeStay.utp.domain.entity.Booking;
import com.luxeStay.utp.domain.entity.QrCode;
import com.luxeStay.utp.domain.entity.User;
import com.luxeStay.utp.domain.repository.QrCodeRepository;
import com.luxeStay.utp.infrastructure.exception.BusinessException;
import com.luxeStay.utp.infrastructure.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.time.OffsetDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class QrCodeServiceImpl implements QrCodeService {

    private final QrCodeRepository qrCodeRepository;

    @Override
    @Transactional
    public QrCode getOrCreate(Booking booking) {
        return qrCodeRepository.findByBookingId(booking.getId())
                .orElseGet(() -> {
                    QrCode qr = QrCode.builder()
                            .booking(booking)
                            .token(UUID.randomUUID().toString())
                            .expiresAt(booking.getCheckOutDate() != null
                                    ? booking.getCheckOutDate().atStartOfDay().atOffset(OffsetDateTime.now().getOffset()).plusDays(1)
                                    : OffsetDateTime.now().plusDays(30))
                            .build();
                    return qrCodeRepository.save(qr);
                });
    }

    @Override
    public byte[] generatePng(String token) {
        try {
            QRCodeWriter writer = new QRCodeWriter();
            BitMatrix matrix = writer.encode(token, BarcodeFormat.QR_CODE, 300, 300);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(matrix, "PNG", out);
            return out.toByteArray();
        } catch (Exception e) {
            throw new BusinessException("Error generando QR: " + e.getMessage());
        }
    }

    @Override
    @Transactional
    public QrCode validateAndUse(String token, User scannedBy) {
        QrCode qr = qrCodeRepository.findByToken(token)
                .orElseThrow(() -> new ResourceNotFoundException("Token QR no válido"));
        if (qr.isUsed()) throw new BusinessException("Este QR ya fue utilizado");
        if (OffsetDateTime.now().isAfter(qr.getExpiresAt())) throw new BusinessException("QR expirado");
        qr.setUsed(true);
        qr.setScannedAt(OffsetDateTime.now());
        qr.setScannedBy(scannedBy);
        return qrCodeRepository.save(qr);
    }

    @Override
    public QrCode findByToken(String token) {
        return qrCodeRepository.findByToken(token)
                .orElseThrow(() -> new ResourceNotFoundException("Token QR no válido"));
    }
}
