package com.connect.myapp.domain.Announcements.dto;

import com.connect.myapp.domain.Announcements.entity.enums.AnnouncementStatus;
import com.connect.myapp.domain.Announcements.entity.enums.AnnouncementType;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AnnouncementDTO {
    private UUID id;
    private UUID authorId;
    private String authorName;
    private String authorCollegeId;
    private String authorImage;
    private String title;
    private String content;
    private String imageUrl;
    private String externalLink;
    private AnnouncementType type;
    private AnnouncementStatus status;
    private LocalDateTime createdAt;
    private boolean shouldNotify;
    
    private long likesCount;
    private boolean hasLiked;
    
    @Builder.Default
    private java.util.List<AnnouncementCommentDTO> comments = new java.util.ArrayList<>();
}
