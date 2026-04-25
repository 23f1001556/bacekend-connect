package com.connect.myapp.domain.Subject.service;

import com.connect.myapp.domain.Subject.Repository.ResourceVoteRepository;
import com.connect.myapp.domain.Subject.Repository.SubjectRepository;
import com.connect.myapp.domain.Subject.Repository.SubjectResourceRepository;
import com.connect.myapp.domain.Subject.dto.SubjectResourceDTO;
import com.connect.myapp.domain.Subject.entity.CurrentSubject.Subject;
import com.connect.myapp.domain.Subject.entity.Resource.ResourceVote;
import com.connect.myapp.domain.Subject.entity.Resource.SubjectResource;
import com.connect.myapp.domain.Subject.entity.enums.AllSubject;
import com.connect.myapp.domain.Users.entity.User;
import com.connect.myapp.domain.Users.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@Transactional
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

    public SubjectResourceDTO createResource(UUID userId, AllSubject subjectName, SubjectResourceDTO dto) {
        User author = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Subject subject = subjectRepository.findByName(subjectName)
                .orElseThrow(() -> new RuntimeException("Subject not found"));

        SubjectResource resource = SubjectResource.builder()
                .title(dto.getTitle())
                .url(dto.getUrl())
                .subject(subject)
                .author(author)
                .build();

        SubjectResource saved = resourceRepository.save(resource);
        return mapToDTO(saved);
    }

    public List<SubjectResourceDTO> getResourcesBySubject(AllSubject subjectName) {
        Subject subject = subjectRepository.findByName(subjectName)
                .orElseThrow(() -> new RuntimeException("Subject not found"));

        return resourceRepository.findBySubject(subject).stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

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
                // Remove vote if same value clicked again (toggle)
                if (voteValue == 1) resource.setUpvotes(resource.getUpvotes() - 1);
                else resource.setDownvotes(resource.getDownvotes() - 1);
                voteRepository.delete(vote);
            } else {
                // Change vote (e.g. from up to down)
                if (voteValue == 1) {
                    resource.setUpvotes(resource.getUpvotes() + 1);
                    resource.setDownvotes(resource.getDownvotes() - 1);
                } else {
                    resource.setUpvotes(resource.getUpvotes() - 1);
                    resource.setDownvotes(resource.getDownvotes() + 1);
                }
                vote.setVoteValue(voteValue);
                voteRepository.save(vote);
            }
        } else {
            // New vote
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

    private SubjectResourceDTO mapToDTO(SubjectResource resource) {
        return SubjectResourceDTO.builder()
                .id(resource.getId())
                .title(resource.getTitle())
                .url(resource.getUrl())
                .authorName(resource.getAuthor().getFirstName() + " " + resource.getAuthor().getLastName())
                .upvotes(resource.getUpvotes())
                .downvotes(resource.getDownvotes())
                .createdAt(resource.getCreatedAt())
                .build();
    }
}
