package com.connect.myapp.domain.Subject.service;

import com.connect.myapp.domain.Subject.Repository.SubjectRepository;
import com.connect.myapp.domain.Subject.Repository.UserSubjectRepository;
import com.connect.myapp.domain.Subject.entity.CurrentSubject.Subject;
import com.connect.myapp.domain.Subject.entity.CurrentSubject.UserSubject;
import com.connect.myapp.domain.Subject.entity.enums.AllSubject;
import com.connect.myapp.domain.Users.entity.User;
import com.connect.myapp.domain.Users.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class SubjectService {

    private final SubjectRepository subjectRepository;
    private final UserSubjectRepository userSubjectRepository;
    private final UserRepository userRepository;

    @Autowired
    public SubjectService(SubjectRepository subjectRepository, 
                          UserSubjectRepository userSubjectRepository, 
                          UserRepository userRepository) {
        this.subjectRepository = subjectRepository;
        this.userSubjectRepository = userSubjectRepository;
        this.userRepository = userRepository;
    }

    @jakarta.annotation.PostConstruct
    public void init() {
        seedSubjects();
    }

    /**
     * Bulk enroll a user in multiple subjects by names.
     */
    public void enrollUserInSubjects(User user, java.util.Set<String> subjectNames) {
        if (subjectNames == null || subjectNames.isEmpty()) return;

        for (String name : subjectNames) {
            try {
                AllSubject subjectEnum = AllSubject.valueOf(name.toUpperCase());
                Subject subject = subjectRepository.findByName(subjectEnum)
                        .orElseGet(() -> {
                            Subject s = Subject.builder().name(subjectEnum).build();
                            return subjectRepository.save(s);
                        });

                if (userSubjectRepository.findByUser(user).stream()
                        .noneMatch(us -> us.getSubject().getName().equals(subjectEnum))) {
                    UserSubject userSubject = UserSubject.builder()
                            .user(user)
                            .subject(subject)
                            .build();
                    userSubjectRepository.save(userSubject);
                }
            } catch (IllegalArgumentException e) {
                // Ignore invalid subject names
            }
        }
    }

    /**
     * Synchronize a user's subjects with a new set.
     * This will remove subjects not in the new set and add missing ones.
     */
    public void syncUserSubjects(User user, java.util.Set<String> subjectCodes) {
        // Remove subjects not in the new set
        List<UserSubject> currentUserSubjects = userSubjectRepository.findByUser(user);
        for (UserSubject us : currentUserSubjects) {
            String code = us.getSubject().getName().name();
            if (subjectCodes == null || !subjectCodes.contains(code)) {
                userSubjectRepository.delete(us);
            }
        }

        // Add subjects in the new set that aren't already present
        enrollUserInSubjects(user, subjectCodes);
    }

    /**
     * Get all available subjects.
     */
    public List<Subject> getAllSubjects() {
        return subjectRepository.findAll();
    }

    /**
     * Assign a subject to a user by the AllSubject enum.
     */
    public UserSubject enrollUserInSubject(UUID userId, AllSubject subjectName) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Subject subject = subjectRepository.findByName(subjectName)
                .orElseThrow(() -> new RuntimeException("Subject not found: " + subjectName));

        UserSubject userSubject = UserSubject.builder()
                .user(user)
                .subject(subject)
                .build();

        return userSubjectRepository.save(userSubject);
    }

    /**
     * Get all subjects enrolled by a user.
     */
    public List<UserSubject> getUserSubjects(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));
        return userSubjectRepository.findByUser(user);
    }

    /**
     * Seed the database with all subjects from the AllSubject enum.
     * This is useful for initial setup.
     */
    public void seedSubjects() {
        for (AllSubject subjectEnum : AllSubject.values()) {
            java.util.Optional<Subject> existing = subjectRepository.findByName(subjectEnum);
            if (existing.isEmpty()) {
                Subject subject = Subject.builder()
                        .name(subjectEnum)
                        .build();
                subjectRepository.save(subject);
            } else {
                Subject subject = existing.get();
                if (subject.getShareToken() == null) {
                    subject.setShareToken(java.util.UUID.randomUUID().toString());
                    subjectRepository.save(subject);
                }
            }
        }
    }
}
