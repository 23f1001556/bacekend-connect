package com.connect.myapp.domain.Announcements.entity.enums;

public enum AnnouncementStatus {
    ACTIVE,
    EXPIRED,
    DELETED,
    FLAGGED;

    public static AnnouncementStatus fromString(String value) {
        if (value == null) return ACTIVE;
        String normalized = value.trim().toUpperCase().replace(" ", "_");
        try {
            return AnnouncementStatus.valueOf(normalized);
        } catch (IllegalArgumentException e) {
            return ACTIVE;
        }
    }
}
