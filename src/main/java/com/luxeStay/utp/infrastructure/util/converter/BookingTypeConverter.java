package com.luxeStay.utp.infrastructure.util.converter;

import com.luxeStay.utp.domain.enumerate.BookingType;
import com.luxeStay.utp.domain.enumerate.DisplayableEnum;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter(autoApply = true)
public class BookingTypeConverter implements AttributeConverter<BookingType, String> {

    @Override
    public String convertToDatabaseColumn(BookingType attribute) {
        return attribute == null ? null : attribute.getCode();
    }

    @Override
    public BookingType convertToEntityAttribute(String dbData) {
        return dbData == null ? null : DisplayableEnum.fromCode(BookingType.class, dbData);
    }
}
