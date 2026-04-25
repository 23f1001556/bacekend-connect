package com.connect.myapp.domain.Skills.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UserSkillDTO {

    private String skillName;  // Name of the skill

    // Constructor to create a DTO from the UserSkill entity
    public UserSkillDTO( String skillName) {
        this.skillName = skillName;
    }
}