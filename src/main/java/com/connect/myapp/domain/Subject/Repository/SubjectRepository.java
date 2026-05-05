package com.connect.myapp.domain.Subject.Repository;

import com.connect.myapp.domain.Subject.entity.CurrentSubject.Subject;
import com.connect.myapp.domain.Subject.entity.enums.AllSubject;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface SubjectRepository extends JpaRepository<Subject, Long> {
    Optional<Subject> findByName(String name);
    java.util.List<Subject> findByNameIn(java.util.Collection<String> names);
    Optional<Subject> findByNameIgnoreCase(String name);
    Optional<Subject> findByShareToken(String shareToken);
}
