package com.connect.myapp.domain.Announcements.entity.enums;

public enum AnnouncementType {
    NEWS,
    OPPORTUNITY,
    EVENT,
    REFERRAL,
    INTERNSHIP,
    FULLTIME,
    GENERAL;

    public static AnnouncementType fromString(String value) {
        if (value == null) return GENERAL;
        String normalized = value.trim().toUpperCase().replace(" ", "_");
        try {
            return AnnouncementType.valueOf(normalized);
        } catch (IllegalArgumentException e) {
            return GENERAL;
        }
    }
}
