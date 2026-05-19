package com.luxeStay.utp.domain.service;

import com.luxeStay.utp.application.dto.auth.JwtResponse;
import com.luxeStay.utp.application.dto.auth.LoginRequest;
import com.luxeStay.utp.application.dto.auth.RefreshRequest;
import com.luxeStay.utp.application.dto.auth.RegisterRequest;

public interface AuthService {

    JwtResponse register(RegisterRequest request);

    JwtResponse login(LoginRequest request, String deviceInfo, String ipAddress);

    JwtResponse refresh(RefreshRequest request, String deviceInfo, String ipAddress);

    void logout(String refreshToken);
}
