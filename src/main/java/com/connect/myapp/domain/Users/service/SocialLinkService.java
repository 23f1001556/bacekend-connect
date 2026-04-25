package com.connect.myapp.domain.Users.service;

import com.connect.myapp.domain.Users.dto.SocialLinkDTO;
import com.connect.myapp.domain.Users.entity.SocialLink;
import com.connect.myapp.domain.Users.entity.User;
import com.connect.myapp.domain.Users.entity.enums.SocialPlatform;
import com.connect.myapp.domain.Users.repository.SocialLinkRepository;
import com.connect.myapp.domain.Users.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@Transactional
public class SocialLinkService {

    private final SocialLinkRepository socialLinkRepository;
    private final UserRepository userRepository;

    @Autowired
    public SocialLinkService(SocialLinkRepository socialLinkRepository, UserRepository userRepository) {
        this.socialLinkRepository = socialLinkRepository;
        this.userRepository = userRepository;
    }

    public SocialLinkDTO addSocialLink(UUID userId, SocialLinkDTO dto) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        SocialLink socialLink = SocialLink.builder()
                .platform(SocialPlatform.valueOf(dto.getPlatform().toUpperCase()))
                .url(dto.getUrl())
                .label(dto.getLabel())
                .user(user)
                .build();

        SocialLink saved = socialLinkRepository.save(socialLink);
        return mapToDTO(saved);
    }

    public SocialLinkDTO updateSocialLink(UUID userId, Long linkId, SocialLinkDTO dto) {
        SocialLink socialLink = socialLinkRepository.findById(linkId)
                .orElseThrow(() -> new RuntimeException("Social link not found"));

        if (!socialLink.getUser().getId().equals(userId)) {
            throw new RuntimeException("Unauthorized to update this link");
        }

        socialLink.setPlatform(SocialPlatform.valueOf(dto.getPlatform().toUpperCase()));
        socialLink.setUrl(dto.getUrl());
        socialLink.setLabel(dto.getLabel());

        SocialLink updated = socialLinkRepository.save(socialLink);
        return mapToDTO(updated);
    }

    public void deleteSocialLink(UUID userId, Long linkId) {
        SocialLink socialLink = socialLinkRepository.findById(linkId)
                .orElseThrow(() -> new RuntimeException("Social link not found"));

        if (!socialLink.getUser().getId().equals(userId)) {
            throw new RuntimeException("Unauthorized to delete this link");
        }

        socialLinkRepository.delete(socialLink);
    }

    public List<SocialLinkDTO> getUserSocialLinks(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));
        return socialLinkRepository.findByUser(user).stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    private SocialLinkDTO mapToDTO(SocialLink link) {
        return SocialLinkDTO.builder()
                .id(link.getId())
                .platform(link.getPlatform().name())
                .url(link.getUrl())
                .label(link.getLabel())
                .build();
    }
}
