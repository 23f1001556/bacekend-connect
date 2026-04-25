package com.connect.myapp.domain.Admin.service;

import com.connect.myapp.domain.Admin.dto.UserAdminDTO;
import com.connect.myapp.domain.Users.entity.User;
import com.connect.myapp.domain.Users.entity.enums.UserRole;
import com.connect.myapp.domain.Users.entity.enums.UserStatus;
import com.connect.myapp.domain.Users.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@Transactional
public class AdminService {

    private final UserRepository userRepository;
    private final com.connect.myapp.domain.Subject.Repository.SubjectRepository subjectRepository;
    private final com.connect.myapp.domain.Users.repository.SocialLinkRepository socialLinkRepository;
    private final com.connect.myapp.domain.Subject.Repository.SubjectResourceRepository subjectResourceRepository;

    @Autowired
    public AdminService(UserRepository userRepository, 
                        com.connect.myapp.domain.Subject.Repository.SubjectRepository subjectRepository,
                        com.connect.myapp.domain.Users.repository.SocialLinkRepository socialLinkRepository,
                        com.connect.myapp.domain.Subject.Repository.SubjectResourceRepository subjectResourceRepository) {
        this.userRepository = userRepository;
        this.subjectRepository = subjectRepository;
        this.socialLinkRepository = socialLinkRepository;
        this.subjectResourceRepository = subjectResourceRepository;
    }

    /**
     * View all users in the system.
     * Restricted to Admin.
     */
    public List<UserAdminDTO> getAllUsers(UUID adminId) {
        validateAdmin(adminId);
        return userRepository.findAll().stream()
                .map(this::mapToAdminDTO)
                .collect(Collectors.toList());
    }

    /**
     * Update a user's role.
     * Admin: Can set any role.
     * Moderator: Can only set MODERATOR role and cannot touch ADMINs.
     */
    public UserAdminDTO updateUserRole(UUID actorId, UUID targetUserId, UserRole newRole) {
        User actor = userRepository.findById(actorId)
                .orElseThrow(() -> new RuntimeException("Actor not found"));
        User target = userRepository.findById(targetUserId)
                .orElseThrow(() -> new RuntimeException("Target user not found"));

        if (actor.getRole() == UserRole.ADMIN) {
            // Admin can do anything
            target.setRole(newRole);
        } else if (actor.getRole() == UserRole.MODERATOR) {
            // Moderator constraints
            if (target.getRole() == UserRole.ADMIN) {
                throw new RuntimeException("Moderators cannot modify Admins");
            }
            if (newRole == UserRole.ADMIN) {
                throw new RuntimeException("Moderators cannot promote to Admin");
            }
            target.setRole(newRole);
        } else {
            throw new RuntimeException("Access denied: Insufficient permissions");
        }

        return mapToAdminDTO(userRepository.save(target));
    }

    /**
     * Update a user's status (e.g., BAN, ACTIVE).
     * Restricted to Admin or Moderator.
     */
    public UserAdminDTO updateUserStatus(UUID actorId, UUID targetUserId, UserStatus newStatus) {
        User actor = userRepository.findById(actorId)
                .orElseThrow(() -> new RuntimeException("Actor not found"));
        User target = userRepository.findById(targetUserId)
                .orElseThrow(() -> new RuntimeException("Target user not found"));

        if (actor.getRole() != UserRole.ADMIN && actor.getRole() != UserRole.MODERATOR) {
            throw new RuntimeException("Access denied: Insufficient permissions");
        }

        if (actor.getRole() == UserRole.MODERATOR && target.getRole() == UserRole.ADMIN) {
            throw new RuntimeException("Moderators cannot modify Admins");
        }

        target.setStatus(newStatus);
        return mapToAdminDTO(userRepository.save(target));
    }

    /**
     * Soft delete a user profile (Sets status to DELETED).
     */
    public void softDeleteUser(UUID adminId, UUID targetUserId) {
        validateAdmin(adminId);
        User target = userRepository.findById(targetUserId)
                .orElseThrow(() -> new RuntimeException("User not found"));
        target.setStatus(UserStatus.DELETED);
        userRepository.save(target);
    }

    /**
     * Add a new master subject to the system.
     */
    public void addMasterSubject(UUID adminId, com.connect.myapp.domain.Subject.entity.enums.AllSubject subjectEnum) {
        validateAdmin(adminId);
        if (subjectRepository.findByName(subjectEnum).isEmpty()) {
            com.connect.myapp.domain.Subject.entity.CurrentSubject.Subject subject = 
                com.connect.myapp.domain.Subject.entity.CurrentSubject.Subject.builder()
                    .name(subjectEnum)
                    .build();
            subjectRepository.save(subject);
        }
    }

    /**
     * Delete any social link (Admin/Moderator).
     */
    public void deleteAnySocialLink(UUID actorId, Long linkId) {
        validateAdminOrModerator(actorId);
        socialLinkRepository.deleteById(linkId);
    }

    /**
     * Delete any subject resource/link (Admin/Moderator).
     */
    public void deleteAnySubjectResource(UUID actorId, Long resourceId) {
        validateAdminOrModerator(actorId);
        subjectResourceRepository.deleteById(resourceId);
    }

    private void validateAdminOrModerator(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));
        if (user.getRole() != UserRole.ADMIN && user.getRole() != UserRole.MODERATOR) {
            throw new RuntimeException("Access denied: Admin or Moderator role required");
        }
    }

    private void validateAdmin(UUID adminId) {
        User user = userRepository.findById(adminId)
                .orElseThrow(() -> new RuntimeException("User not found"));
        if (user.getRole() != UserRole.ADMIN) {
            throw new RuntimeException("Access denied: Admin role required");
        }
    }

    private UserAdminDTO mapToAdminDTO(User user) {
        return UserAdminDTO.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .collegeId(user.getCollegeId())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .role(user.getRole())
                .status(user.getStatus())
                .authProvider(user.getAuthProvider())
                .providerId(user.getProviderId())
                .createdAt(user.getCreatedAt())
                .updatedAt(user.getUpdatedAt())
                .build();
    }
}
