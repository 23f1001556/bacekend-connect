package com.connect.myapp.domain.Subject.Repository;

import com.connect.myapp.domain.Subject.entity.CurrentSubject.UserSubject;
import com.connect.myapp.domain.Users.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface UserSubjectRepository extends JpaRepository<UserSubject, Long> {
    List<UserSubject> findByUser(User user);
    void deleteBySubject(com.connect.myapp.domain.Subject.entity.CurrentSubject.Subject subject);
}
