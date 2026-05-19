package com.luxeStay.utp.infrastructure.util.converter;

import com.luxeStay.utp.domain.enumerate.DisplayableEnum;
import com.luxeStay.utp.domain.enumerate.NotificationType;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter(autoApply = true)
public class NotificationTypeConverter implements AttributeConverter<NotificationType, String> {

    @Override
    public String convertToDatabaseColumn(NotificationType attribute) {
        return attribute == null ? null : attribute.getCode();
    }

    @Override
    public NotificationType convertToEntityAttribute(String dbData) {
        return dbData == null ? null : DisplayableEnum.fromCode(NotificationType.class, dbData);
    }
}
