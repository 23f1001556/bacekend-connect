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
@Transactional(readOnly = true)
public class AnnouncementService {

    private final AnnouncementRepository announcementRepository;
    private final UserRepository userRepository;
    private final com.connect.myapp.domain.Announcements.repository.AnnouncementLikeRepository likeRepository;
    private final com.connect.myapp.domain.Announcements.repository.AnnouncementCommentRepository commentRepository;
    private final com.connect.myapp.domain.Notifications.service.NotificationService notificationService;

    @Autowired
    public AnnouncementService(AnnouncementRepository announcementRepository, UserRepository userRepository,
            com.connect.myapp.domain.Announcements.repository.AnnouncementLikeRepository likeRepository,
            com.connect.myapp.domain.Announcements.repository.AnnouncementCommentRepository commentRepository,
            com.connect.myapp.domain.Notifications.service.NotificationService notificationService) {
        this.announcementRepository = announcementRepository;
        this.userRepository = userRepository;
        this.likeRepository = likeRepository;
        this.commentRepository = commentRepository;
        this.notificationService = notificationService;
    }

    @org.springframework.cache.annotation.Cacheable(value = "announcement_feed_v2", key = "(#userId ?: 'anon') + '_' + #search + '_' + #type + '_' + #pageable.pageNumber")
    public com.connect.myapp.domain.Users.dto.PaginatedResponse<AnnouncementDTO> getPaginatedAnnouncements(
            UUID userId,
            String search,
            String type,
            org.springframework.data.domain.Pageable pageable) {

        com.connect.myapp.domain.Announcements.entity.enums.AnnouncementType enumType = null;
        if (type != null && !type.equals("ALL")) {
            try {
                enumType = com.connect.myapp.domain.Announcements.entity.enums.AnnouncementType.valueOf(type);
            } catch (Exception ignored) {
            }
        }

        // Optimization: Pass null if search is empty to skip LIKE queries in DB
        // Also prepare the LIKE pattern here to avoid PostgreSQL type inference issues
        String searchParam = (search == null || search.trim().isEmpty()) ? null
                : "%" + search.toLowerCase().trim() + "%";

        org.springframework.data.domain.Page<Announcement> page = announcementRepository.findByFiltersPaginated(
                AnnouncementStatus.ACTIVE,
                enumType,
                searchParam,
                pageable);

        long grandTotal = getCachedGrandTotal();

        // Batch fetch liked status for the current user
        java.util.Set<UUID> likedAnnouncementIds = new java.util.HashSet<>();
        if (userId != null && !page.getContent().isEmpty()) {
            java.util.List<UUID> announcementIds = page.getContent().stream()
                    .map(Announcement::getId)
                    .collect(Collectors.toList());
            likedAnnouncementIds = new java.util.HashSet<>(
                    likeRepository.findLikedAnnouncementIdsByUser(announcementIds, userId));
        }

        final java.util.Set<UUID> finalLikedIds = likedAnnouncementIds;
        List<AnnouncementDTO> dtos = page.getContent().stream()
                .map(ann -> mapToDTO(ann, userId, finalLikedIds.contains(ann.getId())))
                .collect(Collectors.toList());

        return com.connect.myapp.domain.Users.dto.PaginatedResponse.<AnnouncementDTO>builder()
                .content(dtos)
                .pageNumber(page.getNumber())
                .pageSize(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .grandTotal(grandTotal)
                .last(page.isLast())
                .build();
    }

    public List<AnnouncementDTO> getAllActiveAnnouncements(UUID userId) {
        return announcementRepository
                .findAllByStatusOrderByCreatedAtDesc(AnnouncementStatus.ACTIVE,
                        org.springframework.data.domain.PageRequest.of(0, 100))
                .getContent().stream()
                .map(ann -> mapToDTO(ann, userId, null))
                .collect(Collectors.toList());
    }

    @org.springframework.cache.annotation.Cacheable(value = "announcement_stats", key = "'grand_total'")
    public long getCachedGrandTotal() {
        return announcementRepository.countByStatusAndCreatedAtAfter(AnnouncementStatus.ACTIVE,
                java.time.LocalDateTime.now().minusYears(10));
    }

    @org.springframework.cache.annotation.Cacheable(value = "unread_announcements", key = "#since")
    public long getUnreadCountSince(String since) {
        try {
            // Handle ISO-8601 strings with 'Z' or offsets by parsing as OffsetDateTime
            // first
            java.time.LocalDateTime cutoff = java.time.OffsetDateTime.parse(since).toLocalDateTime();
            return announcementRepository.countByStatusAndCreatedAtAfter(AnnouncementStatus.ACTIVE, cutoff);
        } catch (Exception e) {
            return 0;
        }
    }

    @org.springframework.cache.annotation.CacheEvict(value = { "announcement_feed_v2",
            "announcement_stats", "announcement_comments" }, allEntries = true)
    @Transactional
    public AnnouncementDTO createAnnouncement(UUID authorId, AnnouncementDTO dto) {
        User author = validateUserExists(authorId);

        Announcement announcement = Announcement.builder()
                .author(author)
                .authorEmail(author.getEmail()) // Store email for reclamation
                .title(dto.getTitle())
                .content(dto.getContent())
                .imageUrl(dto.getImageUrl())
                .externalLink(dto.getExternalLink())
                .type(dto.getType())
                .build();

        Announcement saved = announcementRepository.save(announcement);

        if (dto.isShouldNotify() && (author.getRole() == UserRole.ADMIN || author.getRole() == UserRole.MODERATOR)) {
            notificationService.sendNotificationToAll(
                author.getFirstName() + " shared a new " + dto.getType(),
                dto.getTitle()
            );
        }

        return mapToDTO(saved, authorId, false);
    }

    @Transactional
    public void reclaimOrphanedPosts(User user) {
        List<Announcement> orphaned = announcementRepository.findAllByAuthorIsNullAndAuthorEmail(user.getEmail());
        if (!orphaned.isEmpty()) {
            for (Announcement ann : orphaned) {
                ann.setAuthor(user);
            }
            announcementRepository.saveAll(orphaned);
        }
    }

    @org.springframework.cache.annotation.CacheEvict(value = { "announcement_feed_v2",
            "announcement_stats" }, allEntries = true)
    @Transactional
    public AnnouncementDTO updateAnnouncement(UUID userId, UUID announcementId, AnnouncementDTO dto) {
        User user = validateUserExists(userId);
        Announcement announcement = announcementRepository.findById(announcementId)
                .orElseThrow(() -> new RuntimeException("Announcement not found"));

        // Only author or Admin/Moderator can update
        boolean isOwner = announcement.getAuthor() != null && announcement.getAuthor().getId().equals(userId);
        boolean isPrivileged = user.getRole() == UserRole.ADMIN || user.getRole() == UserRole.MODERATOR;

        if (!isOwner && !isPrivileged) {
            throw new RuntimeException("Only the author or Admins/Moderators can edit this post");
        }

        announcement.setTitle(dto.getTitle());
        announcement.setContent(dto.getContent());
        announcement.setImageUrl(dto.getImageUrl());
        announcement.setExternalLink(dto.getExternalLink());
        announcement.setType(dto.getType());
        if (dto.getStatus() != null)
            announcement.setStatus(dto.getStatus());

        boolean hasLiked = false;
        if (userId != null) {
            hasLiked = likeRepository.existsByAnnouncementIdAndUserId(announcementId, userId);
        }

        return mapToDTO(announcementRepository.save(announcement), userId, hasLiked);
    }

    @org.springframework.cache.annotation.CacheEvict(value = { "announcement_feed_v2",
            "announcement_stats", "announcement_comments" }, allEntries = true)
    @Transactional
    public void deleteAnnouncement(UUID userId, UUID announcementId) {
        User user = validateUserExists(userId);
        Announcement ann = announcementRepository.findById(announcementId)
                .orElseThrow(() -> new RuntimeException("Announcement not found"));

        boolean isOwner = ann.getAuthor() != null && ann.getAuthor().getId().equals(userId);
        boolean isPrivileged = user.getRole() == UserRole.ADMIN || user.getRole() == UserRole.MODERATOR;

        if (!isOwner && !isPrivileged) {
            throw new RuntimeException("Only the author or Admins/Moderators can delete this post");
        }

        announcementRepository.deleteById(announcementId);
    }

    @org.springframework.cache.annotation.CacheEvict(value = { "announcement_feed_v2",
            "announcement_stats", "announcement_comments" }, allEntries = true)
    @Transactional
    public void cleanupAnnouncements(UUID userId, String olderThan) {
        validateAdmin(userId);

        java.time.LocalDateTime cutoffDate = java.time.LocalDateTime.now();
        switch (olderThan) {
            case "1w":
                cutoffDate = cutoffDate.minusWeeks(1);
                break;
            case "1m":
                cutoffDate = cutoffDate.minusMonths(1);
                break;
            case "3m":
                cutoffDate = cutoffDate.minusMonths(3);
                break;
            case "6m":
                cutoffDate = cutoffDate.minusMonths(6);
                break;
            case "1y":
                cutoffDate = cutoffDate.minusYears(1);
                break;
            default:
                throw new IllegalArgumentException("Invalid olderThan value: " + olderThan);
        }

        announcementRepository.deleteByCreatedAtBefore(cutoffDate);
    }

    @org.springframework.cache.annotation.CacheEvict(value = { "announcement_feed_v2", "announcement_comments" }, allEntries = true)
    @Transactional
    public void toggleLike(UUID userId, UUID announcementId) {
        User user = validateUserExists(userId);
        Announcement announcement = announcementRepository.findById(announcementId)
                .orElseThrow(() -> new RuntimeException("Announcement not found"));

        likeRepository.findByAnnouncementAndUser(announcement, user).ifPresentOrElse(
                likeRepository::delete,
                () -> {
                    likeRepository.save(com.connect.myapp.domain.Announcements.entity.AnnouncementLike.builder()
                            .announcement(announcement)
                            .user(user)
                            .build());

                    // Notify author
                    if (announcement.getAuthor() != null && !announcement.getAuthor().getId().equals(userId)) {
                        notificationService.sendNotification(
                                announcement.getAuthor().getId(),
                                "New Like!",
                                user.getFirstName() + " liked your post: " + announcement.getTitle());
                    }
                });
    }

    @org.springframework.cache.annotation.Cacheable(value = "announcement_comments", key = "#announcementId")
    public List<com.connect.myapp.domain.Announcements.dto.AnnouncementCommentDTO> getComments(UUID announcementId) {
        Announcement announcement = announcementRepository.findById(announcementId)
                .orElseThrow(() -> new RuntimeException("Announcement not found"));
        
        return (announcement.getComments() != null ? announcement.getComments() : new java.util.ArrayList<com.connect.myapp.domain.Announcements.entity.AnnouncementComment>())
                .stream()
                .map(comment -> com.connect.myapp.domain.Announcements.dto.AnnouncementCommentDTO.builder()
                        .id(comment.getId())
                        .authorId(comment.getUser() != null ? comment.getUser().getId() : null)
                        .authorName(comment.getUser() != null ? (comment.getUser().getFirstName() + " " + comment.getUser().getLastName()) : "Unknown")
                        .authorCollegeId(comment.getUser() != null ? comment.getUser().getCollegeId() : null)
                        .authorImage(comment.getUser() != null ? comment.getUser().getProfilePicUrl() : null)
                        .content(comment.getContent())
                        .createdAt(comment.getCreatedAt())
                        .build())
                .sorted(java.util.Comparator.comparing(com.connect.myapp.domain.Announcements.dto.AnnouncementCommentDTO::getCreatedAt, java.util.Comparator.nullsLast(java.util.Comparator.naturalOrder())))
                .collect(Collectors.toList());
    }

    @org.springframework.cache.annotation.CacheEvict(value = { "announcement_feed_v2", "announcement_comments" }, allEntries = true)
    @Transactional
    public com.connect.myapp.domain.Announcements.dto.AnnouncementCommentDTO addComment(UUID userId,
            UUID announcementId, String content) {
        User user = validateUserExists(userId);
        Announcement announcement = announcementRepository.findById(announcementId)
                .orElseThrow(() -> new RuntimeException("Announcement not found"));

        // Rate Limiting: 10 seconds between comments
        commentRepository.findFirstByUserOrderByCreatedAtDesc(user).ifPresent(lastComment -> {
            if (lastComment.getCreatedAt().plusSeconds(3).isAfter(java.time.LocalDateTime.now())) {
                throw new RuntimeException("Slow down! Please wait 3 seconds between comments.");
            }
        });

        com.connect.myapp.domain.Announcements.entity.AnnouncementComment comment = com.connect.myapp.domain.Announcements.entity.AnnouncementComment
                .builder()
                .announcement(announcement)
                .user(user)
                .content(content)
                .build();

        comment = commentRepository.save(comment);

        // Notify author
        if (announcement.getAuthor() != null && !announcement.getAuthor().getId().equals(userId)) {
            notificationService.sendNotification(
                    announcement.getAuthor().getId(),
                    "New Comment",
                    user.getFirstName() + " commented on your post: " + announcement.getTitle());
        }

        return com.connect.myapp.domain.Announcements.dto.AnnouncementCommentDTO.builder()
                .id(comment.getId())
                .authorId(user.getId())
                .authorName(user.getFirstName() + " " + user.getLastName())
                .authorCollegeId(user.getCollegeId())
                .authorImage(user.getProfilePicUrl())
                .content(comment.getContent())
                .createdAt(comment.getCreatedAt())
                .build();
    }

    @org.springframework.cache.annotation.CacheEvict(value = "announcement_feed_v2", allEntries = true)
    @Transactional
    public void deleteComment(UUID userId, UUID commentId) {
        com.connect.myapp.domain.Announcements.entity.AnnouncementComment comment = commentRepository
                .findById(commentId)
                .orElseThrow(() -> new RuntimeException("Comment not found"));
        User user = validateUserExists(userId);

        boolean isOwner = comment.getUser().getId().equals(userId);
        boolean isPrivileged = user.getRole() == UserRole.ADMIN || user.getRole() == UserRole.MODERATOR;

        if (!isOwner && !isPrivileged) {
            throw new RuntimeException("Only the author or Admins/Moderators can delete this comment");
        }

        commentRepository.delete(comment);
    }

    private User validateUserExists(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));
    }

    private User validateAdmin(UUID userId) {
        User user = validateUserExists(userId);
        if (user.getRole() == UserRole.ADMIN) {
            return user;
        }
        throw new RuntimeException("Only Admins can perform this action");
    }

    private User validateModeratorOrAdmin(UUID userId) {
        User user = validateUserExists(userId);
        if (user.getRole() == UserRole.ADMIN || user.getRole() == UserRole.MODERATOR) {
            return user;
        }
        throw new RuntimeException("Only Moderators or Admins can perform this action");
    }

    private AnnouncementDTO mapToDTO(Announcement announcement, UUID userId, Boolean preCalculatedHasLiked) {
        boolean hasLiked = preCalculatedHasLiked != null ? preCalculatedHasLiked : false;
        long likesCount = 0;
        List<com.connect.myapp.domain.Announcements.dto.AnnouncementCommentDTO> commentDTOs = new java.util.ArrayList<>();

        if (announcement.getLikes() != null) {
            likesCount = announcement.getLikes().size();
            if (userId != null && preCalculatedHasLiked == null) {
                hasLiked = likeRepository.existsByAnnouncementIdAndUserId(announcement.getId(), userId);
            }
        }

        if (announcement.getComments() != null) {
            commentDTOs = announcement.getComments().stream()
                    .map(c -> com.connect.myapp.domain.Announcements.dto.AnnouncementCommentDTO.builder()
                            .id(c.getId())
                            .authorId(c.getUser().getId())
                            .authorName(c.getUser().getFirstName() + " " + c.getUser().getLastName())
                            .authorCollegeId(c.getUser().getCollegeId())
                            .authorImage(c.getUser().getProfilePicUrl())
                            .content(c.getContent())
                            .createdAt(c.getCreatedAt())
                            .build())
                    .sorted(java.util.Comparator.comparing(com.connect.myapp.domain.Announcements.dto.AnnouncementCommentDTO::getCreatedAt))
                    .collect(Collectors.toList());
        }

        UUID authorId = null;
        String authorName = "Community";
        String authorCollegeId = "system";
        String authorImage = null;

        if (announcement.getAuthor() != null) {
            authorId = announcement.getAuthor().getId();
            authorName = announcement.getAuthor().getFirstName() + " " + announcement.getAuthor().getLastName();
            authorCollegeId = announcement.getAuthor().getCollegeId();
            authorImage = announcement.getAuthor().getProfilePicUrl();
        }

        return AnnouncementDTO.builder()
                .id(announcement.getId())
                .authorId(authorId)
                .authorName(authorName)
                .authorCollegeId(authorCollegeId)
                .authorImage(authorImage)
                .title(announcement.getTitle())
                .content(announcement.getContent())
                .imageUrl(announcement.getImageUrl())
                .externalLink(announcement.getExternalLink())
                .type(announcement.getType())
                .status(announcement.getStatus())
                .createdAt(announcement.getCreatedAt())
                .likesCount(likesCount)
                .hasLiked(hasLiked)
                .comments(commentDTOs)
                .build();
    }

}
