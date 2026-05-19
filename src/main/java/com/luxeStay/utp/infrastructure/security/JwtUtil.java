package com.luxeStay.utp.infrastructure.security;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.JWTVerificationException;
import com.auth0.jwt.interfaces.DecodedJWT;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.List;
import java.util.UUID;

/**
 * Utilidad para tokens JWT (auth0 java-jwt, HMAC-256).
 *
 * Claims almacenadas en cada token:
 *   sub  → email del usuario (username)
 *   role → autoridad única de Spring Security (p.ej. "ROLE_USER")
 *   jti  → ID único del token (para soporte de blacklist / auditoría)
 *
 * La vida del token se lee desde app.security.jwt.expiration-ms (por defecto 24 h).
 */
@Slf4j
@Component
public class JwtUtil {

    @Value("${app.security.jwt.secret}")
    private String secret;

    @Value("${app.security.jwt.expiration-ms}")
    private long expirationMs;

    @Value("${app.security.jwt.issuer}")
    private String issuer;

    @Value("${app.security.jwt.audience}")
    private String audience;

    private Algorithm algorithm() {
        return Algorithm.HMAC256(secret);
    }

    // ── Creación de token ─────────────────────────────────────────────────

    public String create(UserDetails userDetails) {
        List<String> roles = userDetails.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .toList();

        return JWT.create()
                .withSubject(userDetails.getUsername())       // email
                .withIssuer(issuer)
                .withAudience(audience)
                .withIssuedAt(new Date())
                .withExpiresAt(new Date(System.currentTimeMillis() + expirationMs))
                .withJWTId(UUID.randomUUID().toString())
                .withClaim("roles", roles)
                .sign(algorithm());
    }

    // ── Validación ───────────────────────────────────────────────────────

    public boolean isValid(String token) {
        try {
            verifier().verify(token);
            return true;
        } catch (JWTVerificationException ex) {
            log.warn("Validación JWT fallida: {}", ex.getMessage());
            return false;
        }
    }

    // ── Extracción de claims ──────────────────────────────────────────────

    public String getEmail(String token) {
        return decode(token).getSubject();
    }

    public List<String> getRoles(String token) {
        return decode(token).getClaim("roles").asList(String.class);
    }

    public long getRemainingMs(String token) {
        Date expiresAt = JWT.decode(token).getExpiresAt();
        if (expiresAt == null) return expirationMs;
        return Math.max(0L, expiresAt.getTime() - System.currentTimeMillis());
    }

    // ── Helpers internos ─────────────────────────────────────────────────

    private com.auth0.jwt.JWTVerifier verifier() {
        return JWT.require(algorithm())
                .withIssuer(issuer)
                .withAudience(audience)
                .build();
    }

    private DecodedJWT decode(String token) {
        return verifier().verify(token);
    }
}
