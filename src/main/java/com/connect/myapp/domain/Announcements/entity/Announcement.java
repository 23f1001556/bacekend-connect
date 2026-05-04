package com.connect.myapp.domain.Announcements.entity;

import com.connect.myapp.domain.Announcements.entity.enums.AnnouncementStatus;
import com.connect.myapp.domain.Announcements.entity.enums.AnnouncementType;
import com.connect.myapp.domain.Users.entity.User;
import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "announcements", indexes = {
    @Index(name = "idx_announcement_status", columnList = "status"),
    @Index(name = "idx_announcement_type", columnList = "type"),
    @Index(name = "idx_announcement_created_at", columnList = "created_at")
})
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Announcement {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "author_id", nullable = true)
    @OnDelete(action = OnDeleteAction.SET_NULL)
    private User author;

    @Column(name = "author_email")
    private String authorEmail;

    private String title;

    @Column(columnDefinition = "TEXT")
    private String content;

    @Column(length = 1024)
    private String imageUrl;

    @Column(length = 1024)
    private String externalLink;

    @jakarta.persistence.Convert(converter = com.connect.myapp.domain.Announcements.entity.enums.AnnouncementTypeConverter.class)
    private AnnouncementType type;

    @jakarta.persistence.Convert(converter = com.connect.myapp.domain.Announcements.entity.enums.AnnouncementStatusConverter.class)
    @Builder.Default
    private AnnouncementStatus status = AnnouncementStatus.ACTIVE;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }

    @org.hibernate.annotations.BatchSize(size = 20)
    @OneToMany(mappedBy = "announcement", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private java.util.List<AnnouncementLike> likes = new java.util.ArrayList<>();

    @org.hibernate.annotations.BatchSize(size = 20)
    @OneToMany(mappedBy = "announcement", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private java.util.List<AnnouncementComment> comments = new java.util.ArrayList<>();
}