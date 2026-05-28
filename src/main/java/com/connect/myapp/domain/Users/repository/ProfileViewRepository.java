package com.connect.myapp.domain.Users.repository;

import com.connect.myapp.domain.Users.entity.ProfileView;
import com.connect.myapp.domain.Users.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ProfileViewRepository extends JpaRepository<ProfileView, UUID> {
    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = {"viewer"})
    List<ProfileView> findByViewedAndSeenFalseOrderByViewTimeDesc(User viewed);
    
    Optional<ProfileView> findByViewerAndViewed(User viewer, User viewed);
}
