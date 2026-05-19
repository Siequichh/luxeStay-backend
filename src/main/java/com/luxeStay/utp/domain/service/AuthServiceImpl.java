package com.luxeStay.utp.domain.service;

import com.luxeStay.utp.application.dto.auth.JwtResponse;
import com.luxeStay.utp.application.dto.auth.LoginRequest;
import com.luxeStay.utp.application.dto.auth.RefreshRequest;
import com.luxeStay.utp.application.dto.auth.RegisterRequest;
import com.luxeStay.utp.domain.entity.RefreshToken;
import com.luxeStay.utp.domain.entity.User;
import com.luxeStay.utp.domain.enumerate.AuditAction;
import com.luxeStay.utp.domain.enumerate.AuthProvider;
import com.luxeStay.utp.domain.enumerate.UserRole;
import com.luxeStay.utp.domain.repository.UserRepository;
import com.luxeStay.utp.infrastructure.exception.BusinessException;
import com.luxeStay.utp.infrastructure.security.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserRepository         userRepository;
    private final PasswordEncoder        passwordEncoder;
    private final AuthenticationManager  authenticationManager;
    private final JwtUtil                jwtUtil;
    private final RefreshTokenService    refreshTokenService;
    private final AuditLogService        auditLogService;

    // ── Register ────────────────────────────────────────────────────────────

    @Override
    @Transactional
    public JwtResponse register(RegisterRequest req) {
        if (userRepository.existsByEmailIgnoreCase(req.email())) {
            throw new BusinessException("El email ya está registrado");
        }

        User user = User.builder()
                .email(req.email().toLowerCase())
                .passwordHash(passwordEncoder.encode(req.password()))
                .fullName(req.fullName())
                .phone(req.phone())
                .role(UserRole.USER)
                .authProvider(AuthProvider.LOCAL)
                .active(true)
                .emailVerified(false)
                .build();

        userRepository.save(user);
        log.info("Nuevo usuario registrado: {}", user.getEmail());

        auditLogService.audit(AuditAction.REGISTER, "User", user.getId(), user);

        return buildJwtResponse(user, null, null);
    }

    // ── Login ───────────────────────────────────────────────────────────────

    @Override
    @Transactional
    public JwtResponse login(LoginRequest req, String deviceInfo, String ipAddress) {
        Authentication auth = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        req.email().toLowerCase(), req.password())
        );

        User user = userRepository.findByEmailIgnoreCase(req.email())
                .orElseThrow(() -> new BusinessException("Usuario no encontrado", HttpStatus.NOT_FOUND));

        user.setLastLoginAt(OffsetDateTime.now());
        userRepository.save(user);

        log.info("Login exitoso: {}", user.getEmail());
        auditLogService.audit(AuditAction.LOGIN, "User", user.getId(), user, ipAddress, deviceInfo);

        return buildJwtResponse(user, deviceInfo, ipAddress);
    }

    // ── Refresh ─────────────────────────────────────────────────────────────

    @Override
    @Transactional
    public JwtResponse refresh(RefreshRequest req, String deviceInfo, String ipAddress) {
        RefreshToken existing = refreshTokenService.findActiveToken(req.refreshToken())
                .orElseThrow(() -> new BusinessException(
                        "Refresh token inválido o expirado", HttpStatus.UNAUTHORIZED));

        User user = existing.getUser();

        // Rotate: revoke old, issue new
        existing.setRevoked(true);
        existing.setRevokedReason("rotated");

        log.info("Refresh token rotado para: {}", user.getEmail());
        return buildJwtResponse(user, deviceInfo, ipAddress);
    }

    // ── Logout ──────────────────────────────────────────────────────────────

    @Override
    @Transactional
    public void logout(String refreshToken) {
        refreshTokenService.findActiveToken(refreshToken).ifPresent(rt -> {
            User user = rt.getUser();
            rt.setRevoked(true);
            rt.setRevokedReason("logout");
            log.info("Logout: token revocado para usuario id={}", user.getId());
            auditLogService.audit(AuditAction.LOGOUT, "User", user.getId(), user);
        });
    }

    // ── Helpers ─────────────────────────────────────────────────────────────

    private JwtResponse buildJwtResponse(User user, String deviceInfo, String ipAddress) {
        String authority = "ROLE_" + user.getRole().name();
        UserDetails principal = org.springframework.security.core.userdetails.User.builder()
                .username(user.getEmail())
                .password("")
                .authorities(List.of(new SimpleGrantedAuthority(authority)))
                .build();

        String accessToken   = jwtUtil.create(principal);
        RefreshToken refresh = refreshTokenService.createRefreshToken(user, deviceInfo, ipAddress);

        return JwtResponse.of(
                accessToken,
                refresh.getToken(),
                user.getEmail(),
                user.getFullName(),
                user.getRole().name()
        );
    }
}
