package com.luxeStay.utp.domain.service;

import com.luxeStay.utp.application.dto.profile.ChangePasswordRequest;
import com.luxeStay.utp.application.dto.profile.UpdateProfileRequest;
import com.luxeStay.utp.application.dto.profile.UserProfileResponse;
import com.luxeStay.utp.domain.entity.User;
import com.luxeStay.utp.domain.enumerate.AuthProvider;
import com.luxeStay.utp.domain.repository.UserRepository;
import com.luxeStay.utp.infrastructure.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public UserProfileResponse getProfile(User user) {
        return UserProfileResponse.from(user);
    }

    @Override
    @Transactional
    public UserProfileResponse updateProfile(User user, UpdateProfileRequest req) {
        user.setFullName(req.fullName());
        if (req.phone() != null) user.setPhone(req.phone().isBlank() ? null : req.phone());
        return UserProfileResponse.from(userRepository.save(user));
    }

    @Override
    @Transactional
    public void changePassword(User user, ChangePasswordRequest req) {
        if (user.getAuthProvider() != AuthProvider.LOCAL) {
            throw new BusinessException("Los usuarios con Google no pueden cambiar contraseña aquí");
        }
        if (!passwordEncoder.matches(req.currentPassword(), user.getPasswordHash())) {
            throw new BusinessException("Contraseña actual incorrecta");
        }
        user.setPasswordHash(passwordEncoder.encode(req.newPassword()));
        userRepository.save(user);
    }
}
