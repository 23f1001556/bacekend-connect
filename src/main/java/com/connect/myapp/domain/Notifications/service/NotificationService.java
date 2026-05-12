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
        Optional<NotificationToken> existingToken = tokenRepository.findByUserId(userId);
        
        NotificationToken notificationToken;
        if (existingToken.isPresent()) {
            notificationToken = existingToken.get();
            notificationToken.setToken(token);
        } else {
            notificationToken = NotificationToken.builder()
                    .userId(userId)
                    .token(token)
                    .build();
        }
        
        tokenRepository.save(notificationToken);
        log.info("Saved FCM token for user: {}", userId);
    }

    @org.springframework.scheduling.annotation.Async
    public void sendNotificationWithData(java.util.UUID userId, String title, String body, java.util.Map<String, String> data) {
        userRepository.findById(userId).ifPresent(user -> {
            if (Boolean.FALSE.equals(user.getNotificationsEnabled())) {
                log.info("Notifications are disabled by user settings for: {}", userId);
                return;
            }

            tokenRepository.findByUserId(userId).ifPresentOrElse(
                tokenEntity -> {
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

                        log.info("FCM: Sending notification to user {} (Token: {}...)", userId, tokenEntity.getToken().substring(0, 10));
                        String response = FirebaseMessaging.getInstance().send(builder.build());
                        log.debug("FCM: Successfully sent message. ID: {}", response);
                    } catch (Exception e) {
                        log.error("FCM ERROR: Failed to send message to user {}: {}", userId, e.getMessage(), e);
                    }
                },
                () -> log.warn("No token found for user: {}", userId)
            );
        });
    }

    @org.springframework.scheduling.annotation.Async
    public void sendNotification(java.util.UUID userId, String title, String body) {
        userRepository.findById(userId).ifPresent(user -> {
            if (Boolean.FALSE.equals(user.getNotificationsEnabled())) {
                log.info("Notifications are disabled by user settings for: {}", userId);
                return;
            }

            tokenRepository.findByUserId(userId).ifPresentOrElse(
                tokenEntity -> {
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

                        log.info("FCM: Sending simple notification to user {} (Token: {}...)", userId, tokenEntity.getToken().substring(0, 10));
                        String response = FirebaseMessaging.getInstance().send(message);
                        log.debug("FCM: Successfully sent simple message. ID: {}", response);
                    } catch (Exception e) {
                        log.error("FCM ERROR: Failed to send simple message to user {}: {}", userId, e.getMessage(), e);
                    }
                },
                () -> log.warn("No token found for user: {}", userId)
            );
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
