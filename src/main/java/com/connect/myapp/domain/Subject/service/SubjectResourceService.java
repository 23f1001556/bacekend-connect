package com.connect.myapp.domain.Subject.service;

import com.connect.myapp.domain.Subject.Repository.ResourceVoteRepository;
import com.connect.myapp.domain.Subject.Repository.SubjectRepository;
import com.connect.myapp.domain.Subject.Repository.SubjectResourceRepository;
import com.connect.myapp.domain.Subject.dto.SubjectResourceDTO;
import com.connect.myapp.domain.Subject.entity.CurrentSubject.Subject;
import com.connect.myapp.domain.Subject.entity.Resource.ResourceVote;
import com.connect.myapp.domain.Subject.entity.Resource.SubjectResource;
import com.connect.myapp.domain.Subject.entity.enums.AllSubject;
import com.connect.myapp.domain.Subject.entity.enums.ResourceStatus;
import com.connect.myapp.domain.Users.entity.User;
import com.connect.myapp.domain.Users.entity.enums.UserRole;
import com.connect.myapp.domain.Users.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class SubjectResourceService {

    private final SubjectResourceRepository resourceRepository;
    private final ResourceVoteRepository voteRepository;
    private final SubjectRepository subjectRepository;
    private final UserRepository userRepository;

    @Autowired
    public SubjectResourceService(SubjectResourceRepository resourceRepository,
                                  ResourceVoteRepository voteRepository,
                                  SubjectRepository subjectRepository,
                                  UserRepository userRepository) {
        this.resourceRepository = resourceRepository;
        this.voteRepository = voteRepository;
        this.subjectRepository = subjectRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public SubjectResourceDTO createResource(UUID userId, String subjectName, SubjectResourceDTO dto) {
        User author = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found: " + userId));

        String trimmedName = subjectName.trim();
        Subject subject = subjectRepository.findByNameIgnoreCase(trimmedName)
                .orElseGet(() -> {
                    // Fallback: check if it's a valid Enum name
                    try {
                        com.connect.myapp.domain.Subject.entity.enums.AllSubject subjectEnum = 
                            com.connect.myapp.domain.Subject.entity.enums.AllSubject.valueOf(trimmedName.toUpperCase());
                        
                        Subject s = Subject.builder()
                                .name(subjectEnum.name())
                                .category(subjectEnum.getCategory())
                                .build();
                        return subjectRepository.save(s);
                    } catch (Exception e) {
                        throw new RuntimeException("Subject not found and not a system enum: '" + trimmedName + "'");
                    }
                });

        SubjectResource resource = SubjectResource.builder()
                .title(dto.getTitle())
                .url(dto.getUrl())
                .subject(subject)
                .author(author)
                .authorEmail(author.getEmail()) // Store for reclamation
                .build();

        SubjectResource saved = resourceRepository.save(resource);
        return mapToDTO(saved, userId);
    }

    @Transactional
    public void reclaimOrphanedResources(User user) {
        List<SubjectResource> orphaned = resourceRepository.findAllByAuthorIsNullAndAuthorEmail(user.getEmail());
        if (!orphaned.isEmpty()) {
            for (SubjectResource res : orphaned) {
                res.setAuthor(user);
            }
            resourceRepository.saveAll(orphaned);
        }
    }

    @Transactional
    public SubjectResourceDTO updateResource(UUID requesterId, Long resourceId, SubjectResourceDTO dto) {
        User requester = userRepository.findById(requesterId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        SubjectResource resource = resourceRepository.findById(resourceId)
                .orElseThrow(() -> new RuntimeException("Resource not found"));

        boolean isOwner = resource.getAuthor() != null && resource.getAuthor().getId().equals(requesterId);
        boolean isPrivileged = requester.getRole() == UserRole.ADMIN || requester.getRole() == UserRole.MODERATOR;

        if (!isOwner && !isPrivileged) {
            throw new RuntimeException("Access denied: not the owner or a privileged user");
        }

        if (dto.getTitle() != null) resource.setTitle(dto.getTitle());
        if (dto.getUrl() != null) resource.setUrl(dto.getUrl());

        return mapToDTO(resourceRepository.save(resource), requesterId);
    }

    @Transactional
    public void deleteResource(UUID requesterId, Long resourceId) {
        User requester = userRepository.findById(requesterId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        SubjectResource resource = resourceRepository.findById(resourceId)
                .orElseThrow(() -> new RuntimeException("Resource not found"));

        boolean isOwner = resource.getAuthor() != null && resource.getAuthor().getId().equals(requesterId);
        
        if (requester.getRole() == UserRole.ADMIN || isOwner) {
            // Permanent delete for Admin or Owner
            resourceRepository.delete(resource);
            resourceRepository.flush();
        } else if (requester.getRole() == UserRole.MODERATOR) {
            // Soft delete for Moderator
            resource.setStatus(ResourceStatus.PENDING_REMOVAL);
            resourceRepository.save(resource);
        } else {
            throw new RuntimeException("Access denied: insufficient permissions");
        }
    }

    @Transactional
    public void restoreResource(UUID requesterId, Long resourceId) {
        User requester = userRepository.findById(requesterId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (requester.getRole() != UserRole.ADMIN) {
            throw new RuntimeException("Access denied: only Admin can restore resources");
        }

        SubjectResource resource = resourceRepository.findById(resourceId)
                .orElseThrow(() -> new RuntimeException("Resource not found"));

        resource.setStatus(ResourceStatus.ACTIVE);
        resourceRepository.save(resource);
    }

    @Transactional
    public void acceptDelete(UUID requesterId, Long resourceId) {
        User requester = userRepository.findById(requesterId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (requester.getRole() != UserRole.ADMIN) {
            throw new RuntimeException("Access denied: only Admin can permanently delete resources");
        }

        SubjectResource resource = resourceRepository.findById(resourceId)
                .orElseThrow(() -> new RuntimeException("Resource not found"));

        resourceRepository.delete(resource);
        resourceRepository.flush();
    }

    @Transactional(readOnly = true)
    public List<SubjectResourceDTO> getPendingResources(UUID requesterId) {
        User requester = userRepository.findById(requesterId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (requester.getRole() != UserRole.ADMIN && requester.getRole() != UserRole.MODERATOR) {
            throw new RuntimeException("Access denied: insufficient permissions");
        }

        return resourceRepository.findByStatus(ResourceStatus.PENDING_REMOVAL).stream()
                .map(r -> mapToDTO(r, requesterId))
                .collect(Collectors.toList());
    }

    public List<SubjectResourceDTO> getResourcesBySubject(String subjectName) {
        String trimmedName = subjectName.trim();
        Subject subject = subjectRepository.findByNameIgnoreCase(trimmedName)
                .orElseThrow(() -> new RuntimeException("Subject not found: " + trimmedName));

        return resourceRepository.findBySubjectAndStatus(subject, ResourceStatus.ACTIVE).stream()
                .map(r -> mapToDTO(r, null))
                .collect(Collectors.toList());

    }

    public List<SubjectResourceDTO> getPublicResourcesByShareToken(String shareToken) {
        Subject subject = subjectRepository.findByShareToken(shareToken)
                .orElseThrow(() -> new RuntimeException("Subject not found"));

        return resourceRepository.findBySubjectAndStatus(subject, ResourceStatus.ACTIVE).stream()
                .map(r -> mapToDTO(r, null))
                .collect(Collectors.toList());
    }

    public List<SubjectResourceDTO> getResourcesBySubjectWithUser(String subjectName, UUID userId) {
        String trimmedName = subjectName.trim();
        Subject subject = subjectRepository.findByNameIgnoreCase(trimmedName)
                .orElseThrow(() -> new RuntimeException("Subject not found: " + trimmedName));

        User user = userId != null ? userRepository.findById(userId).orElse(null) : null;
        boolean isPrivileged = user != null && (user.getRole() == UserRole.ADMIN || user.getRole() == UserRole.MODERATOR);

        List<SubjectResource> resources;
        if (isPrivileged) {
            resources = resourceRepository.findBySubject(subject);
        } else {
            resources = resourceRepository.findBySubjectAndStatus(subject, ResourceStatus.ACTIVE);
        }

        // Batch fetch votes for the current user for all retrieved resources
        java.util.Map<Long, Integer> userVotes = new java.util.HashMap<>();
        if (user != null && !resources.isEmpty()) {
            voteRepository.findByUserAndResourceIn(user, resources).forEach(v -> {
                userVotes.put(v.getResource().getId(), v.getVoteValue());
            });
        }

        return resources.stream()
                .map(r -> mapToDTOWithContext(r, user, userVotes))
                .collect(Collectors.toList());
    }
    
    public Subject getSubjectByShareToken(String shareToken) {
        return subjectRepository.findByShareToken(shareToken)
                .orElseThrow(() -> new RuntimeException("Subject not found"));
    }

    @Transactional
    public void vote(UUID userId, Long resourceId, int voteValue) {
        if (voteValue != 1 && voteValue != -1) {
            throw new RuntimeException("Invalid vote value");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        SubjectResource resource = resourceRepository.findById(resourceId)
                .orElseThrow(() -> new RuntimeException("Resource not found"));

        Optional<ResourceVote> existingVote = voteRepository.findByUserAndResource(user, resource);

        if (existingVote.isPresent()) {
            ResourceVote vote = existingVote.get();
            if (vote.getVoteValue() == voteValue) {
                if (voteValue == 1) resource.setUpvotes(Math.max(0, resource.getUpvotes() - 1));
                else resource.setDownvotes(Math.max(0, resource.getDownvotes() - 1));
                voteRepository.delete(vote);
            } else {
                if (voteValue == 1) {
                    resource.setUpvotes(resource.getUpvotes() + 1);
                    resource.setDownvotes(Math.max(0, resource.getDownvotes() - 1));
                } else {
                    resource.setUpvotes(Math.max(0, resource.getUpvotes() - 1));
                    resource.setDownvotes(resource.getDownvotes() + 1);
                }
                vote.setVoteValue(voteValue);
                voteRepository.save(vote);
            }
        } else {
            ResourceVote vote = ResourceVote.builder()
                    .user(user)
                    .resource(resource)
                    .voteValue(voteValue)
                    .build();

            if (voteValue == 1) resource.setUpvotes(resource.getUpvotes() + 1);
            else resource.setDownvotes(resource.getDownvotes() + 1);

            voteRepository.save(vote);
        }
        resourceRepository.save(resource);
    }

    @Transactional
    public void togglePin(UUID requesterId, Long resourceId) {
        User requester = userRepository.findById(requesterId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (requester.getRole() != UserRole.ADMIN && requester.getRole() != UserRole.MODERATOR) {
            throw new RuntimeException("Access denied: only Admin or Moderator can pin resources");
        }

        SubjectResource resource = resourceRepository.findById(resourceId)
                .orElseThrow(() -> new RuntimeException("Resource not found"));

        resource.setPinned(!resource.isPinned());
        resourceRepository.save(resource);
    }

    private SubjectResourceDTO mapToDTO(SubjectResource resource, UUID userId) {
        // Fallback for single mapping
        java.util.Map<Long, Integer> emptyVotes = new java.util.HashMap<>();
        User user = userId != null ? userRepository.findById(userId).orElse(null) : null;
        if (user != null && userId != null) {
            voteRepository.findByUserAndResource(user, resource).ifPresent(v -> emptyVotes.put(resource.getId(), v.getVoteValue()));
        }
        return mapToDTOWithContext(resource, user, emptyVotes);
    }

    private SubjectResourceDTO mapToDTOWithContext(SubjectResource resource, User currentUser, java.util.Map<Long, Integer> userVotes) {
        String authorName = "Community";
        UUID authorId = null;
        if (resource.getAuthor() != null) {
            authorName = resource.getAuthor().getFirstName() + " " + resource.getAuthor().getLastName();
            authorId = resource.getAuthor().getId();
        }

        Integer currentUserVote = userVotes.getOrDefault(resource.getId(), 0);

        return SubjectResourceDTO.builder()
                .id(resource.getId())
                .title(resource.getTitle())
                .url(resource.getUrl())
                .authorName(authorName)
                .authorId(authorId)
                .upvotes(resource.getUpvotes())
                .downvotes(resource.getDownvotes())
                .pinned(resource.isPinned())
                .createdAt(resource.getCreatedAt())
                .currentUserVote(currentUserVote)
                .status(resource.getStatus() != null ? resource.getStatus().name() : "ACTIVE")
                .build();
    }
}
