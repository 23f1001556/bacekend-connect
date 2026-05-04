package com.connect.myapp.domain.Announcements.repository;

import com.connect.myapp.domain.Announcements.entity.Announcement;
import com.connect.myapp.domain.Announcements.entity.enums.AnnouncementStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.UUID;

@Repository
public interface AnnouncementRepository extends JpaRepository<Announcement, UUID> {
    List<Announcement> findAllByStatusOrderByCreatedAtDesc(AnnouncementStatus status);
    
    @Modifying
    @Transactional
    void deleteByCreatedAtBefore(java.time.LocalDateTime date);

    List<Announcement> findAllByAuthorIsNullAndAuthorEmail(String authorEmail);

    long countByStatusAndCreatedAtAfter(AnnouncementStatus status, java.time.LocalDateTime date);
}
