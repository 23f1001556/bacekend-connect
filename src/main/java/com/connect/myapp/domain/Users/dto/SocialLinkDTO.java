package com.connect.myapp.domain.Users.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SocialLinkDTO {

    private Long id;
    private String platform;
    private String url;
    private String label;

}