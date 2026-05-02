package com.connect.myapp.domain.Announcements.entity.enums;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter(autoApply = true)
public class AnnouncementStatusConverter implements AttributeConverter<AnnouncementStatus, String> {

    @Override
    public String convertToDatabaseColumn(AnnouncementStatus attribute) {
        if (attribute == null) return null;
        return attribute.name();
    }

    @Override
    public AnnouncementStatus convertToEntityAttribute(String dbData) {
        if (dbData == null) return null;
        return AnnouncementStatus.fromString(dbData);
    }
}
