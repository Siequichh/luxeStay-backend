package com.luxeStay.utp.config;

import com.luxeStay.utp.domain.repository.UbigeoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Carga los datos de ubigeo de Perú desde un CSV en el primer arranque.
 * Se ejecuta después de que JPA/Hibernate haya creado todas las tablas (@EventListener(ApplicationReadyEvent.class)).
 * Se omite si la tabla ya contiene datos (idempotente).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class UbigeoDataInitializer {

    private final UbigeoRepository ubigeoRepository;
    private final UbigeoImportService ubigeoImportService;

    @Order(1)
    @EventListener(ApplicationReadyEvent.class)
    public void init() {
        if (ubigeoRepository.count() > 0) {
            log.info("Los datos de ubigeo ya están cargados ({} registros). Saltando importación.",
                    ubigeoRepository.count());
            return;
        }
        log.info("Cargando datos de ubigeo desde el CSV...");
        ubigeoImportService.importFromCsv();
    }
}
