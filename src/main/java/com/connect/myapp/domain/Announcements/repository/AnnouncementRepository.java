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
    org.springframework.data.domain.Page<Announcement> findAllByStatusOrderByCreatedAtDesc(AnnouncementStatus status, org.springframework.data.domain.Pageable pageable);
    
    @org.springframework.data.jpa.repository.Query("SELECT a FROM Announcement a " +
           "LEFT JOIN FETCH a.author " +
           "WHERE a.status = :status " +
           "AND (:type IS NULL OR a.type = :type) " +
           "AND (:search IS NULL OR LOWER(a.title) LIKE LOWER(CONCAT('%', :search, '%')) OR LOWER(a.content) LIKE LOWER(CONCAT('%', :search, '%'))) " +
           "ORDER BY a.createdAt DESC")
    org.springframework.data.domain.Page<Announcement> findByFiltersPaginated(
            @org.springframework.data.repository.query.Param("status") AnnouncementStatus status,
            @org.springframework.data.repository.query.Param("type") com.connect.myapp.domain.Announcements.entity.enums.AnnouncementType type,
            @org.springframework.data.repository.query.Param("search") String search,
            org.springframework.data.domain.Pageable pageable);

    @Modifying
    @Transactional
    void deleteByCreatedAtBefore(java.time.LocalDateTime date);

    List<Announcement> findAllByAuthorIsNullAndAuthorEmail(String authorEmail);

    long countByStatusAndCreatedAtAfter(AnnouncementStatus status, java.time.LocalDateTime date);
}
