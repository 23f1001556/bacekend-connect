package com.connect.myapp.domain.Skills.repository;

import com.connect.myapp.domain.Skills.entity.Skill;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface SkillRepository extends JpaRepository<Skill, Long> {
    Optional<Skill> findByName(String name);
    
    java.util.List<Skill> findByNameIn(java.util.Collection<String> names);
}
