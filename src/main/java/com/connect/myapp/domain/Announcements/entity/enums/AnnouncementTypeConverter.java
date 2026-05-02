package com.connect.myapp.domain.Announcements.entity.enums;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter(autoApply = true)
public class AnnouncementTypeConverter implements AttributeConverter<AnnouncementType, String> {

    @Override
    public String convertToDatabaseColumn(AnnouncementType attribute) {
        if (attribute == null) return null;
        return attribute.name();
    }

    @Override
    public AnnouncementType convertToEntityAttribute(String dbData) {
        if (dbData == null) return null;
        return AnnouncementType.fromString(dbData);
    }
}
