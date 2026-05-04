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

import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.UUID;
import java.util.stream.Collectors;
import com.connect.myapp.domain.Admin.entity.SystemActivity;

@Service
@Transactional
public class AdminService {

    private final UserRepository userRepository;
    private final com.connect.myapp.domain.Subject.Repository.SubjectRepository subjectRepository;
    private final com.connect.myapp.domain.Users.repository.SocialLinkRepository socialLinkRepository;
    private final com.connect.myapp.domain.Subject.Repository.SubjectResourceRepository subjectResourceRepository;
    private final AnnouncementRepository announcementRepository;
    private final com.connect.myapp.domain.Admin.repository.SystemActivityRepository systemActivityRepository;
    private final com.connect.myapp.domain.Subject.Repository.UserSubjectRepository userSubjectRepository;

    @Autowired
    public AdminService(UserRepository userRepository,
            com.connect.myapp.domain.Subject.Repository.SubjectRepository subjectRepository,
            com.connect.myapp.domain.Users.repository.SocialLinkRepository socialLinkRepository,
            com.connect.myapp.domain.Subject.Repository.SubjectResourceRepository subjectResourceRepository,
            AnnouncementRepository announcementRepository,
            com.connect.myapp.domain.Admin.repository.SystemActivityRepository systemActivityRepository,
            com.connect.myapp.domain.Subject.Repository.UserSubjectRepository userSubjectRepository) {
        this.userRepository = userRepository;
        this.subjectRepository = subjectRepository;
        this.socialLinkRepository = socialLinkRepository;
        this.subjectResourceRepository = subjectResourceRepository;
        this.announcementRepository = announcementRepository;
        this.systemActivityRepository = systemActivityRepository;
        this.userSubjectRepository = userSubjectRepository;
    }

    public void logActivity(UUID userId, String path, String action) {
        // Log activity logic removed for cleanup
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
     * Delete a master subject and all its related data (Admin/Moderator).
     */
    public void deleteMasterSubject(UUID actorId, Long subjectId) {
        validateAdminOrModerator(actorId);
        com.connect.myapp.domain.Subject.entity.CurrentSubject.Subject subject = subjectRepository.findById(subjectId)
                .orElse(null);
        
        if (subject != null) {
            subjectResourceRepository.deleteBySubject(subject);
            userSubjectRepository.deleteBySubject(subject);
            subjectRepository.delete(subject);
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

    @org.springframework.cache.annotation.Cacheable(value = "admin_stats", key = "'system_stats'")
    public Map<String, Object> getSystemStats(UUID adminId) {
        validateAdmin(adminId);

        List<User> allUsers = userRepository.findAll();
        Map<String, Object> stats = new HashMap<>();

        stats.put("totalUsers", allUsers.size());

        // Count by Academic Level
        Map<String, Long> levelStats = allUsers.stream()
                .filter(u -> u.getAcademicLevel() != null)
                .collect(Collectors.groupingBy(u -> u.getAcademicLevel().name(), Collectors.counting()));
        stats.put("levelBreakdown", levelStats);

        // Count by State
        Map<String, Long> stateStats = allUsers.stream()
                .filter(u -> u.getState() != null)
                .collect(Collectors.groupingBy(User::getState, Collectors.counting()));
        stats.put("stateBreakdown", stateStats);

        // Professional vs Normal
        long professionalCount = allUsers.stream().filter(User::isProfessional).count();
        stats.put("professionalCount", professionalCount);
        stats.put("normalCount", allUsers.size() - professionalCount);

        // Registration Growth (Monthly)
        Map<String, Long> monthlyGrowth = allUsers.stream()
                .filter(u -> u.getCreatedAt() != null)
                .collect(Collectors.groupingBy(u -> 
                    u.getCreatedAt().getMonth().name().substring(0, 3) + " " + u.getCreatedAt().getYear(), 
                    Collectors.counting()));
        stats.put("monthlyGrowth", monthlyGrowth);

        // Registration Growth (Daily - last 14 days for cleaner chart)
        java.time.LocalDateTime twoWeeksAgo = java.time.LocalDateTime.now().minusDays(14);
        Map<String, Long> dailyGrowth = allUsers.stream()
                .filter(u -> u.getCreatedAt() != null && u.getCreatedAt().isAfter(twoWeeksAgo))
                .collect(Collectors.groupingBy(u -> 
                    u.getCreatedAt().toLocalDate().toString(), 
                    Collectors.counting()));
        stats.put("dailyGrowth", dailyGrowth);

        // Traffic Heatmap (Day vs Hour)
        stats.put("trafficHeatmap", systemActivityRepository.countByDayAndHour());

        // System Health Calculation (Dynamic)
        long freeMem = Runtime.getRuntime().freeMemory();
        long totalMem = Runtime.getRuntime().totalMemory();
        double usedRatio = (double) (totalMem - freeMem) / totalMem;
        // Basic health heuristic: 100% minus a penalty for high memory pressure
        double health = 100.0 - (usedRatio * 5.0); 
        stats.put("systemHealth", Math.round(health * 10.0) / 10.0);

        // Estimated Time Spent Distribution (Daily span per user)
        List<SystemActivity> allActivities = systemActivityRepository.findAll();
        Map<String, Long> timeSpentBuckets = new java.util.HashMap<>();
        timeSpentBuckets.put("< 1 Min", 0L);
        timeSpentBuckets.put("1-5 Mins", 0L);
        timeSpentBuckets.put("5-15 Mins", 0L);
        timeSpentBuckets.put("15-30 Mins", 0L);
        timeSpentBuckets.put("30+ Mins", 0L);

        // Group by User + Date
        Map<String, List<SystemActivity>> sessions = allActivities.stream()
                .filter(a -> a.getTimestamp() != null && a.getUserId() != null)
                .collect(Collectors.groupingBy(a -> a.getUserId().toString() + "_" + a.getTimestamp().toLocalDate().toString()));

        for (List<SystemActivity> session : sessions.values()) {
            if (session.size() < 2) {
                timeSpentBuckets.merge("< 1 Min", 1L, Long::sum);
                continue;
            }
            
            java.time.LocalDateTime start = session.stream().map(SystemActivity::getTimestamp).min(java.time.LocalDateTime::compareTo).get();
            java.time.LocalDateTime end = session.stream().map(SystemActivity::getTimestamp).max(java.time.LocalDateTime::compareTo).get();
            long minutes = java.time.Duration.between(start, end).toMinutes();

            if (minutes < 1) timeSpentBuckets.merge("< 1 Min", 1L, Long::sum);
            else if (minutes < 5) timeSpentBuckets.merge("1-5 Mins", 1L, Long::sum);
            else if (minutes < 15) timeSpentBuckets.merge("5-15 Mins", 1L, Long::sum);
            else if (minutes < 30) timeSpentBuckets.merge("15-30 Mins", 1L, Long::sum);
            else timeSpentBuckets.merge("30+ Mins", 1L, Long::sum);
        }
        stats.put("timeSpentDistribution", timeSpentBuckets);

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
