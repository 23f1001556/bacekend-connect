package com.connect.myapp.domain.Announcements.service;

import com.connect.myapp.domain.Announcements.dto.AnnouncementDTO;
import com.connect.myapp.domain.Announcements.entity.Announcement;
import com.connect.myapp.domain.Announcements.entity.enums.AnnouncementStatus;
import com.connect.myapp.domain.Announcements.repository.AnnouncementRepository;
import com.connect.myapp.domain.Users.entity.User;
import com.connect.myapp.domain.Users.entity.enums.UserRole;
import com.connect.myapp.domain.Users.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@Transactional
public class AnnouncementService {

    private final AnnouncementRepository announcementRepository;
    private final UserRepository userRepository;

    @Autowired
    public AnnouncementService(AnnouncementRepository announcementRepository, UserRepository userRepository) {
        this.announcementRepository = announcementRepository;
        this.userRepository = userRepository;
    }

    public List<AnnouncementDTO> getAllActiveAnnouncements() {
        return announcementRepository.findAllByStatusOrderByCreatedAtDesc(AnnouncementStatus.ACTIVE).stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    public AnnouncementDTO createAnnouncement(UUID authorId, AnnouncementDTO dto) {
        User author = validateUserExists(authorId);

        Announcement announcement = Announcement.builder()
                .author(author)
                .title(dto.getTitle())
                .content(dto.getContent())
                .imageUrl(dto.getImageUrl())
                .externalLink(dto.getExternalLink())
                .type(dto.getType())
                .build();

        Announcement saved = announcementRepository.save(announcement);
        return mapToDTO(saved);
    }

    public AnnouncementDTO updateAnnouncement(UUID userId, UUID announcementId, AnnouncementDTO dto) {
        validateModeratorOrAdmin(userId);

        Announcement announcement = announcementRepository.findById(announcementId)
                .orElseThrow(() -> new RuntimeException("Announcement not found"));

        announcement.setTitle(dto.getTitle());
        announcement.setContent(dto.getContent());
        announcement.setImageUrl(dto.getImageUrl());
        announcement.setExternalLink(dto.getExternalLink());
        announcement.setType(dto.getType());
        if (dto.getStatus() != null)
            announcement.setStatus(dto.getStatus());

        return mapToDTO(announcementRepository.save(announcement));
    }

    public void deleteAnnouncement(UUID userId, UUID announcementId) {
        User user = validateUserExists(userId);
        Announcement ann = announcementRepository.findById(announcementId)
                .orElseThrow(() -> new RuntimeException("Announcement not found"));

        boolean isOwner = ann.getAuthor().getId().equals(userId);
        boolean isPrivileged = user.getRole() == UserRole.ADMIN || user.getRole() == UserRole.MODERATOR;

        if (!isOwner && !isPrivileged) {
            throw new RuntimeException("Only the author or Admins/Moderators can delete this post");
        }

        announcementRepository.deleteById(announcementId);
    }

    public void cleanupAnnouncements(UUID userId, String olderThan) {
        validateModeratorOrAdmin(userId);
        
        java.time.LocalDateTime cutoffDate = java.time.LocalDateTime.now();
        switch (olderThan) {
            case "1w": cutoffDate = cutoffDate.minusWeeks(1); break;
            case "1m": cutoffDate = cutoffDate.minusMonths(1); break;
            case "3m": cutoffDate = cutoffDate.minusMonths(3); break;
            case "6m": cutoffDate = cutoffDate.minusMonths(6); break;
            case "1y": cutoffDate = cutoffDate.minusYears(1); break;
            default: throw new IllegalArgumentException("Invalid olderThan value: " + olderThan);
        }
        
        announcementRepository.deleteByCreatedAtBefore(cutoffDate);
    }

    private User validateUserExists(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));
    }

    private User validateModeratorOrAdmin(UUID userId) {
        User user = validateUserExists(userId);
        if (user.getRole() != UserRole.ADMIN && user.getRole() != UserRole.MODERATOR) {
            throw new RuntimeException("Only Moderators or Admins can perform this action");
        }
        return user;
    }

    private AnnouncementDTO mapToDTO(Announcement announcement) {
        return AnnouncementDTO.builder()
                .id(announcement.getId())
                .authorId(announcement.getAuthor().getId())
                .authorName(announcement.getAuthor().getFirstName() + " " + announcement.getAuthor().getLastName())
                .authorCollegeId(announcement.getAuthor().getCollegeId())
                .authorImage(announcement.getAuthor().getProfilePicUrl())
                .title(announcement.getTitle())
                .content(announcement.getContent())
                .imageUrl(announcement.getImageUrl())
                .externalLink(announcement.getExternalLink())
                .type(announcement.getType())
                .status(announcement.getStatus())
                .createdAt(announcement.getCreatedAt())
                .build();
    }
}
