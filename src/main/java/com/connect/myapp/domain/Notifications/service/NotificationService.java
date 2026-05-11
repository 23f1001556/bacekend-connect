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

    public void sendNotification(java.util.UUID userId, String title, String body) {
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

                    String response = FirebaseMessaging.getInstance().send(message);
                    log.info("Successfully sent message: {}", response);
                } catch (Exception e) {
                    log.error("Error sending FCM message: {}", e.getMessage());
                }
            },
            () -> log.warn("No token found for user: {}", userId)
        );
    }
}
