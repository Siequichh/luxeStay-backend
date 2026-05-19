package com.luxeStay.utp.application.dto.auth;

public record JwtResponse(
        String accessToken,
        String refreshToken,
        String tokenType,
        String email,
        String fullName,
        String role
) {
    public static JwtResponse of(String accessToken, String refreshToken,
                                 String email, String fullName, String role) {
        return new JwtResponse(accessToken, refreshToken, "Bearer", email, fullName, role);
    }
}
