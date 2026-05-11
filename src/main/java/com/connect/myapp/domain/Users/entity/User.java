package com.connect.myapp.domain.Users.entity;

import com.connect.myapp.domain.Subject.entity.CurrentSubject.UserSubject;
import com.connect.myapp.domain.Users.entity.enums.AcademicLevel;
import com.connect.myapp.domain.Users.entity.enums.UserRole;
import com.connect.myapp.domain.Users.entity.enums.UserStatus;
import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@org.hibernate.annotations.BatchSize(size = 50)
@Entity
@Table(name = "users", indexes = {
    @Index(name = "idx_user_email", columnList = "email"),
    @Index(name = "idx_user_username", columnList = "username"),
    @Index(name = "idx_user_college_id", columnList = "college_id")
})
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @Column(name = "auth_provider", nullable = false)
    private String authProvider; // GOOGLE

    @Column(name = "provider_id")
    private String providerId; // Google user ID

    @Column(name = "username", nullable = false, unique = true)  // Ensure username is unique
    private String username;

    @Column(name = "email", unique = true, updatable = false, nullable = false)
    private String email;

    @Column(name = "college_id", unique = true, nullable = false)
    private String collegeId;

    @Column(name = "profile_pic_url", length = 512)
    private String profilePicUrl;

    @Column(name = "resume_url", length = 512)
    private String resumeUrl;

    @Column(name = "banner_url", length = 512)
    private String bannerUrl;

    @Column(name = "first_name")
    private String firstName;

    @Column(name = "last_name")
    private String lastName;

    @Column(name = "is_professional")
    private boolean isProfessional;

    @Column(name = "bio", columnDefinition = "TEXT")
    private String bio;

    private String city;
    private String state;

    @Column(name = "current_company")
    private String currentCompany;

    @Column(name = "notifications_enabled")
    @Builder.Default
    private Boolean notificationsEnabled = true;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Column(name = "last_active")
    private LocalDateTime lastActive;

    @PrePersist
    protected void onCreate() {
        if (lastActive == null) lastActive = LocalDateTime.now();
        if (academicLevel == null) academicLevel = AcademicLevel.FOUNDATION;
    }

    @PreUpdate
    protected void onUpdate() {
        // lastActive is intentionally NOT updated here. 
        // It should only be updated via explicit tracking in AdminService.logActivity
    }

    // enums connected
    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false)
    @Builder.Default
    private UserRole role = UserRole.NORMAL_USER;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private UserStatus status;

    @jakarta.persistence.Convert(converter = com.connect.myapp.domain.Users.entity.enums.AcademicLevelConverter.class)
    @Column(name = "academic_level", nullable = false)
    private AcademicLevel academicLevel;

    // Relationships

    @org.hibernate.annotations.BatchSize(size = 20)
    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private java.util.Set<SocialLink> socialLinks = new java.util.HashSet<>();

    @org.hibernate.annotations.BatchSize(size = 20)
    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private java.util.Set<Project> projects = new java.util.HashSet<>();

    @org.hibernate.annotations.BatchSize(size = 20)
    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private java.util.Set<UserSkill> skills = new java.util.HashSet<>();

    @org.hibernate.annotations.BatchSize(size = 20)
    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private java.util.Set<UserSubject> subjects = new java.util.HashSet<>();

    @Override
    public boolean equals(Object o) {
        if (this == o)
            return true;
        if (!(o instanceof User))
            return false;
        User user = (User) o;
        return id != null && id.equals(user.id);
    }

    @Override
    public int hashCode() {
        return 31;
    }

    @Override
    public String toString() {
        return "User{" +
                "id=" + id +
                ", email='" + email + '\'' +
                ", firstName='" + firstName + '\'' +
                ", lastName='" + lastName + '\'' +
                ", role=" + role +
                ", status=" + status +
                ", academicLevel=" + academicLevel +
                '}';
    }
}
