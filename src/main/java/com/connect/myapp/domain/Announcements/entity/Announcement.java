package com.connect.myapp.domain.Announcements.entity;

import com.connect.myapp.domain.Announcements.entity.enums.AnnouncementStatus;
import com.connect.myapp.domain.Announcements.entity.enums.AnnouncementType;
import com.connect.myapp.domain.Users.entity.User;
import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "announcements")
public class Announcement {

    @Id
    @GeneratedValue
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "author_id")
    private User author;

    private String title;

    @Column(columnDefinition = "TEXT")
    private String content;

    @Enumerated(EnumType.STRING)
    private AnnouncementType type;

    @Enumerated(EnumType.STRING)
    private AnnouncementStatus status;

    private LocalDateTime createdAt;
}