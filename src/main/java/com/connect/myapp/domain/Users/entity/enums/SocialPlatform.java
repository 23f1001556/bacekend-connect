package com.connect.myapp.domain.Users.entity.enums;

public enum SocialPlatform {
    GITHUB,
    LEETCODE,
    LINKEDIN,
    INSTAGRAM,
    PORTFOLIO,
    KAGGLE,
    CODECHEF,
    OTHER;

    public static SocialPlatform fromString(String value) {
        if (value == null) return OTHER;
        String normalized = value.trim().toUpperCase().replace(" ", "_");
        try {
            return SocialPlatform.valueOf(normalized);
        } catch (IllegalArgumentException e) {
            // Fallback for common variations
            if (normalized.contains("WEBSITE")) return PORTFOLIO;
            if (normalized.contains("LINKED")) return LINKEDIN;
            return OTHER;
        }
    }
}
