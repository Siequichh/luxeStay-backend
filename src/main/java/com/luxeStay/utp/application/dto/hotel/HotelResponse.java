package com.luxeStay.utp.application.dto.hotel;

import com.luxeStay.utp.domain.entity.Hotel;

import java.math.BigDecimal;

/**
 * DTO de respuesta para datos de hotel en el panel de administración y del gestor.
 * city/country reemplazados por campos de ubigeo (Departamento → Provincia → Distrito).
 */
public record HotelResponse(
        Long    id,
        String  name,
        String  description,
        String  address,

        // Ubicación desde ubigeo
        Long    ubigeoId,
        String  reniecCode,
        String  departmentCode,
        String  departmentName,
        String  provinceCode,
        String  provinceName,
        String  districtName,

        // Gestor asignado (nullable)
        Long    managerId,
        String  managerName,

        String  timezone,
        Short   starRating,
        BigDecimal latitude,
        BigDecimal longitude,
        boolean active,
        int     roomTypeCount,
        int     roomCount
) {
    public static HotelResponse from(Hotel h) {
        return new HotelResponse(
                h.getId(),
                h.getName(),
                h.getDescription(),
                h.getAddress(),

                h.getUbigeo().getId(),
                h.getUbigeo().getReniecCode(),
                h.getUbigeo().getDepartmentCode(),
                h.getUbigeo().getDepartmentName(),
                h.getUbigeo().getProvinceCode(),
                h.getUbigeo().getProvinceName(),
                h.getUbigeo().getDistrictName(),

                h.getManager() != null ? h.getManager().getId()       : null,
                h.getManager() != null ? h.getManager().getFullName() : null,

                h.getTimezone(),
                h.getStarRating(),
                h.getLatitude(),
                h.getLongitude(),
                h.isActive(),
                h.getRoomTypes().size(),
                h.getRooms().size()
        );
    }
}
