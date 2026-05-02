package com.connect.myapp.domain.Subject.Repository;

import com.connect.myapp.domain.Subject.entity.CurrentSubject.Subject;
import com.connect.myapp.domain.Subject.entity.Resource.SubjectResource;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SubjectResourceRepository extends JpaRepository<SubjectResource, Long> {
    List<SubjectResource> findBySubject(Subject subject);
    void deleteBySubject(Subject subject);
    List<SubjectResource> findAllByAuthorIsNullAndAuthorEmail(String authorEmail);
}
