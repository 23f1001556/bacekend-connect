package com.connect.myapp.domain.Users.controller;

import com.connect.myapp.domain.Users.dto.SocialLinkDTO;
import com.connect.myapp.domain.Users.service.SocialLinkService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/users/social-links")
public class SocialLinkController {

    private final SocialLinkService socialLinkService;

    @Autowired
    public SocialLinkController(SocialLinkService socialLinkService) {
        this.socialLinkService = socialLinkService;
    }

    @PostMapping
    public ResponseEntity<SocialLinkDTO> addLink(
            @RequestHeader("X-User-Id") UUID userId,
            @RequestBody SocialLinkDTO dto) {
        return ResponseEntity.ok(socialLinkService.addSocialLink(userId, dto));
    }

    @PutMapping("/{linkId}")
    public ResponseEntity<SocialLinkDTO> updateLink(
            @RequestHeader("X-User-Id") UUID userId,
            @PathVariable Long linkId,
            @RequestBody SocialLinkDTO dto) {
        return ResponseEntity.ok(socialLinkService.updateSocialLink(userId, linkId, dto));
    }

    @DeleteMapping("/{linkId}")
    public ResponseEntity<Void> deleteLink(
            @RequestHeader("X-User-Id") UUID userId,
            @PathVariable Long linkId) {
        socialLinkService.deleteSocialLink(userId, linkId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping
    public ResponseEntity<List<SocialLinkDTO>> getMyLinks(@RequestHeader("X-User-Id") UUID userId) {
        return ResponseEntity.ok(socialLinkService.getUserSocialLinks(userId));
    }
}
