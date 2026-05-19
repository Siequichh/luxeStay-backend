package com.luxeStay.utp.infrastructure.security;

import com.luxeStay.utp.domain.entity.RefreshToken;
import com.luxeStay.utp.domain.entity.User;
import com.luxeStay.utp.domain.service.OAuth2UserService;
import com.luxeStay.utp.domain.service.RefreshTokenService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Maneja el login exitoso con Google OAuth2.
 *
 * Flujo:
 *  1. Extrae email + googleId (sub) de los atributos de Google OAuth2.
 *  2. Lee el atributo de sesión oauth_mode establecido por /api/v1/auth/oauth2/start.
 *     - "login"    → solo se permiten usuarios existentes; las cuentas nuevas son rechazadas.
 *     - "register" → los usuarios existentes hacen login y las cuentas nuevas se crean automáticamente.
 *  3. Delega la búsqueda/registro en OAuth2UserService (@Transactional).
 *  4. Rechaza si el usuario está inactivo.
 *  5. Emite token JWT de acceso + refresh token en BD.
 *  6. Redirige a la ruta de callback del frontend con los tokens en query params.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OAuth2SuccessHandler implements AuthenticationSuccessHandler {

    private static final String SESSION_MODE_KEY = "oauth_mode";
    private static final String CALLBACK_PATH    = "/oauth2/callback";

    private final JwtUtil             jwtUtil;
    private final RefreshTokenService refreshTokenService;
    private final OAuth2UserService   oAuth2UserService;

    @Value("${app.frontend.base-url}")
    private String frontendBaseUrl;

    @Value("${app.frontend.admin-url}")
    private String adminBaseUrl;

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request,
                                        HttpServletResponse response,
                                        Authentication authentication) throws IOException {

        if (!(authentication instanceof OAuth2AuthenticationToken token)) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Autenticación no válida");
            return;
        }

        // ── Leer y limpiar el modo almacenado por /api/v1/auth/oauth2/start ─────
        String mode = "register"; // valor seguro por defecto
        HttpSession session = request.getSession(false);
        if (session != null) {
            String savedMode = (String) session.getAttribute(SESSION_MODE_KEY);
            if (savedMode != null) {
                mode = savedMode;
                session.removeAttribute(SESSION_MODE_KEY);
            }
        }

        OAuth2User oAuth2User = token.getPrincipal();
        String email    = oAuth2User.getAttribute("email");
        String googleId = oAuth2User.getAttribute("sub");
        String fullName = oAuth2User.getAttribute("name");

        if (email == null) {
            log.error("Google OAuth2 no retornó email");
            redirectWithError(response, "Google no proporcionó un email válido");
            return;
        }

        email = email.toLowerCase();

        User user = oAuth2UserService.findOrRegister(email, fullName, googleId, mode);

        // mode=login y usuario no encontrado → rechazar, mostrar error en la página de login
        if (user == null) {
            log.info("OAuth2 login rechazado: no existe cuenta para {}", email);
            redirectWithError(response,
                    "No tienes una cuenta registrada. Por favor regístrate primero.");
            return;
        }

        if (!user.isActive()) {
            log.warn("Intento de login OAuth2 con cuenta desactivada: {}", email);
            redirectWithError(response, "Tu cuenta está desactivada. Contacta al soporte.");
            return;
        }

        String authority = "ROLE_" + user.getRole().name();
        org.springframework.security.core.userdetails.User principal =
                new org.springframework.security.core.userdetails.User(
                        user.getEmail(),
                        "",
                        List.of(new SimpleGrantedAuthority(authority))
                );

        String accessToken   = jwtUtil.create(principal);
        RefreshToken refresh = refreshTokenService.createRefreshToken(
                user,
                request.getHeader("User-Agent"),
                request.getRemoteAddr()
        );

        redirectWithTokens(response, accessToken, refresh.getToken(), user, request);
    }

    // ── Helpers ─────────────────────────────────────────────────────────────

    private void redirectWithTokens(HttpServletResponse response,
                                    String accessToken,
                                    String refreshToken,
                                    User user,
                                    HttpServletRequest request) throws IOException {
        String base = resolveBase(user, request);
        String url  = base + CALLBACK_PATH
                + "?token="        + encode(accessToken)
                + "&refreshToken=" + encode(refreshToken)
                + "&fullName="     + encode(user.getFullName())
                + "&email="        + encode(user.getEmail())
                + "&role="         + encode(user.getRole().name());
        response.sendRedirect(url);
    }

    private void redirectWithError(HttpServletResponse response, String message) throws IOException {
        String base = stripTrailingSlash(frontendBaseUrl);
        response.sendRedirect(base + CALLBACK_PATH + "?error=" + encode(message));
    }

    /**
     * Roles Admin/Manager → panel admin; usuarios regulares → frontend usuario.
     * Si el Referer viene del origen admin, también preferir redirección al admin.
     */
    private String resolveBase(User user, HttpServletRequest request) {
        boolean isStaff = switch (user.getRole()) {
            case ADMIN, HOTEL_MANAGER -> true;
            default -> false;
        };
        String referer = request.getHeader("Referer");
        boolean adminReferer = referer != null &&
                referer.startsWith(stripTrailingSlash(adminBaseUrl));

        return stripTrailingSlash(isStaff || adminReferer ? adminBaseUrl : frontendBaseUrl);
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private static String stripTrailingSlash(String url) {
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }
}
