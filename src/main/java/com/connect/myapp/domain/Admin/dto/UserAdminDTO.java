package com.connect.myapp.domain.Admin.dto;

import com.connect.myapp.domain.Users.entity.enums.UserRole;
import com.connect.myapp.domain.Users.entity.enums.UserStatus;
import lombok.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserAdminDTO {
    private UUID id;
    private String username;
    private String email;
    private String collegeId;
    private String firstName;
    private String lastName;
    private UserRole role;
    private UserStatus status;
    private String authProvider;
    private String providerId;
    private String academicLevel;
    private String city;
    private String state;
    private boolean isProfessional;
    private String profilePicUrl;
    private List<String> skills;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime lastActive;
}
