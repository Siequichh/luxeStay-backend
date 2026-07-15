package com.luxeStay.utp.infrastructure.security;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Cadena de filtros de Spring Security para LuxeStay.
 *
 * Modelo de autenticación:
 *  - JWT stateless para llamadas API (sin sesión en el servidor).
 *  - Google OAuth2 para login social (se usa sesión solo durante el flujo de redirect OAuth2,
 *    luego se intercambia inmediatamente por tokens JWT en OAuth2SuccessHandler).
 *
 * Jerarquía de roles:
 *  ROLE_USER         → huéspedes que navegan y reservan habitaciones
 *  ROLE_HOTEL_MANAGER → propietarios/gestores que administran sus habitaciones y disponibilidad
 *  ROLE_ADMIN         → administradores de la plataforma
 */
@Configuration
@EnableMethodSecurity(securedEnabled = true)
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtFilter jwtFilter;
    private final OAuth2SuccessHandler oAuth2SuccessHandler;

    private static final String API = "/api/v1";

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            // ── Problemas de cross-site ───────────────────────────────────────
            .csrf(AbstractHttpConfigurer::disable)
            .cors(cors -> {}) // El bean CorsConfig se detecta automáticamente

            // ── Sesión: sin estado para API; IF_REQUIRED solo para el flujo OAuth2
            .sessionManagement(session ->
                session.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED))

            // ── Reglas de autorización ────────────────────────────────────────
            .authorizeHttpRequests(auth -> auth

                // Público: documentación y health
                .requestMatchers(
                    "/swagger-ui/**", "/swagger-ui.html",
                    "/api-docs/**", "/v3/api-docs/**",
                    "/actuator/health", "/actuator/info"
                ).permitAll()

                // Público: flujo OAuth2 (Spring lo maneja internamente)
                .requestMatchers("/oauth2/**", "/login/oauth2/**").permitAll()

                // Público: endpoints de autenticación (login, register, refresh, etc.)
                .requestMatchers(API + "/auth/**").permitAll()

                // Público: endpoints de solo lectura para navegación
                .requestMatchers(HttpMethod.GET, API + "/hotels/**").permitAll()
                .requestMatchers(HttpMethod.GET, API + "/rooms/**").permitAll()
                .requestMatchers(HttpMethod.GET, API + "/ubigeo/**").permitAll()
                .requestMatchers(HttpMethod.GET, API + "/reviews/**").permitAll()

                // Solo admin
                .requestMatchers(API + "/admin/**").hasRole("ADMIN")

                // Manager de hotel + admin
                .requestMatchers(API + "/manager/**").hasAnyRole("HOTEL_MANAGER", "ADMIN")

                // MercadoPago webhook (llamado por MP sin auth)
                .requestMatchers(HttpMethod.POST, API + "/payments/webhook").permitAll()

                // Cualquier usuario autenticado (USER, HOTEL_MANAGER, ADMIN)
                .requestMatchers(API + "/bookings/**").authenticated()
                .requestMatchers(API + "/payments/**").authenticated()
                .requestMatchers(API + "/reviews/**").authenticated()
                .requestMatchers(API + "/notifications/**").authenticated()
                .requestMatchers(API + "/profile/**").authenticated()

                // Todo lo demás requiere autenticación
                .anyRequest().authenticated()
            )

            // ── Login con Google OAuth2 ───────────────────────────────────────
            .oauth2Login(oauth2 -> oauth2
                .successHandler(oAuth2SuccessHandler)
            )

            // ── Filtro JWT antes del filtro username/password ─────────────────
            .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }
}
