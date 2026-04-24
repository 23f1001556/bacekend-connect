package com.connect.myapp.domain.Users.entity.enums;

public enum UserStatus {
    ACTIVE,
    DEACTIVATED,   // user chose to leave (soft delete)
    SUSPENDED,     // banned temporarily/permanently
    DELETED        // optional, for hard delete marker
}
