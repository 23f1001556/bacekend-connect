package com.connect.myapp.domain.Notifications.controller;

import com.connect.myapp.domain.Notifications.service.NotificationService;
import com.connect.myapp.domain.Users.entity.User;
import com.connect.myapp.domain.Users.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;
    private final UserService userService;

    @PostMapping("/token")
    public ResponseEntity<Void> saveToken(
            @AuthenticationPrincipal OAuth2User principal,
            @RequestHeader(value = "X-User-Id", required = false) UUID headerUserId,
            @RequestBody Map<String, String> payload) {
        
        String token = payload.get("token");
        if (token == null || token.isBlank()) {
            return ResponseEntity.badRequest().build();
        }

        UUID userId;
        if (principal != null) {
            String email = principal.getAttribute("email");
            User user = userService.getUserByEmail(email)
                    .orElseThrow(() -> new RuntimeException("User not found"));
            userId = user.getId();
        } else if (headerUserId != null) {
            userId = headerUserId;
        } else {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        notificationService.saveToken(userId, token);
        return ResponseEntity.ok().build();
    }

    /**
     * Test endpoint to send a notification to yourself
     */
    @PostMapping("/test")
    public ResponseEntity<Void> sendTestNotification(
            @AuthenticationPrincipal OAuth2User principal,
            @RequestHeader(value = "X-User-Id", required = false) UUID headerUserId) {
        
        UUID userId;
        if (principal != null) {
            String email = principal.getAttribute("email");
            User user = userService.getUserByEmail(email)
                    .orElseThrow(() -> new RuntimeException("User not found"));
            userId = user.getId();
        } else if (headerUserId != null) {
            userId = headerUserId;
        } else {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        notificationService.sendNotification(userId, "Test Notification", "This is a test notification from your Spring Boot backend!");
        return ResponseEntity.ok().build();
    }
}
