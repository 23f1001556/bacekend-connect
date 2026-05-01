package com.connect.myapp.domain.Announcements.dto;

import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AnnouncementCommentDTO {
    private UUID id;
    private UUID authorId;
    private String authorName;
    private String authorCollegeId;
    private String authorImage;
    private String content;
    private LocalDateTime createdAt;
}
