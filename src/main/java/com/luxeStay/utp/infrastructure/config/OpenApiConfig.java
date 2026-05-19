package com.luxeStay.utp.infrastructure.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * Configuración de Swagger / OpenAPI 3.
 * Añade un esquema de seguridad global "Bearer JWT" para que cada endpoint
 * protegido pueda probarse desde la UI de Swagger sin manipular cabeceras manualmente.
 *
 * Acceso en: http://localhost:8080/swagger-ui.html
 */
@Configuration
public class OpenApiConfig {

    private static final String BEARER_SCHEME = "bearerAuth";

    @Value("${server.port:8080}")
    private String serverPort;

    @Bean
    public OpenAPI luxeStayOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("LuxeStay API")
                        .description("API REST para la plataforma de reservas de hostales LuxeStay. " +
                                "Autenticación vía JWT Bearer token. " +
                                "Proyecto universitario UTP — Curso Integrador II APF2.")
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("Equipo LuxeStay UTP")
                                .email("soporte@luxestay.pe"))
                        .license(new License()
                                .name("MIT")
                                .url("https://opensource.org/licenses/MIT")))
                .servers(List.of(
                        new Server()
                                .url("http://localhost:" + serverPort)
                                .description("Servidor local de desarrollo"),
                        new Server()
                                .url("https://luxestay-backend.onrender.com")
                                .description("Servidor de producción (Render.com)")
                ))
                .addSecurityItem(new SecurityRequirement().addList(BEARER_SCHEME))
                .components(new Components()
                        .addSecuritySchemes(BEARER_SCHEME,
                                new SecurityScheme()
                                        .name(BEARER_SCHEME)
                                        .type(SecurityScheme.Type.HTTP)
                                        .scheme("bearer")
                                        .bearerFormat("JWT")
                                        .description("Ingresa el token JWT obtenido en POST /api/v1/auth/login")));
    }
}
