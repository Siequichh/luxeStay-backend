package com.luxeStay.utp.domain.entity;

import com.luxeStay.utp.domain.audit.AuditableEntity;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;

/**
 * Jerarquía geográfica peruana: Departamento → Provincia → Distrito.
 * Datos cargados desde el CSV ubigeos.csv (códigos oficiales RENIEC).
 * Extiende AuditableEntity para auditoría automática vía Spring Data JPA.
 */
@Entity
@Table(name = "ubigeo")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
public class Ubigeo extends AuditableEntity {

    @Id
    private Long id;

    @Column(name = "department_code", length = 2, nullable = false)
    private String departmentCode;

    @Column(name = "province_code", length = 2, nullable = false)
    private String provinceCode;

    @Column(name = "district_code", length = 2, nullable = false)
    private String districtCode;

    @Column(name = "department_name", length = 150, nullable = false)
    private String departmentName;

    @Column(name = "province_name", length = 150, nullable = false)
    private String provinceName;

    @Column(name = "district_name", length = 150, nullable = false)
    private String districtName;

    @Column(name = "country", length = 50, nullable = false)
    private String country;

    /** Código oficial RENIEC de 6 dígitos. p.ej. "150101" = Lima, Lima, Lima. */
    @Column(name = "reniec_code", length = 6, nullable = false)
    private String reniecCode;

    /** 1 = activo, 0 = inactivo. Almacenado como SMALLINT para coincidir con el volcado. */
    @Column(name = "available", nullable = false)
    @Builder.Default
    private Short available = 1;

}
