package com.connect.myapp.domain.Users.dto;

import com.connect.myapp.domain.Skills.dto.UserSkillDTO;
import com.connect.myapp.domain.Subject.dto.SubjectDTO;
import com.connect.myapp.domain.Users.entity.enums.AcademicLevel;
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
    private String email;
    private String firstName;
    private String lastName;
    private String userName;
    private String bio;
    private String profilePicUrl;

    private AcademicLevel academicLevel;
    private boolean isProfessional;

    private String state;
    private String currentCompany;
    private List<UserSkillDTO> skills;
    private List<SocialLinkDTO> socialLinks;
    private Set<SubjectDTO> currentSubjects;
}