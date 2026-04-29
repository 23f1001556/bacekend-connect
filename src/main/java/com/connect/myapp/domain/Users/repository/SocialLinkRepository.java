package com.connect.myapp.domain.Users.repository;

import com.connect.myapp.domain.Users.entity.SocialLink;
import com.connect.myapp.domain.Users.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SocialLinkRepository extends JpaRepository<SocialLink, Long> {
    List<SocialLink> findByUser(User user);
    void deleteByUser(User user);
}
