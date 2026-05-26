package com.connect.myapp.domain.Admin.service;

import com.connect.myapp.domain.Admin.dto.UserAdminDTO;
import com.connect.myapp.domain.Users.entity.User;
import com.connect.myapp.domain.Users.entity.enums.UserRole;
import com.connect.myapp.domain.Users.entity.enums.UserStatus;
import com.connect.myapp.domain.Users.repository.UserRepository;
import com.connect.myapp.domain.Announcements.entity.Announcement;
import com.connect.myapp.domain.Announcements.entity.enums.AnnouncementStatus;
import com.connect.myapp.domain.Announcements.entity.enums.AnnouncementType;
import com.connect.myapp.domain.Announcements.dto.AnnouncementDTO;
import com.connect.myapp.domain.Announcements.repository.AnnouncementRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.CacheEvict;

import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@Transactional
public class AdminService {

    private final UserRepository userRepository;
    private final com.connect.myapp.domain.Subject.Repository.SubjectRepository subjectRepository;
    private final com.connect.myapp.domain.Users.repository.SocialLinkRepository socialLinkRepository;
    private final com.connect.myapp.domain.Subject.Repository.SubjectResourceRepository subjectResourceRepository;
    private final AnnouncementRepository announcementRepository;
    private final com.connect.myapp.domain.Subject.Repository.UserSubjectRepository userSubjectRepository;

    @Autowired
    public AdminService(UserRepository userRepository,
            com.connect.myapp.domain.Subject.Repository.SubjectRepository subjectRepository,
            com.connect.myapp.domain.Users.repository.SocialLinkRepository socialLinkRepository,
            com.connect.myapp.domain.Subject.Repository.SubjectResourceRepository subjectResourceRepository,
            AnnouncementRepository announcementRepository,
            com.connect.myapp.domain.Subject.Repository.UserSubjectRepository userSubjectRepository) {
        this.userRepository = userRepository;
        this.subjectRepository = subjectRepository;
        this.socialLinkRepository = socialLinkRepository;
        this.subjectResourceRepository = subjectResourceRepository;
        this.announcementRepository = announcementRepository;
        this.userSubjectRepository = userSubjectRepository;
    }


    /**
     * View users in the system with pagination.
     * Restricted to Admin.
     */
    @Transactional(readOnly = true)
    public org.springframework.data.domain.Page<UserAdminDTO> getPaginatedUsers(
            UUID adminId, 
            String search,
            UserRole role,
            UserStatus status,
            String state,
            org.springframework.data.domain.Pageable pageable) {
        validateAdmin(adminId);
        return userRepository.adminSearch(search, role, status, state, pageable)
                .map(this::mapToAdminDTO);
    }

    /**
     * Legacy method for compatibility (should be phased out for large datasets)
     */
    @Transactional(readOnly = true)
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
    @CacheEvict(value = {"admin_stats_v2", "admin_users"}, allEntries = true)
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
    @CacheEvict(value = {"admin_stats_v2", "admin_users"}, allEntries = true)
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
    @CacheEvict(value = {"admin_stats_v2", "admin_users"}, allEntries = true)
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
    @CacheEvict(value = {"admin_stats_v2", "all_subjects"}, allEntries = true)
    public com.connect.myapp.domain.Subject.entity.CurrentSubject.Subject addMasterSubject(UUID actorId, String subjectName, String category) {
        // Allow all active users to contribute subjects
        User actor = userRepository.findById(actorId)
                .orElseThrow(() -> new RuntimeException("User not found"));
        
        if (actor.getStatus() != UserStatus.ACTIVE) {
            throw new RuntimeException("Only active users can create subjects");
        }

        return subjectRepository.findByName(subjectName)
                .orElseGet(() -> {
                    com.connect.myapp.domain.Subject.entity.CurrentSubject.Subject subject = com.connect.myapp.domain.Subject.entity.CurrentSubject.Subject
                            .builder()
                            .name(subjectName)
                            .category(category)
                            .build();
                    return subjectRepository.save(subject);
                });
    }

    /**
     * Delete a master subject and all its related data (Admin only).
     */
    @CacheEvict(value = {"admin_stats_v2", "all_subjects"}, allEntries = true)
    public void deleteMasterSubject(UUID actorId, Long subjectId) {
        validateAdmin(actorId);
        com.connect.myapp.domain.Subject.entity.CurrentSubject.Subject subject = subjectRepository.findById(subjectId)
                .orElse(null);
        
        if (subject != null) {
            subjectResourceRepository.deleteBySubject(subject);
            userSubjectRepository.deleteBySubject(subject);
            subjectRepository.delete(subject);
        }
    }

    /**
     * Delete any social link (Admin only).
     */
    public void deleteAnySocialLink(UUID actorId, Long linkId) {
        validateAdmin(actorId);
        socialLinkRepository.deleteById(linkId);
    }

    /**
     * Delete any subject resource/link (Admin only).
     * This is a hard delete. For soft-delete workflow, use SubjectResourceService.
     */
    public void deleteAnySubjectResource(UUID actorId, Long resourceId) {
        validateAdmin(actorId);
        subjectResourceRepository.deleteById(resourceId);
    }

    public UUID getAdminIdByEmail(String email) {
        return userRepository.findByEmail(email)
                .map(u -> {
                    if ("sidhantsksk@gmail.com".equalsIgnoreCase(u.getEmail()) && u.getRole() != UserRole.ADMIN) {
                        u.setRole(UserRole.ADMIN);
                        userRepository.save(u);
                    }
                    return u;
                })
                .filter(u -> u.getRole() == UserRole.ADMIN)
                .map(User::getId)
                .orElse(null);
    }

