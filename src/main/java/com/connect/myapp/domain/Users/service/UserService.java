package com.connect.myapp.domain.Users.service;

import com.connect.myapp.domain.Users.dto.UserPortfolioDTO;
import com.connect.myapp.domain.Users.dto.UserRegistrationDTO;
import com.connect.myapp.domain.Users.entity.User;
import com.connect.myapp.domain.Users.entity.enums.UserRole;
import com.connect.myapp.domain.Users.entity.enums.UserStatus;
import com.connect.myapp.domain.Users.repository.UserRepository;
import com.connect.myapp.domain.Subject.service.SubjectService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@Transactional
public class UserService {

    private final UserRepository userRepository;
    private final SubjectService subjectService;
    private final com.connect.myapp.domain.Users.repository.SocialLinkRepository socialLinkRepository;
    private final com.connect.myapp.domain.Users.repository.UserSkillRepository userSkillRepository;
    private final com.connect.myapp.domain.Skills.repository.SkillRepository skillRepository;

    @Autowired
    public UserService(UserRepository userRepository, 
                       SubjectService subjectService,
                       com.connect.myapp.domain.Users.repository.SocialLinkRepository socialLinkRepository,
                       com.connect.myapp.domain.Users.repository.UserSkillRepository userSkillRepository,
                       com.connect.myapp.domain.Skills.repository.SkillRepository skillRepository) {
        this.userRepository = userRepository;
        this.subjectService = subjectService;
        this.socialLinkRepository = socialLinkRepository;
        this.userSkillRepository = userSkillRepository;
        this.skillRepository = skillRepository;
    }

    public User registerUser(UserRegistrationDTO registrationDTO) {
        String email = registrationDTO.getEmail();

        UserRole assignedRole;
        if ("sidhantsksk@gmail.com".equalsIgnoreCase(email)) {
            assignedRole = UserRole.ADMIN;
        } else if (email.endsWith("@ds.study.iitm.ac.in") || email.endsWith("@study.iitm.ac.in")) {
            assignedRole = UserRole.NORMAL_USER;
        } else {
            throw new RuntimeException("Access Denied: Only organization-specific emails are allowed.");
        }

        String collegeId = email.split("@")[0];

        User user = User.builder()
                .email(email)
                .collegeId(collegeId)
                .username(collegeId)
                .firstName(registrationDTO.getFirstName())
                .lastName(registrationDTO.getLastName())
                .providerId(registrationDTO.getProviderId())
                .authProvider(registrationDTO.getAuthProvider())
                .academicLevel(registrationDTO.getAcademicLevel())
                .state(registrationDTO.getState())
                .city(registrationDTO.getCity())
                .profilePicUrl(registrationDTO.getProfilePicUrl())
                .role(assignedRole)
                .status(UserStatus.ACTIVE)
                .build();

        User savedUser = userRepository.save(user);

        if (registrationDTO.getCurrentSubjects() != null) {
            subjectService.enrollUserInSubjects(savedUser, registrationDTO.getCurrentSubjects());
        }

        return savedUser;
    }

    public Optional<User> getUserById(UUID userId) {
        return userRepository.findById(userId);
    }

    public Optional<User> getUserByUsername(String username) {
        return userRepository.findByUsername(username);
    }

    public Optional<User> getUserByEmail(String email) {
        return userRepository.findByEmail(email);
    }

    public User updateProfile(UUID userId, UserPortfolioDTO updateDTO) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (updateDTO.getBio() != null) user.setBio(updateDTO.getBio());
        if (updateDTO.getProfilePicUrl() != null) user.setProfilePicUrl(updateDTO.getProfilePicUrl());
        if (updateDTO.getAcademicLevel() != null) user.setAcademicLevel(updateDTO.getAcademicLevel());
        if (updateDTO.getState() != null) user.setState(updateDTO.getState());
        if (updateDTO.getCity() != null) user.setCity(updateDTO.getCity());
        if (updateDTO.getCurrentCompany() != null) user.setCurrentCompany(updateDTO.getCurrentCompany());
        user.setProfessional(updateDTO.isProfessional());

        // Update Social Links
        if (updateDTO.getSocialLinks() != null) {
            socialLinkRepository.deleteByUser(user);
            List<com.connect.myapp.domain.Users.entity.SocialLink> newLinks = updateDTO.getSocialLinks().stream()
                .map(dto -> com.connect.myapp.domain.Users.entity.SocialLink.builder()
                    .platform(com.connect.myapp.domain.Users.entity.enums.SocialPlatform.valueOf(dto.getPlatform().toUpperCase()))
                    .url(dto.getUrl())
                    .label(dto.getLabel())
                    .user(user)
                    .build())
                .collect(java.util.stream.Collectors.toList());
            user.setSocialLinks(newLinks);
        }

        // Update Skills
        if (updateDTO.getSkills() != null) {
            userSkillRepository.deleteByUser(user);
            List<com.connect.myapp.domain.Users.entity.UserSkill> newSkills = updateDTO.getSkills().stream()
                .map(dto -> {
                    com.connect.myapp.domain.Skills.entity.Skill skill = skillRepository.findByName(dto.getSkillName())
                        .orElseGet(() -> {
                            com.connect.myapp.domain.Skills.entity.Skill s = new com.connect.myapp.domain.Skills.entity.Skill();
                            s.setName(dto.getSkillName());
                            // Simple auto-icon assignment
                            String name = dto.getSkillName().toLowerCase();
                            if (name.contains("java")) s.setIcon("fa-java");
                            else if (name.contains("python")) s.setIcon("fa-python");
                            else if (name.contains("react")) s.setIcon("fa-react");
                            else if (name.contains("js") || name.contains("javascript")) s.setIcon("fa-code");
                            else if (name.contains("css")) s.setIcon("fa-css3");
                            else if (name.contains("html")) s.setIcon("fa-html5");
                            else if (name.contains("sql") || name.contains("database")) s.setIcon("fa-database");
                            else if (name.contains("git")) s.setIcon("fa-git");
                            else if (name.contains("aws")) s.setIcon("fa-aws");
                            else s.setIcon("fa-bolt"); // Default
                            return skillRepository.save(s);
                        });
                    com.connect.myapp.domain.Users.entity.UserSkill us = new com.connect.myapp.domain.Users.entity.UserSkill();
                    us.setUser(user);
                    us.setSkill(skill);
                    return us;
                })
                .collect(java.util.stream.Collectors.toList());
            user.setSkills(newSkills);
        }

        return userRepository.save(user);
    }

    public List<User> searchUsers(String query) {
        return userRepository.findByFirstNameContainingIgnoreCaseOrLastNameContainingIgnoreCaseOrUsernameContainingIgnoreCase(query, query, query);
    }

    public List<User> filterUsers(String state, String subjectName) {
        com.connect.myapp.domain.Subject.entity.enums.AllSubject subjectEnum = null;
        if (subjectName != null && !subjectName.trim().isEmpty()) {
            try {
                subjectEnum = com.connect.myapp.domain.Subject.entity.enums.AllSubject.valueOf(subjectName.toUpperCase());
            } catch (IllegalArgumentException e) {
                // Ignore invalid subject names or return empty list
            }
        }
        return userRepository.findByStateAndSubjectFilter(state, subjectEnum);
    }

    public boolean isUsernameTaken(String username) {
        return userRepository.existsByUsername(username);
    }

    public boolean isEmailRegistered(String email) {
        return userRepository.existsByEmail(email);
    }

    public User saveRawUser(User user) {
        return userRepository.save(user);
    }

    public void deleteOwnAccount(UUID userId) {
        userRepository.deleteById(userId);
    }
}
