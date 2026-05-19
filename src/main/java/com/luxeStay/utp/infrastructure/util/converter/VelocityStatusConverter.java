package com.luxeStay.utp.infrastructure.util.converter;

import com.luxeStay.utp.domain.enumerate.DisplayableEnum;
import com.luxeStay.utp.domain.enumerate.VelocityStatus;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter(autoApply = true)
public class VelocityStatusConverter implements AttributeConverter<VelocityStatus, String> {

    @Override
    public String convertToDatabaseColumn(VelocityStatus attribute) {
        return attribute == null ? null : attribute.getCode();
    }

    @Override
    public VelocityStatus convertToEntityAttribute(String dbData) {
        return dbData == null ? null : DisplayableEnum.fromCode(VelocityStatus.class, dbData);
    }
}
