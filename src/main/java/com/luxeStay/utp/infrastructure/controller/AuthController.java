package com.luxeStay.utp.infrastructure.controller;

import com.luxeStay.utp.application.dto.auth.JwtResponse;
import com.luxeStay.utp.application.dto.auth.LoginRequest;
import com.luxeStay.utp.application.dto.auth.RefreshRequest;
import com.luxeStay.utp.application.dto.auth.RegisterRequest;
import com.luxeStay.utp.domain.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;

/**
 * Endpoints de autenticación (públicos — no requieren JWT).
 *
 * POST /api/v1/auth/register         → crear cuenta USER
 * POST /api/v1/auth/login            → autenticar y obtener tokens
 * POST /api/v1/auth/refresh          → rotar refresh token
 * POST /api/v1/auth/logout           → revocar refresh token
 * GET  /api/v1/auth/oauth2/start     → almacenar modo oauth en sesión y redirigir a Google
 */
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    public ResponseEntity<JwtResponse> register(
            @Valid @RequestBody RegisterRequest request,
            HttpServletRequest http) {

        JwtResponse response = authService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/login")
    public ResponseEntity<JwtResponse> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest http) {

        JwtResponse response = authService.login(
                request,
                http.getHeader("User-Agent"),
                http.getRemoteAddr()
        );
        return ResponseEntity.ok(response);
    }

    @PostMapping("/refresh")
    public ResponseEntity<JwtResponse> refresh(
            @Valid @RequestBody RefreshRequest request,
            HttpServletRequest http) {

        JwtResponse response = authService.refresh(
                request,
                http.getHeader("User-Agent"),
                http.getRemoteAddr()
        );
        return ResponseEntity.ok(response);
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@Valid @RequestBody RefreshRequest request) {
        authService.logout(request.refreshToken());
        return ResponseEntity.noContent().build();
    }

    /**
     * Punto de entrada para Google OAuth2. Almacena la intención (login vs register) en la
     * sesión HTTP para que OAuth2SuccessHandler pueda aplicar el comportamiento correcto:
     * - mode=login    → rechazar si el usuario no tiene cuenta
     * - mode=register → crear cuenta automáticamente si es nuevo (por defecto)
     *
     * GET /api/v1/auth/oauth2/start?mode=login|register
     */
    @GetMapping("/oauth2/start")
    public void startOAuth2(
            @RequestParam(defaultValue = "register") String mode,
            HttpServletRequest request,
            HttpServletResponse response) throws IOException {

        // Validar mode para prevenir inyección
        String safeMode = "login".equalsIgnoreCase(mode) ? "login" : "register";
        request.getSession(true).setAttribute("oauth_mode", safeMode);
        response.sendRedirect("/oauth2/authorization/google");
    }
}
