package com.luxeStay.utp.domain.service;

import com.luxeStay.utp.domain.entity.User;
import com.luxeStay.utp.domain.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Carga un usuario de LuxeStay por email para el flujo de autenticación de Spring Security.
 * El "username" en la terminología de Spring Security es la dirección de email del usuario.
 *
 * Formato de autoridad: "ROLE_USER" | "ROLE_HOTEL_MANAGER" | "ROLE_ADMIN"
 * — coincide con la convención ROLE_ requerida por hasRole() en SecurityConfig.
 */
@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new UsernameNotFoundException(
                        "Usuario no encontrado con email: " + email));

        String authority = "ROLE_" + user.getRole().name(); // e.g. ROLE_ADMIN

        return org.springframework.security.core.userdetails.User.builder()
                .username(user.getEmail())
                .password(user.getPasswordHash() != null ? user.getPasswordHash() : "")
                .authorities(List.of(new SimpleGrantedAuthority(authority)))
                .disabled(!user.isActive())
                .accountLocked(false)
                .credentialsExpired(false)
                .accountExpired(false)
                .build();
    }
}
