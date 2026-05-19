package com.luxeStay.utp.infrastructure.util.converter;

import com.luxeStay.utp.domain.enumerate.AuditAction;
import com.luxeStay.utp.domain.enumerate.DisplayableEnum;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter(autoApply = true)
public class AuditActionConverter implements AttributeConverter<AuditAction, String> {

    @Override
    public String convertToDatabaseColumn(AuditAction attribute) {
        return attribute == null ? null : attribute.getCode();
    }

    @Override
    public AuditAction convertToEntityAttribute(String dbData) {
        return dbData == null ? null : DisplayableEnum.fromCode(AuditAction.class, dbData);
    }
}
