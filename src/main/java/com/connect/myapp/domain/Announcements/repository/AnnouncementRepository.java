package com.connect.myapp.domain.Announcements.repository;

import com.connect.myapp.domain.Announcements.entity.Announcement;
import com.connect.myapp.domain.Announcements.entity.enums.AnnouncementStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface AnnouncementRepository extends JpaRepository<Announcement, UUID> {
    List<Announcement> findAllByStatusOrderByCreatedAtDesc(AnnouncementStatus status);
    void deleteByCreatedAtBefore(java.time.LocalDateTime date);
}
