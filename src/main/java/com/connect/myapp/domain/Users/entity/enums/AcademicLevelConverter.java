package com.connect.myapp.domain.Users.entity.enums;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter(autoApply = true)
public class AcademicLevelConverter implements AttributeConverter<AcademicLevel, String> {

    @Override
    public String convertToDatabaseColumn(AcademicLevel attribute) {
        if (attribute == null) return null;
        return attribute.name();
    }

    @Override
    public AcademicLevel convertToEntityAttribute(String dbData) {
        if (dbData == null) return null;
        return AcademicLevel.fromString(dbData);
    }
}
