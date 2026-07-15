package com.luxeStay.utp.domain.service;

import com.luxeStay.utp.domain.entity.Booking;
import com.luxeStay.utp.domain.entity.QrCode;
import com.luxeStay.utp.domain.entity.User;

public interface QrCodeService {
    QrCode getOrCreate(Booking booking);
    byte[] generatePng(String token);
    QrCode validateAndUse(String token, User scannedBy);
    QrCode findByToken(String token);
}