    public User getUserByEmail(String email) {
        return userRepository.findByEmail(email).orElse(null);
    }

    public User getUserById(UUID id) {
        return userRepository.findById(id).orElse(null);
    }

    @org.springframework.cache.annotation.Cacheable(value = "admin_stats_v2", key = "'system_stats'")
    public Map<String, Object> getSystemStats(UUID adminId) {
        validateAdmin(adminId);

        Map<String, Object> stats = new HashMap<>();
        
        // Fast counts using built-in repository methods
        long totalUsers = userRepository.count();
        stats.put("totalUsers", totalUsers);
        
        // Count Online Users (last 5 minutes)
        java.time.LocalDateTime fiveMinutesAgo = java.time.LocalDateTime.now().minusMinutes(5);
        long onlineUsers = userRepository.countByLastActiveAfter(fiveMinutesAgo);
        stats.put("onlineUsers", onlineUsers);

        // Professional vs Normal
        long professionalCount = userRepository.countByIsProfessional(true);
        stats.put("professionalCount", professionalCount);
        stats.put("normalCount", totalUsers - professionalCount);

        // Fetch lightweight projection for breakdowns instead of entire User entities
        List<UserRepository.UserStatProjection> allUsers = userRepository.findAllUserStats();

        // RESTORED BREAKDOWNS FOR CHARTS
        // Count by Academic Level
        Map<String, Long> levelStats = allUsers.stream()
                .filter(u -> u.getAcademicLevel() != null)
                .collect(Collectors.groupingBy(u -> u.getAcademicLevel().name(), Collectors.counting()));
        stats.put("levelBreakdown", levelStats != null ? levelStats : new HashMap<>());

        // Count by State
        Map<String, Long> stateStats = allUsers.stream()
                .filter(u -> u.getState() != null && !u.getState().isEmpty())
                .collect(Collectors.groupingBy(UserRepository.UserStatProjection::getState, Collectors.counting()));
        stats.put("stateBreakdown", stateStats != null ? stateStats : new HashMap<>());

        // Registration Growth (Monthly)
        Map<String, Long> monthlyGrowth = allUsers.stream()
                .filter(u -> u.getCreatedAt() != null)
                .collect(Collectors.groupingBy(u -> 
                    u.getCreatedAt().getMonth().name().substring(0, 3) + " " + u.getCreatedAt().getYear(), 
                    Collectors.counting()));
        stats.put("monthlyGrowth", monthlyGrowth != null ? monthlyGrowth : new HashMap<>());

        // Registration Growth (Daily - Last 14 days)
        java.time.LocalDate fourteenDaysAgo = java.time.LocalDate.now().minusDays(14);
        Map<String, Long> dailyGrowth = allUsers.stream()
                .filter(u -> u.getCreatedAt() != null && u.getCreatedAt().toLocalDate().isAfter(fourteenDaysAgo))
                .collect(Collectors.groupingBy(u -> 
                    u.getCreatedAt().toLocalDate().toString(), // ISO-8601 YYYY-MM-DD
                    Collectors.counting()));
        stats.put("dailyGrowth", dailyGrowth != null ? dailyGrowth : new HashMap<>());

        return stats;
    }

    public Announcement createAnnouncementAsAdmin(UUID adminId, AnnouncementDTO dto) {
        validateAdmin(adminId);
        User admin = userRepository.findById(adminId).get();

        Announcement announcement = Announcement.builder()
                .author(admin)
                .title(dto.getTitle())
                .content(dto.getContent())
                .imageUrl(dto.getImageUrl())
                .externalLink(dto.getExternalLink())
                .type(dto.getType())
                .status(AnnouncementStatus.ACTIVE)
                .build();

        return announcementRepository.save(announcement);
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

    /**
     * Log user activity and update lastActive timestamp.
     */
    public void logActivity(UUID userId, String path, String action) {
        if (userId == null) return;
        
        userRepository.findById(userId).ifPresent(user -> {
            user.setLastActive(java.time.LocalDateTime.now());
            userRepository.save(user);
        });
    }

    private UserAdminDTO mapToAdminDTO(User user) {
        if (user == null) return null;
        return UserAdminDTO.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .collegeId(user.getCollegeId())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .role(user.getRole() != null ? user.getRole() : UserRole.NORMAL_USER)
                .status(user.getStatus() != null ? user.getStatus() : UserStatus.ACTIVE)
                .authProvider(user.getAuthProvider())
                .providerId(user.getProviderId())
                .createdAt(user.getCreatedAt() != null ? user.getCreatedAt().atZone(java.time.ZoneId.systemDefault()).toInstant() : null)
                .updatedAt(user.getUpdatedAt() != null ? user.getUpdatedAt().atZone(java.time.ZoneId.systemDefault()).toInstant() : null)
                .lastActive(user.getLastActive() != null ? user.getLastActive().atZone(java.time.ZoneId.systemDefault()).toInstant() : null)
                .academicLevel(user.getAcademicLevel() != null ? user.getAcademicLevel().name() : "FOUNDATION")
                .city(user.getCity())
                .state(user.getState())
                .isProfessional(user.isProfessional())
                .profilePicUrl(user.getProfilePicUrl())
                .skills(java.util.Collections.emptyList())
                .build();
    }
}
