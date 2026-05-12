package com.connect.myapp.domain.Notifications.service;

import com.connect.myapp.domain.Notifications.entity.NotificationToken;
import com.connect.myapp.domain.Notifications.repository.NotificationTokenRepository;
import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.Message;
import com.google.firebase.messaging.Notification;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationService {

    private final NotificationTokenRepository tokenRepository;
    private final com.connect.myapp.domain.Users.repository.UserRepository userRepository;

    public void saveToken(java.util.UUID userId, String token) {
        Optional<NotificationToken> existingToken = tokenRepository.findByToken(token);
        
        NotificationToken notificationToken;
        if (existingToken.isPresent()) {
            notificationToken = existingToken.get();
            notificationToken.setUserId(userId); // Ensure it's linked to the right user
        } else {
            notificationToken = NotificationToken.builder()
                    .userId(userId)
                    .token(token)
                    .build();
        }
        
        tokenRepository.save(notificationToken);
        log.info("Saved/Updated FCM token for user: {} (Total tokens: {})", userId, tokenRepository.findByUserId(userId).size());
    }

    @org.springframework.scheduling.annotation.Async
    public void sendNotificationWithData(java.util.UUID userId, String title, String body, java.util.Map<String, String> data) {
        userRepository.findById(userId).ifPresent(user -> {
            if (Boolean.FALSE.equals(user.getNotificationsEnabled())) {
                log.info("Notifications are disabled by user settings for: {}", userId);
                return;
            }

            java.util.List<NotificationToken> tokens = tokenRepository.findByUserId(userId);
            if (tokens.isEmpty()) {
                log.warn("No tokens found for user: {}", userId);
                return;
            }

            for (NotificationToken tokenEntity : tokens) {
                try {
                    Message.Builder builder = Message.builder()
                            .setToken(tokenEntity.getToken())
                            .setNotification(
                                Notification.builder()
                                    .setTitle(title)
                                    .setBody(body)
                                    .build()
                            );

                    if (data != null && !data.isEmpty()) {
                        builder.putAllData(data);
                    }

                    log.info("FCM: Sending notification to user {} (Token prefix: {})", userId, tokenEntity.getToken().substring(0, Math.min(tokenEntity.getToken().length(), 10)));
                    String response = FirebaseMessaging.getInstance().send(builder.build());
                    log.debug("FCM: Successfully sent message. ID: {}", response);
                } catch (Exception e) {
                    log.error("FCM ERROR: Failed to send message to user {} for token {}: {}", userId, tokenEntity.getToken().substring(0, Math.min(tokenEntity.getToken().length(), 10)), e.getMessage());
                }
            }
        });
    }

    @org.springframework.scheduling.annotation.Async
    public void sendNotification(java.util.UUID userId, String title, String body) {
        userRepository.findById(userId).ifPresent(user -> {
            if (Boolean.FALSE.equals(user.getNotificationsEnabled())) {
                log.info("Notifications are disabled by user settings for: {}", userId);
                return;
            }

            java.util.List<NotificationToken> tokens = tokenRepository.findByUserId(userId);
            if (tokens.isEmpty()) {
                log.warn("No tokens found for user: {}", userId);
                return;
            }

            for (NotificationToken tokenEntity : tokens) {
                try {
                    Message message = Message.builder()
                            .setToken(tokenEntity.getToken())
                            .setNotification(
                                Notification.builder()
                                    .setTitle(title)
                                    .setBody(body)
                                    .build()
                            )
                            .build();

                    log.info("FCM: Sending simple notification to user {} (Token prefix: {})", userId, tokenEntity.getToken().substring(0, Math.min(tokenEntity.getToken().length(), 10)));
                    String response = FirebaseMessaging.getInstance().send(message);
                    log.debug("FCM: Successfully sent simple message. ID: {}", response);
                } catch (Exception e) {
                    log.error("FCM ERROR: Failed to send simple message to user {} for token {}: {}", userId, tokenEntity.getToken().substring(0, Math.min(tokenEntity.getToken().length(), 10)), e.getMessage());
                }
            }
        });
    }

    @org.springframework.scheduling.annotation.Async
    public void sendNotificationToAll(String title, String body) {
        log.info("Broadcasting notification to all users: {}", title);
        
        // Fetch all tokens
        java.util.List<NotificationToken> allTokens = tokenRepository.findAll();
        
        for (NotificationToken tokenEntity : allTokens) {
            java.util.UUID userId = tokenEntity.getUserId();
            
            // Check if user exists and has notifications enabled
            userRepository.findById(userId).ifPresent(user -> {
                if (Boolean.FALSE.equals(user.getNotificationsEnabled())) {
                    return; // Skip if disabled
                }

                try {
                    Message message = Message.builder()
                            .setToken(tokenEntity.getToken())
                            .setNotification(
                                Notification.builder()
                                    .setTitle(title)
                                    .setBody(body)
                                    .build()
                            )
                            .build();

                    FirebaseMessaging.getInstance().sendAsync(message);
                } catch (Exception e) {
                    log.error("Error sending broadcast FCM message to {}: {}", userId, e.getMessage());
                }
            });
        }
    }
}
