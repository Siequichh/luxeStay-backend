package com.luxeStay.utp.application.dto.admin;

import com.luxeStay.utp.domain.entity.User;

import java.time.LocalDateTime;

public record UserSummaryResponse(
        Long   id,
        String email,
        String fullName,
        String phone,
        String role,
        String authProvider,
        boolean active,
        boolean emailVerified,
        LocalDateTime createdAt
) {
    public static UserSummaryResponse from(User u) {
        return new UserSummaryResponse(
                u.getId(),
                u.getEmail(),
                u.getFullName(),
                u.getPhone(),
                u.getRole().name(),
                u.getAuthProvider().name(),
                u.isActive(),
                u.isEmailVerified(),
                u.getCreatedAt()
        );
    }
}
