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

    @Autowired
    public AnnouncementController(AnnouncementService announcementService) {
        this.announcementService = announcementService;
    }

    /**
     * Get all active announcements (Sorted by date).
     * Any user can see these.
     */
    @GetMapping
    public ResponseEntity<List<AnnouncementDTO>> getAnnouncements() {
        return ResponseEntity.ok(announcementService.getAllActiveAnnouncements());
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
