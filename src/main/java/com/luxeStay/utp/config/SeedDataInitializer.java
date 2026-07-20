package com.luxeStay.utp.config;

import com.luxeStay.utp.domain.entity.User;
import com.luxeStay.utp.domain.enumerate.AuthProvider;
import com.luxeStay.utp.domain.enumerate.UserRole;
import com.luxeStay.utp.domain.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.util.List;

/**
 * Carga datos semilla (usuarios demo, hotel, habitaciones, servicios) en el primer arranque.
 * Se ejecuta después de que JPA/Hibernate haya creado todas las tablas (@EventListener(ApplicationReadyEvent.class)).
 * Se omite si la tabla de usuarios ya contiene datos (idempotente).
 *
 * Usuarios: creados vía PasswordEncoder (sin dependencia de pgcrypto).
 * Resto de datos: classpath:db/seed/seed_data.sql
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SeedDataInitializer {

    private final UserRepository userRepository;
    private final DataSource dataSource;
    private final PasswordEncoder passwordEncoder;

    @Order(2)
    @EventListener(ApplicationReadyEvent.class)
    public void init() {
        if (userRepository.count() > 0) {
            log.info("Datos semilla ya presentes ({} usuarios). Omitiendo inicialización.", userRepository.count());
            return;
        }

        log.info("Cargando datos semilla...");
        seedUsers();
        seedReferenceData();
        log.info("Datos semilla cargados correctamente.");
    }

    private void seedUsers() {
        userRepository.saveAll(List.of(
            buildUser("admin@luxestay.pe",            "Admin@2026",    "Administrador LuxeStay", "+51 999 000 001", UserRole.ADMIN),
            buildUser("gerente@hostalsantaclara.pe",    "Gerente@2026",  "Carlos Mendoza Rios",    "+51 999 000 002", UserRole.HOTEL_MANAGER),
            buildUser("huesped@ejemplo.pe",            "Huesped@2026",  "Ana Torres Vidal",       "+51 999 000 003", UserRole.USER),
            buildUser("propietario@luxestay.pe",       "Manager@1236",  "Juan Propietario",       "+51900000002",    UserRole.HOTEL_MANAGER),
            buildUser("usuario@luxestay.pe",           "Usuario@1236",  "Maria Usuaria",          "+51900000003",    UserRole.USER)
        ));
        log.info("Usuarios semilla creados.");
    }

    private User buildUser(String email, String password, String fullName, String phone, UserRole role) {
        return User.builder()
                .email(email)
                .passwordHash(passwordEncoder.encode(password))
                .fullName(fullName)
                .phone(phone)
                .role(role)
                .authProvider(AuthProvider.LOCAL)
                .active(true)
                .emailVerified(true)
                .build();
    }

    private void seedReferenceData() {
        ResourceDatabasePopulator populator = new ResourceDatabasePopulator();
        populator.addScript(new ClassPathResource("db/seed/seed_data.sql"));
        populator.setSqlScriptEncoding("UTF-8");
        populator.setContinueOnError(false);
        populator.execute(dataSource);
        log.info("Datos de referencia cargados.");
    }
}
