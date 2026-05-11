package com.connect.myapp.domain.Users.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.connect.myapp.domain.Skills.dto.UserSkillDTO;
import com.connect.myapp.domain.Subject.dto.SubjectDTO;
import com.connect.myapp.domain.Users.entity.enums.AcademicLevel;
import com.connect.myapp.domain.Users.entity.enums.UserRole;
import com.connect.myapp.domain.Users.entity.enums.UserStatus;
import lombok.*;

import java.util.List;
import java.util.Set;

// UserProfileDTO "Public View"
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserPortfolioDTO {
    private java.util.UUID id;
    private String email;
    private String firstName;
    private String lastName;
    private String userName;
    private String bio;
    private String profilePicUrl;
    private String resumeUrl;
    private String bannerUrl;

    private String academicLevel;
    
    @JsonProperty("isProfessional")
    private boolean isProfessional;

    private String state;
    private String city;
    private String currentCompany;
    private List<UserSkillDTO> skills;
    private List<SocialLinkDTO> socialLinks;
    private Set<SubjectDTO> currentSubjects;

    private UserRole role;
    private UserStatus status;

    @JsonProperty("notificationsEnabled")
    private Boolean notificationsEnabled;
}