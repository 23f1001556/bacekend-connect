package com.connect.myapp.domain.Subject.dto;

import lombok.*;

import java.time.LocalDateTime;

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
    private Integer upvotes;
    private Integer downvotes;
    private LocalDateTime createdAt;
}
