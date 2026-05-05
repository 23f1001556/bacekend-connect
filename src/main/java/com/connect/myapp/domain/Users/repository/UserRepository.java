package com.connect.myapp.domain.Users.repository;

import com.connect.myapp.domain.Users.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserRepository extends JpaRepository<User, UUID> {

        @org.springframework.data.jpa.repository.Query("SELECT DISTINCT u FROM User u " +
            "LEFT JOIN FETCH u.socialLinks " +
            "LEFT JOIN FETCH u.skills s " +
            "LEFT JOIN FETCH s.skill " +
            "LEFT JOIN FETCH u.subjects " +
            "WHERE u.email = :email")
        Optional<User> findByEmail(@org.springframework.data.repository.query.Param("email") String email);

        Optional<User> findByEmailAndStatus(String email, com.connect.myapp.domain.Users.entity.enums.UserStatus status);

        @org.springframework.data.jpa.repository.Query("SELECT DISTINCT u FROM User u " +
            "LEFT JOIN FETCH u.socialLinks " +
            "LEFT JOIN FETCH u.skills s " +
            "LEFT JOIN FETCH s.skill " +
            "LEFT JOIN FETCH u.subjects " +
            "WHERE u.username = :username")
        Optional<User> findByUsername(@org.springframework.data.repository.query.Param("username") String username);

        Optional<User> findByUsernameAndStatus(String username, com.connect.myapp.domain.Users.entity.enums.UserStatus status);

        List<User> findByFirstNameContainingIgnoreCaseOrLastNameContainingIgnoreCaseOrUsernameContainingIgnoreCase(
                        String firstName, String lastName, String username);

        boolean existsByUsername(String username);

        boolean existsByEmail(String email);

        @org.springframework.data.jpa.repository.Query("SELECT u FROM User u WHERE u.status = :status OR u.status IS NULL")
        List<User> findAllActive(@org.springframework.data.repository.query.Param("status") com.connect.myapp.domain.Users.entity.enums.UserStatus status);

        @org.springframework.data.jpa.repository.Query("SELECT u FROM User u WHERE u.status = :status OR u.status IS NULL")
        org.springframework.data.domain.Page<User> findAllActivePaginated(
            @org.springframework.data.repository.query.Param("status") com.connect.myapp.domain.Users.entity.enums.UserStatus status, 
            org.springframework.data.domain.Pageable pageable);

        @org.springframework.data.jpa.repository.Query("SELECT u FROM User u WHERE (u.status = 'ACTIVE' OR u.status IS NULL) " +
            "AND (:search IS NULL OR :search = '' OR LOWER(u.firstName) LIKE LOWER(CONCAT('%', :search, '%')) " +
            "OR LOWER(u.lastName) LIKE LOWER(CONCAT('%', :search, '%')) " +
            "OR LOWER(u.username) LIKE LOWER(CONCAT('%', :search, '%'))) " +
            "AND (:isProfessional IS NULL OR u.isProfessional = :isProfessional) " +
            "AND (:state IS NULL OR u.state = :state)")
        org.springframework.data.domain.Page<User> findByFiltersPaginated(
            @org.springframework.data.repository.query.Param("search") String search,
            @org.springframework.data.repository.query.Param("isProfessional") Boolean isProfessional,
            @org.springframework.data.repository.query.Param("state") String state,
            org.springframework.data.domain.Pageable pageable);

        long countByLastActiveAfter(java.time.LocalDateTime timestamp);
}
