package com.connect.myapp.domain.Admin.controller;

import com.connect.myapp.domain.Admin.dto.UserAdminDTO;
import com.connect.myapp.domain.Admin.service.AdminService;
import com.connect.myapp.domain.Users.entity.enums.UserRole;
import com.connect.myapp.domain.Users.entity.enums.UserStatus;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AdminService adminService;

    @Autowired
    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    /**
     * Get all users in the system.
     * Restricted to Admin.
     */
    @GetMapping("/users")
    public ResponseEntity<List<UserAdminDTO>> getAllUsers(@RequestHeader("X-User-Id") UUID adminId) {
        return ResponseEntity.ok(adminService.getAllUsers(adminId));
    }

    /**
     * Update a user's role.
     * Accessible by Admin (full) or Moderator (limited).
     */
    @PutMapping("/users/{targetUserId}/role")
    public ResponseEntity<UserAdminDTO> updateRole(
            @RequestHeader("X-User-Id") UUID actorId,
            @PathVariable UUID targetUserId,
            @RequestParam UserRole newRole) {
        return ResponseEntity.ok(adminService.updateUserRole(actorId, targetUserId, newRole));
    }

    /**
     * Update a user's status (e.g. Active, Banned).
     * Accessible by Admin or Moderator.
     */
    @PutMapping("/users/{targetUserId}/status")
    public ResponseEntity<UserAdminDTO> updateStatus(
            @RequestHeader("X-User-Id") UUID actorId,
            @PathVariable UUID targetUserId,
            @RequestParam UserStatus newStatus) {
        return ResponseEntity.ok(adminService.updateUserStatus(actorId, targetUserId, newStatus));
    }

    /**
     * Soft delete/Block a user profile.
     */
    @DeleteMapping("/users/{targetUserId}")
    public ResponseEntity<Void> softDeleteUser(
            @RequestHeader("X-User-Id") UUID adminId,
            @PathVariable UUID targetUserId) {
        adminService.softDeleteUser(adminId, targetUserId);
        return ResponseEntity.noContent().build();
    }

    /**
     * Add a master subject to the system.
     */
    @PostMapping("/subjects")
    public ResponseEntity<Void> addSubject(
            @RequestHeader("X-User-Id") UUID adminId,
            @RequestParam com.connect.myapp.domain.Subject.entity.enums.AllSubject name) {
        adminService.addMasterSubject(adminId, name);
        return ResponseEntity.ok().build();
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
}
