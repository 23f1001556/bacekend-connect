package com.connect.myapp.domain.Users.service;

import com.connect.myapp.domain.Notifications.service.NotificationService;
import com.connect.myapp.domain.Users.dto.ProfileViewDTO;
import com.connect.myapp.domain.Users.entity.ProfileView;
import com.connect.myapp.domain.Users.entity.User;
import com.connect.myapp.domain.Users.repository.ProfileViewRepository;
import com.connect.myapp.domain.Users.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProfileViewService {
    private final ProfileViewRepository profileViewRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;

    @Transactional
    public void recordView(UUID viewerId, UUID viewedId) {
        if (viewerId.equals(viewedId)) return;

        User viewer = userRepository.findById(viewerId).orElseThrow();
        if ("ADMIN".equals(viewer.getRole())) return;
        
        User viewed = userRepository.findById(viewedId).orElseThrow();

        ProfileView view = profileViewRepository.findByViewerAndViewed(viewer, viewed)
                .orElse(ProfileView.builder()
                        .viewer(viewer)
                        .viewed(viewed)
                        .build());

        view.setViewTime(LocalDateTime.now());
        view.setSeen(false);
        profileViewRepository.save(view);

        // Notify the viewed user — include data payload
        String viewerName = viewer.getFirstName() + " " + viewer.getLastName();
        String viewerIdentifier = (viewer.getUsername() != null && !viewer.getUsername().isBlank()) 
            ? viewer.getUsername() 
            : viewer.getCollegeId();
            
        notificationService.sendNotificationWithData(
            viewedId, 
            "New Profile View", 
            viewerName + " just checked out your profile!",
            java.util.Map.of(
                "type", "PROFILE_VIEW",
                "viewerId", viewer.getId().toString(),
                "viewerName", viewerName,
                "link", "/dashboard/users/profile?u=" + viewerIdentifier
            )
        );
    }

    @Transactional(readOnly = true)
    public List<ProfileViewDTO> getUnseenViews(UUID userId) {
        return userRepository.findById(userId)
                .map(user -> profileViewRepository.findByViewedAndSeenFalseOrderByViewTimeDesc(user)
                        .stream()
                        .map(v -> ProfileViewDTO.builder()
                                .id(v.getId())
                                .viewerId(v.getViewer().getId().toString())
                                .viewerName(v.getViewer().getFirstName() + " " + v.getViewer().getLastName())
                                .viewerUsername(v.getViewer().getUsername())
                                .viewerCollegeId(v.getViewer().getCollegeId())
                                .viewerImage(v.getViewer().getProfilePicUrl())
                                .viewTime(v.getViewTime())
                                .build())
                        .collect(Collectors.toList()))
                .orElse(List.of());
    }

    @Transactional
    public void markAllAsSeen(UUID userId) {
        userRepository.findById(userId).ifPresent(user -> {
            List<ProfileView> views = profileViewRepository.findByViewedAndSeenFalseOrderByViewTimeDesc(user);
            profileViewRepository.deleteAll(views);
        });
    }

    @Transactional
    public void markAsSeen(UUID viewId) {
        profileViewRepository.findById(viewId).ifPresent(profileViewRepository::delete);
    }
}
