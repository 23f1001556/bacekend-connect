package com.connect.myapp.domain.Subject.dto;

import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SubjectResourceDTO {
    private Long id;
    private String title;
    private String url;
    private String authorName;
    private UUID authorId;
    private Integer upvotes;
    private Integer downvotes;
    private boolean pinned;
    private LocalDateTime createdAt;
    private Integer currentUserVote; // 1, -1, or 0
    private String status;
}
