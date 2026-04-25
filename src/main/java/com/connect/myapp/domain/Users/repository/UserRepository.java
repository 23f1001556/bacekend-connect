package com.connect.myapp.domain.Users.repository;

import com.connect.myapp.domain.Users.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserRepository extends JpaRepository<User, UUID> {

    Optional<User> findByEmail(String email);
    Optional<User>  findByUsername(String username);
    Optional<User>  findByUserId(UUID userId);
    Optioanl<>

