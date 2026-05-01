package com.connect.myapp.domain.Announcements.repository;

import com.connect.myapp.domain.Announcements.entity.AnnouncementComment;
import com.connect.myapp.domain.Announcements.entity.Announcement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface AnnouncementCommentRepository extends JpaRepository<AnnouncementComment, UUID> {
    List<AnnouncementComment> findByAnnouncementOrderByCreatedAtAsc(Announcement announcement);
    java.util.Optional<AnnouncementComment> findFirstByUserOrderByCreatedAtDesc(com.connect.myapp.domain.Users.entity.User user);
}
