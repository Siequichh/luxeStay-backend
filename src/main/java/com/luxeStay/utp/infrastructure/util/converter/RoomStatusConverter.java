package com.luxeStay.utp.infrastructure.util.converter;

import com.luxeStay.utp.domain.enumerate.DisplayableEnum;
import com.luxeStay.utp.domain.enumerate.RoomStatus;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter(autoApply = true)
public class RoomStatusConverter implements AttributeConverter<RoomStatus, String> {

    @Override
    public String convertToDatabaseColumn(RoomStatus attribute) {
        return attribute == null ? null : attribute.getCode();
    }

    @Override
    public RoomStatus convertToEntityAttribute(String dbData) {
        return dbData == null ? null : DisplayableEnum.fromCode(RoomStatus.class, dbData);
    }
}
