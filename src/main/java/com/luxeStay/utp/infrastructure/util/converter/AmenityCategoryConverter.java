package com.luxeStay.utp.infrastructure.util.converter;

import com.luxeStay.utp.domain.enumerate.AmenityCategory;
import com.luxeStay.utp.domain.enumerate.DisplayableEnum;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter(autoApply = true)
public class AmenityCategoryConverter implements AttributeConverter<AmenityCategory, String> {

    @Override
    public String convertToDatabaseColumn(AmenityCategory attribute) {
        return attribute == null ? null : attribute.getCode();
    }

    @Override
    public AmenityCategory convertToEntityAttribute(String dbData) {
        return dbData == null ? null : DisplayableEnum.fromCode(AmenityCategory.class, dbData);
    }
}
