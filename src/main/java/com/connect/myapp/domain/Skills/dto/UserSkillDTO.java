package com.connect.myapp.domain.Skills.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class UserSkillDTO {

    private String skillName;  
    private String icon;

    public UserSkillDTO(String skillName) {
        this.skillName = skillName;
    }
}