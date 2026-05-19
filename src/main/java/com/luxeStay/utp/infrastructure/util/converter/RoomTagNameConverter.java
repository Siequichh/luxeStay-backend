package com.luxeStay.utp.infrastructure.util.converter;

import com.luxeStay.utp.domain.enumerate.DisplayableEnum;
import com.luxeStay.utp.domain.enumerate.RoomTagName;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter(autoApply = true)
public class RoomTagNameConverter implements AttributeConverter<RoomTagName, String> {

    @Override
    public String convertToDatabaseColumn(RoomTagName attribute) {
        return attribute == null ? null : attribute.getCode();
    }

    @Override
    public RoomTagName convertToEntityAttribute(String dbData) {
        return dbData == null ? null : DisplayableEnum.fromCode(RoomTagName.class, dbData);
    }
}
