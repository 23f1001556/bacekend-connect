package com.connect.myapp.domain.Subject.Repository;

import com.connect.myapp.domain.Subject.entity.CurrentSubject.Subject;
import com.connect.myapp.domain.Subject.entity.Resource.SubjectResource;
import com.connect.myapp.domain.Subject.entity.enums.ResourceStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SubjectResourceRepository extends JpaRepository<SubjectResource, Long> {
    @org.springframework.data.jpa.repository.Query("SELECT r FROM SubjectResource r LEFT JOIN FETCH r.author WHERE r.subject = :subject")
    List<SubjectResource> findBySubject(@org.springframework.data.repository.query.Param("subject") Subject subject);

    @org.springframework.data.jpa.repository.Query("SELECT r FROM SubjectResource r LEFT JOIN FETCH r.author WHERE r.subject = :subject AND (r.status = :status OR (r.status IS NULL AND :status = com.connect.myapp.domain.Subject.entity.enums.ResourceStatus.ACTIVE))")
    List<SubjectResource> findBySubjectAndStatus(@org.springframework.data.repository.query.Param("subject") Subject subject, @org.springframework.data.repository.query.Param("status") ResourceStatus status);
    
    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = {"author"})
    List<SubjectResource> findByStatus(ResourceStatus status);
    
    void deleteBySubject(Subject subject);
    List<SubjectResource> findAllByAuthorIsNullAndAuthorEmail(String authorEmail);
}
