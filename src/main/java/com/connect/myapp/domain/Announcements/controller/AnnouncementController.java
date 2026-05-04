package com.connect.myapp.domain.Announcements.controller;

import com.connect.myapp.domain.Announcements.dto.AnnouncementDTO;
import com.connect.myapp.domain.Announcements.service.AnnouncementService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/announcements")
public class AnnouncementController {

    private final AnnouncementService announcementService;
    private final com.connect.myapp.config.cloudinary.CloudinaryService cloudinaryService;

    @Autowired
    public AnnouncementController(AnnouncementService announcementService, 
                                 com.connect.myapp.config.cloudinary.CloudinaryService cloudinaryService) {
        this.announcementService = announcementService;
        this.cloudinaryService = cloudinaryService;
    }

    /**
     * Upload an image to Cloudinary.
     */
    @PostMapping("/upload")
    public ResponseEntity<String> uploadImage(
            @RequestParam("file") org.springframework.web.multipart.MultipartFile file) {
        try {
            String imageUrl = cloudinaryService.uploadImage(file);
            return ResponseEntity.ok(imageUrl);
        } catch (java.io.IOException e) {
            return ResponseEntity.status(500).body("Upload failed: " + e.getMessage());
        }
    }

    /**
     * Get all active announcements (Sorted by date).
     * Any user can see these.
     */
    @GetMapping
    public ResponseEntity<List<AnnouncementDTO>> getAnnouncements(@RequestHeader(value = "X-User-Id", required = false) UUID userId) {
        return ResponseEntity.ok(announcementService.getAllActiveAnnouncements(userId));
    }

    /**
     * Get count of new announcements since a specific timestamp.
     */
    @GetMapping("/unread-count")
    public ResponseEntity<Long> getUnreadCount(@RequestParam String since) {
        return ResponseEntity.ok(announcementService.getUnreadCountSince(since));
    }

    /**
     * Create a new announcement.
     * Restricted to Moderators or Admins.
     */
    @PostMapping
    public ResponseEntity<AnnouncementDTO> createAnnouncement(
            @RequestHeader("X-User-Id") UUID userId,
            @RequestBody AnnouncementDTO dto) {
        return ResponseEntity.ok(announcementService.createAnnouncement(userId, dto));
    }

    /**
     * Update an announcement.
     * Restricted to Moderators or Admins.
     */
    @PutMapping("/{id}")
    public ResponseEntity<AnnouncementDTO> updateAnnouncement(
            @RequestHeader("X-User-Id") UUID userId,
            @PathVariable UUID id,
            @RequestBody AnnouncementDTO dto) {
        return ResponseEntity.ok(announcementService.updateAnnouncement(userId, id, dto));
    }

    /**
     * Delete an announcement.
     * Restricted to Moderators or Admins.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteAnnouncement(
            @RequestHeader("X-User-Id") UUID userId,
            @PathVariable UUID id) {
        announcementService.deleteAnnouncement(userId, id);
        return ResponseEntity.noContent().build();
    }

    /**
     * Toggle like on an announcement.
     */
    @PostMapping("/{id}/like")
    public ResponseEntity<Void> toggleLike(
            @RequestHeader("X-User-Id") UUID userId,
            @PathVariable UUID id) {
        announcementService.toggleLike(userId, id);
        return ResponseEntity.ok().build();
    }

    /**
     * Add a comment to an announcement.
     */
    @PostMapping("/{id}/comments")
    public ResponseEntity<com.connect.myapp.domain.Announcements.dto.AnnouncementCommentDTO> addComment(
            @RequestHeader("X-User-Id") UUID userId,
            @PathVariable UUID id,
            @RequestBody java.util.Map<String, String> payload) {
        String content = payload.get("content");
        if (content == null || content.trim().isEmpty()) {
            return ResponseEntity.badRequest().build();
        }
        return ResponseEntity.ok(announcementService.addComment(userId, id, content));
    }

    /**
     * Delete a comment.
     */
    @DeleteMapping("/comments/{commentId}")
    public ResponseEntity<Void> deleteComment(
            @RequestHeader("X-User-Id") UUID userId,
            @PathVariable UUID commentId) {
        announcementService.deleteComment(userId, commentId);
        return ResponseEntity.noContent().build();
    }

    /**
     * Bulk delete announcements older than a specific date.
     * Restricted to Moderators or Admins.
     */
    @DeleteMapping("/cleanup")
    public ResponseEntity<Void> cleanupAnnouncements(
            @RequestHeader("X-User-Id") UUID userId,
            @RequestParam String olderThan) {
        announcementService.cleanupAnnouncements(userId, olderThan);
        return ResponseEntity.noContent().build();
    }
}
