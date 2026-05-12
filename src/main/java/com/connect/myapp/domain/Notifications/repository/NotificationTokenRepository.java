package com.connect.myapp.domain.Notifications.repository;

import com.connect.myapp.domain.Notifications.entity.NotificationToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface NotificationTokenRepository extends JpaRepository<NotificationToken, Long> {
    java.util.List<NotificationToken> findByUserId(java.util.UUID userId);
    Optional<NotificationToken> findByToken(String token);
}
