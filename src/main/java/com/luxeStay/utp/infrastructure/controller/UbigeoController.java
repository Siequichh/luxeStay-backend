package com.luxeStay.utp.infrastructure.controller;

import com.luxeStay.utp.application.dto.ubigeo.UbigeoResponse;
import com.luxeStay.utp.domain.service.UbigeoServiceImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Endpoints públicos de la jerarquía geográfica (Perú — códigos RENIEC).
 * Usados por formularios de dirección en el frontend y en el admin.
 *
 * GET /api/v1/ubigeo/departments             → todos los departamentos
 * GET /api/v1/ubigeo/provinces?dep=01        → provincias de un departamento
 * GET /api/v1/ubigeo/districts?dep=15&prov=01 → distritos
 * GET /api/v1/ubigeo/search?name=Mira       → búsqueda por nombre de distrito
 */
@RestController
@RequestMapping("/api/v1/ubigeo")
@RequiredArgsConstructor
public class UbigeoController {

    private final UbigeoServiceImpl ubigeoService;

    @GetMapping("/departments")
    public ResponseEntity<List<Map<String, String>>> departments() {
        return ResponseEntity.ok(ubigeoService.getDepartments());
    }

    @GetMapping("/provinces")
    public ResponseEntity<List<Map<String, String>>> provinces(
            @RequestParam String dep) {
        return ResponseEntity.ok(ubigeoService.getProvinces(dep));
    }

    @GetMapping("/districts")
    public ResponseEntity<List<UbigeoResponse>> districts(
            @RequestParam String dep,
            @RequestParam String prov) {
        return ResponseEntity.ok(ubigeoService.getDistricts(dep, prov));
    }

    @GetMapping("/search")
    public ResponseEntity<List<UbigeoResponse>> search(
            @RequestParam String name) {
        return ResponseEntity.ok(ubigeoService.search(name));
    }
}
