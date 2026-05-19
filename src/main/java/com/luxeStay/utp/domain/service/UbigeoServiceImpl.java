package com.luxeStay.utp.domain.service;

import com.luxeStay.utp.application.dto.ubigeo.UbigeoResponse;
import com.luxeStay.utp.domain.repository.UbigeoRepository;
import com.luxeStay.utp.infrastructure.mapper.UbigeoMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class UbigeoServiceImpl {

    private final UbigeoRepository ubigeoRepository;
    private final UbigeoMapper     ubigeoMapper;

    /** Devuelve pares [{code, name}] para todos los departamentos. */
    @Transactional(readOnly = true)
    public List<Map<String, String>> getDepartments() {
        return ubigeoRepository.findDistinctDepartments().stream()
                .map(row -> Map.of(
                        "code", (String) row[0],
                        "name", (String) row[1]))
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<Map<String, String>> getProvinces(String departmentCode) {
        return ubigeoRepository.findProvincesByDepartment(departmentCode).stream()
                .map(row -> Map.of(
                        "code", (String) row[0],
                        "name", (String) row[1]))
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<UbigeoResponse> getDistricts(String departmentCode, String provinceCode) {
        return ubigeoRepository
                .findByDepartmentCodeAndProvinceCodeAndAvailableOrderByDistrictName(
                        departmentCode, provinceCode, (short) 1)
                .stream()
                .map(ubigeoMapper::toDto)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<UbigeoResponse> search(String name) {
        return ubigeoRepository
                .findByDistrictNameContainingIgnoreCaseAndAvailable(name, (short) 1)
                .stream()
                .map(ubigeoMapper::toDto)
                .collect(Collectors.toList());
    }
}
