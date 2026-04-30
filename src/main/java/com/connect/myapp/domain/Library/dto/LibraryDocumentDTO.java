package com.connect.myapp.domain.Library.dto;

import lombok.*;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LibraryDocumentDTO {
    private Long id;
    private String title;
    private String category;
    private String description;
    private String fileUrl;
    private String fileName;
    private String fileType;
    private long fileSize;
    private String uploaderName;
    private LocalDateTime createdAt;
}
