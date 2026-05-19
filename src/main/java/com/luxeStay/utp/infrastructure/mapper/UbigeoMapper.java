package com.luxeStay.utp.infrastructure.mapper;

import com.luxeStay.utp.application.dto.ubigeo.UbigeoResponse;
import com.luxeStay.utp.domain.entity.Ubigeo;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface UbigeoMapper {

    UbigeoResponse toDto(Ubigeo ubigeo);
}
