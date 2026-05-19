package com.luxeStay.utp.application.dto.ubigeo;

public record UbigeoResponse(
        Long id,
        String reniecCode,
        String departmentCode,
        String departmentName,
        String provinceCode,
        String provinceName,
        String districtCode,
        String districtName,
        String country
) {}
