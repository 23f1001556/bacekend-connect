package com.connect.myapp.domain.Subject.controller;

import com.connect.myapp.domain.Subject.dto.SubjectResourceDTO;
import com.connect.myapp.domain.Subject.entity.enums.AllSubject;
import com.connect.myapp.domain.Subject.service.SubjectResourceService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/subjects/resources")
public class SubjectResourceController {

    private final SubjectResourceService resourceService;

    @Autowired
    public SubjectResourceController(SubjectResourceService resourceService) {
        this.resourceService = resourceService;
    }

    /** Add a helpful resource to a subject. */
    @PostMapping("/{subject}")
    public ResponseEntity<SubjectResourceDTO> addResource(
            @RequestHeader("X-User-Id") UUID userId,
            @PathVariable String subject,
            @RequestBody SubjectResourceDTO dto) {
        // Find by name (could be Enum name or custom string)
        com.connect.myapp.domain.Subject.entity.enums.AllSubject subjectEnum = null;
        try {
            subjectEnum = com.connect.myapp.domain.Subject.entity.enums.AllSubject.valueOf(subject.toUpperCase());
        } catch (Exception e) {
            // Not a system enum, handle as custom string in service if needed
        }
        
        // Use a new service method that accepts String
        return ResponseEntity.ok(resourceService.createResource(userId, subject, dto));
    }

    /** Get all resources for a specific subject. */
    @GetMapping("/{subject}")
    public ResponseEntity<List<SubjectResourceDTO>> getResources(
            @PathVariable String subject,
            @RequestHeader(value = "X-User-Id", required = false) UUID userId) {
        if (userId != null) {
            return ResponseEntity.ok(resourceService.getResourcesBySubjectWithUser(subject, userId));
        }
        return ResponseEntity.ok(resourceService.getResourcesBySubject(subject));
    }

    /** Publicly get resources for a flow by share token. */
    @GetMapping("/public/share/{shareToken}")
    public ResponseEntity<java.util.Map<String, Object>> getPublicFlow(@PathVariable String shareToken) {
        com.connect.myapp.domain.Subject.entity.CurrentSubject.Subject subject = resourceService.getSubjectByShareToken(shareToken);
        List<SubjectResourceDTO> resources = resourceService.getPublicResourcesByShareToken(shareToken);
        
        java.util.Map<String, Object> response = new java.util.HashMap<>();
        response.put("subjectName", subject.getName());
        response.put("resources", resources);
        
        return ResponseEntity.ok(response);
    }

    /** Update a resource (owner or admin/moderator only). */
    @PutMapping("/{resourceId}")
    public ResponseEntity<SubjectResourceDTO> updateResource(
            @RequestHeader("X-User-Id") UUID userId,
            @PathVariable Long resourceId,
            @RequestBody SubjectResourceDTO dto) {
        return ResponseEntity.ok(resourceService.updateResource(userId, resourceId, dto));
    }

    /** Delete a resource (owner or admin/moderator only). */
    @DeleteMapping("/{resourceId}")
    public ResponseEntity<Void> deleteResource(
            @RequestHeader("X-User-Id") UUID userId,
            @PathVariable Long resourceId) {
        System.out.println("[SubjectResourceController] Deleting resource: " + resourceId + " by user: " + userId);
        resourceService.deleteResource(userId, resourceId);
        return ResponseEntity.noContent().build();
    }

    /** Upvote a resource. */
    @PostMapping("/{resourceId}/upvote")
    public ResponseEntity<Void> upvote(
            @RequestHeader("X-User-Id") UUID userId,
            @PathVariable Long resourceId) {
        resourceService.vote(userId, resourceId, 1);
        return ResponseEntity.ok().build();
    }

    /** Downvote a resource. */
    @PostMapping("/{resourceId}/downvote")
    public ResponseEntity<Void> downvote(
            @RequestHeader("X-User-Id") UUID userId,
            @PathVariable Long resourceId) {
        resourceService.vote(userId, resourceId, -1);
        return ResponseEntity.ok().build();
    }

    /** Pin or unpin a resource (Admin/Moderator only). */
    @PostMapping("/{resourceId}/pin")
    public ResponseEntity<Void> togglePin(
            @RequestHeader("X-User-Id") UUID userId,
            @PathVariable Long resourceId) {
        resourceService.togglePin(userId, resourceId);
        return ResponseEntity.ok().build();
    }

    /** Restore a soft-deleted resource (Admin only). */
    @PostMapping("/{resourceId}/restore")
    public ResponseEntity<Void> restoreResource(
            @RequestHeader("X-User-Id") UUID userId,
            @PathVariable Long resourceId) {
        resourceService.restoreResource(userId, resourceId);
        return ResponseEntity.ok().build();
    }

    /** Permanently delete a resource (Admin only). */
    @DeleteMapping("/{resourceId}/confirm")
    public ResponseEntity<Void> confirmDelete(
            @RequestHeader("X-User-Id") UUID userId,
            @PathVariable Long resourceId) {
        resourceService.acceptDelete(userId, resourceId);
        return ResponseEntity.noContent().build();
    }
}

