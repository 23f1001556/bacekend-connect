package com.connect.myapp.domain.Users.dto;

import lombok.Builder;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Builder
public class ProfileViewDTO {
    private String viewerId;
    private String viewerName;
    private String viewerCollegeId;
    private String viewerImage;
    private LocalDateTime viewTime;
}
