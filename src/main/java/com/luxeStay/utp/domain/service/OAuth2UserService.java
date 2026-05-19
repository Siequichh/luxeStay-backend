package com.luxeStay.utp.domain.service;

import com.luxeStay.utp.domain.entity.User;
import com.luxeStay.utp.domain.enumerate.AuthProvider;
import com.luxeStay.utp.domain.enumerate.UserRole;
import com.luxeStay.utp.domain.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;

/**
 * Gestiona la búsqueda de usuario y el auto-registro durante el login OAuth2 de Google.
 * Está aislado en un servicio para que las transacciones de BD se gestionen en la
 * capa de servicio y no dentro del handler de la cadena de filtros de seguridad.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OAuth2UserService {

    private final UserRepository userRepository;

    /**
     * Encuentra un usuario existente por email y reconcilia el proveedor de autenticación, o
     * registra un nuevo usuario Google si no se encuentra coincidencia.
     *
     * @param mode "login"    → solo permite usuarios existentes; devuelve null si no existe
     *             "register" → crea automáticamente una cuenta USER si no existe
     * @return el usuario, o null si mode=login y no existe cuenta
     */
    @Transactional
    public User findOrRegister(String email, String fullName, String googleId, String mode) {
        return userRepository.findByEmailIgnoreCase(email)
                .map(existing -> reconcileProvider(existing, googleId))
                .orElseGet(() -> {
                    if ("login".equalsIgnoreCase(mode)) {
                        log.info("OAuth2 login con cuenta inexistente (mode=login): {}", email);
                        return null;
                    }
                    return registerGoogleUser(email, fullName, googleId);
                });
    }

    // ── Helpers ─────────────────────────────────────────────────────────────

    private User reconcileProvider(User existing, String googleId) {
        if (existing.getAuthProvider() == AuthProvider.LOCAL) {
            log.info("Migrando usuario {} de LOCAL a GOOGLE", existing.getEmail());
            existing.setAuthProvider(AuthProvider.GOOGLE);
            existing.setGoogleId(googleId);
        } else if (existing.getGoogleId() == null && googleId != null) {
            existing.setGoogleId(googleId);
        }
        existing.setLastLoginAt(OffsetDateTime.now());
        return userRepository.save(existing);
    }

    private User registerGoogleUser(String email, String fullName, String googleId) {
        log.info("Registrando nuevo usuario Google: {}", email);
        User newUser = User.builder()
                .email(email)
                .fullName(fullName != null ? fullName : email)
                .role(UserRole.USER)
                .authProvider(AuthProvider.GOOGLE)
                .googleId(googleId)
                .active(true)
                .emailVerified(true)
                .lastLoginAt(OffsetDateTime.now())
                .build();
        return userRepository.save(newUser);
    }
}
