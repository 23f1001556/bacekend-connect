package com.connect.myapp.domain.Subject.Repository;

import com.connect.myapp.domain.Subject.entity.Resource.ResourceVote;
import com.connect.myapp.domain.Subject.entity.Resource.SubjectResource;
import com.connect.myapp.domain.Users.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ResourceVoteRepository extends JpaRepository<ResourceVote, Long> {
    Optional<ResourceVote> findByUserAndResource(User user, SubjectResource resource);
}
