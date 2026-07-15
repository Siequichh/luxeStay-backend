package com.luxeStay.utp.application.dto.profile;

import com.luxeStay.utp.domain.entity.User;

public record UserProfileResponse(
        Long id,
        String email,
        String fullName,
        String phone,
        String role,
        String authProvider,
        boolean emailVerified
) {
    public static UserProfileResponse from(User u) {
        return new UserProfileResponse(
                u.getId(), u.getEmail(), u.getFullName(), u.getPhone(),
                u.getRole().name(), u.getAuthProvider().name(), u.isEmailVerified()
        );
    }
}
