package com.connect.myapp.domain.Users.entity.enums;

public enum AcademicLevel {
    FOUNDATION,
    DIPLOMA_PROGRAMMING,
    DIPLOMA_DATA_SCIENCE,
    BSC,
    BS,
    DEGREE;

    public static AcademicLevel fromString(String value) {
        if (value == null) return FOUNDATION;
        String normalized = value.trim().toUpperCase().replace(" ", "_");
        
        // Handle common variations
        if (normalized.contains("DIPLOMA") && normalized.contains("PROGRAMMING")) return DIPLOMA_PROGRAMMING;
        if (normalized.contains("DIPLOMA") && normalized.contains("DATA") && normalized.contains("SCIENCE")) return DIPLOMA_DATA_SCIENCE;
        if (normalized.equals("DIPLOMA")) return DIPLOMA_PROGRAMMING; // Fallback for old data
        
        try {
            return AcademicLevel.valueOf(normalized);
        } catch (IllegalArgumentException e) {
            return FOUNDATION; // Safe default
        }
    }
}

