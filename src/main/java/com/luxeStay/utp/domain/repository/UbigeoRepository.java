package com.luxeStay.utp.domain.repository;

import com.luxeStay.utp.domain.entity.Ubigeo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UbigeoRepository extends JpaRepository<Ubigeo, Long> {

    /** Todos los departamentos distintos (para el dropdown de departamentos en frontend). */
    @Query("SELECT DISTINCT u.departmentCode, u.departmentName FROM Ubigeo u " +
           "WHERE u.available = 1 ORDER BY u.departmentName")
    List<Object[]> findDistinctDepartments();

    /** Provincias para un código de departamento dado. */
    @Query("SELECT DISTINCT u.provinceCode, u.provinceName FROM Ubigeo u " +
           "WHERE u.departmentCode = :depCode AND u.available = 1 " +
           "ORDER BY u.provinceName")
    List<Object[]> findProvincesByDepartment(@Param("depCode") String departmentCode);

    /** Distritos para un department + provincia dados. */
    List<Ubigeo> findByDepartmentCodeAndProvinceCodeAndAvailableOrderByDistrictName(
            String departmentCode, String provinceCode, Short available);

    /** Búsqueda por texto en el nombre del distrito (para autocompletar direcciones). */
    List<Ubigeo> findByDistrictNameContainingIgnoreCaseAndAvailable(
            String name, Short available);

    /** Busca por código RENIEC exacto (6 dígitos). Usado al vincular hoteles a ubicaciones. */
    Optional<Ubigeo> findByReniecCode(String reniecCode);
}
