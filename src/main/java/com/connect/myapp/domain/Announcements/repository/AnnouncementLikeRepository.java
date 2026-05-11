package com.connect.myapp.domain.Announcements.repository;

import com.connect.myapp.domain.Announcements.entity.AnnouncementLike;
import com.connect.myapp.domain.Announcements.entity.Announcement;
import com.connect.myapp.domain.Users.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;
import java.util.List;

@Repository
public interface AnnouncementLikeRepository extends JpaRepository<AnnouncementLike, UUID> {
        Optional<AnnouncementLike> findByAnnouncementAndUser(Announcement announcement, User user);

        long countByAnnouncement(Announcement announcement);

        boolean existsByAnnouncementIdAndUserId(UUID announcementId, UUID userId);

        @org.springframework.data.jpa.repository.Query("SELECT al.announcement.id FROM AnnouncementLike al " +
                        "WHERE al.announcement.id IN :announcementIds AND al.user.id = :userId")
        List<UUID> findLikedAnnouncementIdsByUser(
                        @org.springframework.data.repository.query.Param("announcementIds") List<UUID> announcementIds,
                        @org.springframework.data.repository.query.Param("userId") UUID userId);
}
