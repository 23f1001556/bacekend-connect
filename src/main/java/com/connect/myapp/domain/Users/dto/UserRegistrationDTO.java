package com.connect.myapp.domain.Users.dto;

import com.connect.myapp.domain.Users.entity.enums.AcademicLevel;
import lombok.*;

import java.util.Set;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserRegistrationDTO {
    private String email;
    private String firstName;
    private String lastName;

    private String providerId; // The unique ID from Google
    private String authProvider;

    // Essential fields for the first-time setup

    private AcademicLevel academicLevel;
    private String state;
    private String city;
    private String linkedin;
    private String github;
    private String instagram;
    private String website;
    private String profilePicUrl;
}
