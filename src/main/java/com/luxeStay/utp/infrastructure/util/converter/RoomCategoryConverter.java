package com.luxeStay.utp.infrastructure.util.converter;

import com.luxeStay.utp.domain.enumerate.DisplayableEnum;
import com.luxeStay.utp.domain.enumerate.RoomCategory;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter(autoApply = true)
public class RoomCategoryConverter implements AttributeConverter<RoomCategory, String> {

    @Override
    public String convertToDatabaseColumn(RoomCategory attribute) {
        return attribute == null ? null : attribute.getCode();
    }

    @Override
    public RoomCategory convertToEntityAttribute(String dbData) {
        return dbData == null ? null : DisplayableEnum.fromCode(RoomCategory.class, dbData);
    }
}
