package com.connect.myapp.domain.Users.repository;

import com.connect.myapp.domain.Users.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserRepository extends JpaRepository<User, UUID> {

    Optional<User> findByEmail(String email);

    Optional<User> findByUsername(String username);

    List<User> findByFirstNameContainingIgnoreCaseOrLastNameContainingIgnoreCaseOrUsernameContainingIgnoreCase(
            String firstName, String lastName, String username);

    boolean existsByUsername(String username);

    boolean existsByEmail(String email);

    @org.springframework.data.jpa.repository.Query("SELECT DISTINCT u FROM User u " +
            "LEFT JOIN u.subjects us " +
            "LEFT JOIN us.subject s " +
            "WHERE (:state IS NULL OR :state = '' OR u.state = :state) " +
            "AND (:subjectName IS NULL OR s.name = :subjectName)")
    List<User> findByStateAndSubjectFilter(@org.springframework.data.repository.query.Param("state") String state, 
                                           @org.springframework.data.repository.query.Param("subjectName") com.connect.myapp.domain.Subject.entity.enums.AllSubject subjectName);
}
