package com.connect.myapp.domain.Admin.controller;

import com.connect.myapp.domain.Admin.dto.UserAdminDTO;
import com.connect.myapp.domain.Admin.service.AdminService;
import com.connect.myapp.domain.Users.entity.enums.UserRole;
import com.connect.myapp.domain.Users.entity.enums.UserStatus;
import com.connect.myapp.domain.Users.dto.UserPortfolioDTO;
import com.connect.myapp.domain.Users.mapper.UserMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.web.bind.annotation.*;

import com.connect.myapp.domain.Announcements.dto.AnnouncementDTO;
import com.connect.myapp.domain.Announcements.entity.Announcement;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AdminService adminService;
    private final UserMapper userMapper;

    @Autowired
    public AdminController(AdminService adminService, UserMapper userMapper) {
        this.adminService = adminService;
        this.userMapper = userMapper;
    }

    private UUID getAdminId(OAuth2User principal) {
        if (principal == null)
            return null;
        return adminService.getAdminIdByEmail(principal.getAttribute("email"));
    }

    /**
     * Get all users in the system.
     * Restricted to Admin.
     */
    @GetMapping("/users")
    public ResponseEntity<List<UserPortfolioDTO>> getAllUsers(@AuthenticationPrincipal OAuth2User principal) {
        UUID adminId = getAdminId(principal);
        if (adminId == null)
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();

        List<UserPortfolioDTO> portfolios = adminService.getAllUsers(adminId).stream()
                .map(adminDto -> userMapper.toPortfolioDTO(adminService.getUserById(adminDto.getId())))
                .collect(Collectors.toList());
        return ResponseEntity.ok(portfolios);
    }

    /**
     * Update a user's role.
     * Accessible by Admin (full) or Moderator (limited).
     */
    @PutMapping("/users/{targetUserId}/role")
    public ResponseEntity<Void> updateUserRole(
            @AuthenticationPrincipal OAuth2User principal,
            @PathVariable UUID targetUserId,
            @RequestParam UserRole role) {
        UUID adminId = getAdminId(principal);
        if (adminId == null)
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();

        adminService.updateUserRole(adminId, targetUserId, role);
        return ResponseEntity.ok().build();
    }

    @PutMapping("/users/{targetUserId}/status")
    public ResponseEntity<Void> updateUserStatus(
            @AuthenticationPrincipal OAuth2User principal,
            @PathVariable UUID targetUserId,
            @RequestParam UserStatus status) {
        UUID adminId = getAdminId(principal);
        if (adminId == null)
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();

        adminService.updateUserStatus(adminId, targetUserId, status);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/users/{targetUserId}")
    public ResponseEntity<Void> softDeleteUser(
            @AuthenticationPrincipal OAuth2User principal,
            @PathVariable UUID targetUserId) {
        UUID adminId = getAdminId(principal);
        if (adminId == null)
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();

        adminService.softDeleteUser(adminId, targetUserId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/announcements")
    public ResponseEntity<Announcement> createAnnouncement(
            @AuthenticationPrincipal OAuth2User principal,
            @RequestBody AnnouncementDTO dto) {
        UUID adminId = getAdminId(principal);
        if (adminId == null)
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();

        return ResponseEntity.ok(adminService.createAnnouncementAsAdmin(adminId, dto));
    }

    /**
     * Get system statistics.
     */
    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> getStats(@AuthenticationPrincipal OAuth2User principal) {
        UUID adminId = getAdminId(principal);
        if (adminId == null)
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();

        return ResponseEntity.ok(adminService.getSystemStats(adminId));
    }

    /**
     * Add a master subject to the system.
     */
    @PostMapping("/subjects")
    public ResponseEntity<Void> addSubject(
            @RequestHeader("X-User-Id") UUID adminId,
            @RequestParam String name) {
        adminService.addMasterSubject(adminId, name);
        return ResponseEntity.ok().build();
    }

    /**
     * Delete a master subject from the system.
     */
    @DeleteMapping("/subjects/{subjectId}")
    public ResponseEntity<Void> deleteSubject(
            @RequestHeader("X-User-Id") UUID actorId,
            @PathVariable Long subjectId) {
        adminService.deleteMasterSubject(actorId, subjectId);
        return ResponseEntity.noContent().build();
    }

    /**
     * Delete any social link.
     */
    @DeleteMapping("/social-links/{linkId}")
    public ResponseEntity<Void> deleteSocialLink(
            @RequestHeader("X-User-Id") UUID actorId,
            @PathVariable Long linkId) {
        adminService.deleteAnySocialLink(actorId, linkId);
        return ResponseEntity.noContent().build();
    }

    /**
     * Delete any subject resource.
     */
    @DeleteMapping("/subject-resources/{resourceId}")
    public ResponseEntity<Void> deleteSubjectResource(
            @RequestHeader("X-User-Id") UUID actorId,
            @PathVariable Long resourceId) {
        adminService.deleteAnySubjectResource(actorId, resourceId);
        return ResponseEntity.noContent().build();
    }

    /**
     * Log user activity.
     */
    @PostMapping("/track")
    public ResponseEntity<Void> trackActivity(
            @AuthenticationPrincipal OAuth2User principal,
            @RequestParam String path,
            @RequestParam String action) {
        UUID userId = null;
        if (principal != null) {
            String email = principal.getAttribute("email");
            // Find user by email (not just admin)
            com.connect.myapp.domain.Users.entity.User user = adminService.getUserByEmail(email);
            if (user != null)
                userId = user.getId();
        }

        adminService.logActivity(userId, path, action);
        return ResponseEntity.ok().build();
    }
}
