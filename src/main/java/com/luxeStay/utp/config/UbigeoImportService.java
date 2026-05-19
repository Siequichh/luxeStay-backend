package com.luxeStay.utp.config;

import com.luxeStay.utp.domain.entity.Ubigeo;
import com.luxeStay.utp.domain.repository.UbigeoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Lee el archivo ubigeos.csv desde el classpath y persiste todos los registros en un
 * único lote.
 * Separador CSV: punto y coma (;). La primera línea es el encabezado (se omite).
 *
 * Disposición de columnas (indexado desde 0):
 *   0 id_ubigeo | 1 ubigeo_reniec | 2 ubigeo_inei | 3 departamento_inei
 *   4 departamento | 5 provincia_inei | 6 provincia | 7 distrito | ...
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UbigeoImportService {

    private static final String CSV_PATH = "data/init/ubigeos.csv";

    private final UbigeoRepository ubigeoRepository;

    @Transactional
    public void importFromCsv() {
        List<Ubigeo> batch = new ArrayList<>();
        int lineNumber = 0;

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(
                        new ClassPathResource(CSV_PATH).getInputStream(),
                        StandardCharsets.UTF_8))) {

            String line = reader.readLine();
            lineNumber++;

            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (line.isBlank()) continue;

                String[] cols = line.split(";", -1);
                if (cols.length < 8) {
                    log.warn("Saltando línea de ubigeo malformada {}: {}", lineNumber, line);
                    continue;
                }

                String reniecCode = cols[1].trim();
                String provinceInei = cols[5].trim();

                Ubigeo ubigeo = Ubigeo.builder()
                        .id(Long.parseLong(cols[0].trim()))
                        .reniecCode(reniecCode)
                        .departmentCode(cols[3].trim())
                        .departmentName(cols[4].trim())
                        .provinceCode(provinceInei.length() >= 2
                                ? provinceInei.substring(provinceInei.length() - 2)
                                : provinceInei)
                        .provinceName(cols[6].trim())
                        .districtCode(reniecCode.length() >= 2
                                ? reniecCode.substring(reniecCode.length() - 2)
                                : reniecCode)
                        .districtName(cols[7].trim())
                        .country("Peru")
                        .available((short) 1)
                        .build();

                batch.add(ubigeo);
            }

            ubigeoRepository.saveAll(batch);
            log.info("Importación de ubigeos completada: {} registros cargados.", batch.size());

        } catch (Exception e) {
            log.error("Fallo la importación del CSV de ubigeos en la línea {}: {}", lineNumber, e.getMessage(), e);
            throw new RuntimeException("Falló la importación del CSV de ubigeos", e);
        }
    }
}
