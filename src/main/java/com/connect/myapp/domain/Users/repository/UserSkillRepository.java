package com.connect.myapp.domain.Users.repository;

import com.connect.myapp.domain.Users.entity.User;
import com.connect.myapp.domain.Users.entity.UserSkill;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface UserSkillRepository extends JpaRepository<UserSkill, Long> {
    List<UserSkill> findByUser(User user);
    void deleteByUser(User user);
}
