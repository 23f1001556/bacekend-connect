package com.connect.myapp.domain.Library.repository;

import com.connect.myapp.domain.Library.entity.LibraryDocument;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface LibraryRepository extends JpaRepository<LibraryDocument, Long> {
    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = {"uploader"})
    java.util.List<LibraryDocument> findTop20ByOrderByCreatedAtDesc();
}
