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

    // Simple cache for shared subjects list
    private List<Subject> cachedSubjects = null;
    private long lastCacheUpdate = 0;
    private static final long CACHE_TTL = 15 * 60 * 1000; // 15 minutes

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

    private void invalidateCache() {
        cachedSubjects = null;
    }

    /**
     * Bulk enroll a user in multiple subjects by names.
     */
    public void enrollUserInSubjects(User user, java.util.Set<String> subjectNames) {
        if (subjectNames == null || subjectNames.isEmpty())
            return;

        boolean subjectsCreated = false;
        for (String name : subjectNames) {
            Subject subject = subjectRepository.findByName(name)
                    .orElseGet(() -> {
                        Subject s = Subject.builder()
                                .name(name)
                                .category("General")
                                .build();
                        return subjectRepository.save(s);
                    });

            if (userSubjectRepository.findByUser(user).stream()
                    .noneMatch(us -> us.getSubject().getName().equals(name))) {
                UserSubject userSubject = UserSubject.builder()
                        .user(user)
                        .subject(subject)
                        .build();
                userSubjectRepository.save(userSubject);
            }
        }
        // Invalidate cache if new subjects were potentially added (simplification)
        invalidateCache();
    }

    /**
     * Synchronize a user's subjects with a new set.
     * This will remove subjects not in the new set and add missing ones.
     */
    public void syncUserSubjects(User user, java.util.Set<String> subjectCodes) {
        // Remove subjects not in the new set
        List<UserSubject> currentUserSubjects = userSubjectRepository.findByUser(user);
        for (UserSubject us : currentUserSubjects) {
            String name = us.getSubject().getName();
            if (subjectCodes == null || !subjectCodes.contains(name)) {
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
        long now = System.currentTimeMillis();
        if (cachedSubjects != null && (now - lastCacheUpdate) < CACHE_TTL) {
            return cachedSubjects;
        }

        List<Subject> fresh = subjectRepository.findAll();
        cachedSubjects = fresh;
        lastCacheUpdate = now;
        return fresh;
    }

    /**
     * Assign a subject to a user by the AllSubject enum.
     */
    public UserSubject enrollUserInSubject(UUID userId, String subjectName) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Subject subject = subjectRepository.findByName(subjectName)
                .orElseGet(() -> {
                    Subject s = Subject.builder()
                            .name(subjectName)
                            .category("General")
                            .build();
                    return subjectRepository.save(s);
                });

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
            String name = subjectEnum.name();
            String category = subjectEnum.getCategory();
            java.util.Optional<Subject> existing = subjectRepository.findByName(name);
            
            if (existing.isEmpty()) {
                Subject subject = Subject.builder()
                        .name(name)
                        .category(category)
                        .build();
                subjectRepository.save(subject);
            } else {
                Subject subject = existing.get();
                boolean updated = false;
                if (subject.getShareToken() == null) {
                    subject.setShareToken(java.util.UUID.randomUUID().toString());
                    updated = true;
                }
                // Update category if it's different or null
                if (subject.getCategory() == null || !subject.getCategory().equals(category)) {
                    subject.setCategory(category);
                    updated = true;
                }
                if (updated) {
                    subjectRepository.save(subject);
                }
            }
        }
    }
}
