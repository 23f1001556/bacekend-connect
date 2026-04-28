package com.connect.myapp.domain.Users.service;

import com.connect.myapp.domain.Users.dto.UserPortfolioDTO;
import com.connect.myapp.domain.Users.dto.UserRegistrationDTO;
import com.connect.myapp.domain.Users.entity.User;
import com.connect.myapp.domain.Users.entity.enums.UserRole;
import com.connect.myapp.domain.Users.entity.enums.UserStatus;
import com.connect.myapp.domain.Users.repository.UserRepository;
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

    @Autowired
    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /**
     * Creates a new user during the onboarding process.
     * This is a standard user operation.
     */
    public User registerUser(UserRegistrationDTO registrationDTO) {
        String email = registrationDTO.getEmail();

        // Determine role and validate domain
        UserRole assignedRole;
        if ("sidhantsksk@gmail.com".equalsIgnoreCase(email)) {
            assignedRole = UserRole.ADMIN;
        } else if (email.endsWith("@ds.study.iitm.ac.in")) {
            assignedRole = UserRole.NORMAL_USER;
        } else {
            throw new RuntimeException("Access Denied: Only organization-specific emails are allowed.");
        }

        String collegeId = email.split("@")[0]; // Extract part before @

        User user = User.builder()
                .email(email)
                .collegeId(collegeId)
                .username(collegeId) // Used collegeId as default username
                .firstName(registrationDTO.getFirstName())
                .lastName(registrationDTO.getLastName())
                .providerId(registrationDTO.getProviderId())
                .authProvider(registrationDTO.getAuthProvider())
                .academicLevel(registrationDTO.getAcademicLevel())
                .state(registrationDTO.getState())
                .profilePicUrl(registrationDTO.getProfilePicUrl())
                .role(assignedRole)
                .status(UserStatus.ACTIVE)
                .build();

        return userRepository.save(user);
    }

    /**
     * Gets a user's data by their UUID.
     */
    public Optional<User> getUserById(UUID userId) {
        return userRepository.findById(userId);
    }

    // Gets a user's data by their username.

    public Optional<User> getUserByUsername(String username) {
        return userRepository.findByUsername(username);
    }

    public Optional<User> getUserByEmail(String email) {
        return userRepository.findByEmail(email);
    }

    public User updateProfile(UUID userId, UserPortfolioDTO updateDTO) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        // Only update fields allowed for users
        if (updateDTO.getFirstName() != null)
            user.setFirstName(updateDTO.getFirstName());
        if (updateDTO.getLastName() != null)
            user.setLastName(updateDTO.getLastName());
        if (updateDTO.getBio() != null)
            user.setBio(updateDTO.getBio());
        if (updateDTO.getProfilePicUrl() != null)
            user.setProfilePicUrl(updateDTO.getProfilePicUrl());
        if (updateDTO.getAcademicLevel() != null)
            user.setAcademicLevel(updateDTO.getAcademicLevel());
        if (updateDTO.getState() != null)
            user.setState(updateDTO.getState());
        if (updateDTO.getCurrentCompany() != null)
            user.setCurrentCompany(updateDTO.getCurrentCompany());

        return userRepository.save(user);
    }

    public List<User> searchUsers(String query) {
        return userRepository
                .findByFirstNameContainingIgnoreCaseOrLastNameContainingIgnoreCaseOrUsernameContainingIgnoreCase(
                        query, query, query);
    }

    public boolean isUsernameTaken(String username) {
        return userRepository.existsByUsername(username);
    }

    public boolean isEmailRegistered(String email) {
        return userRepository.existsByEmail(email);
    }

    public void deleteOwnAccount(UUID userId) {
        userRepository.deleteById(userId);
    }
}
