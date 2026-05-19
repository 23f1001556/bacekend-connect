package com.connect.myapp.domain.Admin.controller;

import com.connect.myapp.domain.Admin.dto.UserAdminDTO;
import com.connect.myapp.domain.Admin.service.AdminService;
import com.connect.myapp.domain.Subject.dto.SubjectResourceDTO;
import com.connect.myapp.domain.Subject.service.SubjectResourceService;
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
    private final SubjectResourceService resourceService;

    @Autowired
    public AdminController(AdminService adminService, UserMapper userMapper, SubjectResourceService resourceService) {
        this.adminService = adminService;
        this.userMapper = userMapper;
        this.resourceService = resourceService;
    }

    private UUID getAdminId(OAuth2User principal, String headerUserIdStr) {
        if (principal != null) {
            return adminService.getAdminIdByEmail(principal.getAttribute("email"));
        }
        if (headerUserIdStr != null && !headerUserIdStr.isBlank() && !"null".equalsIgnoreCase(headerUserIdStr) && !"undefined".equalsIgnoreCase(headerUserIdStr)) {
            try {
                UUID headerUserId = UUID.fromString(headerUserIdStr);
                com.connect.myapp.domain.Users.entity.User user = adminService.getUserById(headerUserId);
                if (user != null && user.getRole() == com.connect.myapp.domain.Users.entity.enums.UserRole.ADMIN) {
                    return headerUserId;
                }
            } catch (IllegalArgumentException e) {
                System.err.println(">>> [AdminController] Invalid UUID format in X-User-Id header: " + headerUserIdStr);
            }
        }
        return null;
    }

    /**
     * Get all users in the system.
     * Restricted to Admin.
     */
    @GetMapping("/users")
    public ResponseEntity<org.springframework.data.domain.Page<UserAdminDTO>> getPaginatedUsers(
            @AuthenticationPrincipal OAuth2User principal,
            @RequestHeader(value = "X-User-Id", required = false) String headerUserIdStr,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) UserRole role,
            @RequestParam(required = false) UserStatus status,
            @RequestParam(required = false) String state,
            @org.springframework.data.web.PageableDefault(size = 50, sort = "createdAt", direction = org.springframework.data.domain.Sort.Direction.DESC) org.springframework.data.domain.Pageable pageable) {
        UUID adminId = getAdminId(principal, headerUserIdStr);
        if (adminId == null)
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        
        return ResponseEntity.ok(adminService.getPaginatedUsers(adminId, search, role, status, state, pageable));
    }

    /**
     * Update a user's role.
     * Accessible by Admin (full) or Moderator (limited).
     */
    @PutMapping("/users/{targetUserId}/role")
    public ResponseEntity<Void> updateUserRole(
            @AuthenticationPrincipal OAuth2User principal,
            @RequestHeader(value = "X-User-Id", required = false) String headerUserIdStr,
            @PathVariable UUID targetUserId,
            @RequestParam UserRole role) {
        UUID adminId = getAdminId(principal, headerUserIdStr);
        if (adminId == null)
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();

        adminService.updateUserRole(adminId, targetUserId, role);
        return ResponseEntity.ok().build();
    }

    @PutMapping("/users/{targetUserId}/status")
    public ResponseEntity<Void> updateUserStatus(
            @AuthenticationPrincipal OAuth2User principal,
            @RequestHeader(value = "X-User-Id", required = false) String headerUserIdStr,
            @PathVariable UUID targetUserId,
            @RequestParam UserStatus status) {
        UUID adminId = getAdminId(principal, headerUserIdStr);
        if (adminId == null)
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();

        adminService.updateUserStatus(adminId, targetUserId, status);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/users/{targetUserId}")
    public ResponseEntity<Void> softDeleteUser(
            @AuthenticationPrincipal OAuth2User principal,
            @RequestHeader(value = "X-User-Id", required = false) String headerUserIdStr,
            @PathVariable UUID targetUserId) {
        UUID adminId = getAdminId(principal, headerUserIdStr);
        if (adminId == null)
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();

        adminService.softDeleteUser(adminId, targetUserId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/announcements")
    public ResponseEntity<Announcement> createAnnouncement(
            @AuthenticationPrincipal OAuth2User principal,
            @RequestHeader(value = "X-User-Id", required = false) String headerUserIdStr,
            @RequestBody AnnouncementDTO dto) {
        UUID adminId = getAdminId(principal, headerUserIdStr);
        if (adminId == null)
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();

        return ResponseEntity.ok(adminService.createAnnouncementAsAdmin(adminId, dto));
    }

    /**
     * Get system statistics.
     */
    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> getStats(
            @AuthenticationPrincipal OAuth2User principal,
            @RequestHeader(value = "X-User-Id", required = false) String headerUserIdStr) {
        UUID adminId = getAdminId(principal, headerUserIdStr);
        if (adminId == null)
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();

        return ResponseEntity.ok(adminService.getSystemStats(adminId));
    }

    /**
     * Add a master subject to the system.
     */
    @PostMapping("/subjects")
    public ResponseEntity<com.connect.myapp.domain.Subject.entity.CurrentSubject.Subject> addSubject(
            @RequestHeader("X-User-Id") UUID actorId,
            @RequestParam String name,
            @RequestParam String category) {
        return ResponseEntity.ok(adminService.addMasterSubject(actorId, name, category));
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
            @RequestHeader(value = "X-User-Id", required = false) UUID actorId,
            @RequestParam String path,
            @RequestParam String action) {
        // Log activity asynchronously or simply ignore for now to save performance
        adminService.logActivity(actorId, path, action);
        return ResponseEntity.ok().build();
    }

    /**
     * Get all resources pending moderation review.
     */
    @GetMapping("/moderation/pending")
    public ResponseEntity<List<SubjectResourceDTO>> getPendingModeration(
            @AuthenticationPrincipal OAuth2User principal,
            @RequestHeader(value = "X-User-Id", required = false) String headerUserIdStr) {
        UUID adminId = getAdminId(principal, headerUserIdStr);
        if (adminId == null)
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
            
        return ResponseEntity.ok(resourceService.getPendingResources(adminId));
    }
}
