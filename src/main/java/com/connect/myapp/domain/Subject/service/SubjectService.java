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
@Transactional(readOnly = true)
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
    @org.springframework.cache.annotation.CacheEvict(value = "all_subjects", allEntries = true)
    @Transactional
    public void enrollUserInSubjects(User user, java.util.Set<String> subjectNames) {
        if (subjectNames == null || subjectNames.isEmpty())
            return;

        // Batch fetch existing subjects
        java.util.List<Subject> existingSubjects = subjectRepository.findByNameIn(subjectNames);
        java.util.Map<String, Subject> subjectMap = existingSubjects.stream()
                .collect(java.util.stream.Collectors.toMap(Subject::getName, s -> s));

        // Get currently enrolled subjects to avoid duplicates
        java.util.Set<String> currentlyEnrolled = userSubjectRepository.findByUser(user).stream()
                .map(us -> us.getSubject().getName())
                .collect(java.util.stream.Collectors.toSet());

        java.util.List<UserSubject> newEnrollments = new java.util.ArrayList<>();

        for (String name : subjectNames) {
            Subject subject = subjectMap.get(name);
            if (subject == null) {
                // If not found, create it (fallback)
                subject = Subject.builder().name(name).category("General").build();
                subject = subjectRepository.save(subject);
                subjectMap.put(name, subject);
            }

            if (!currentlyEnrolled.contains(name)) {
                newEnrollments.add(UserSubject.builder()
                        .user(user)
                        .subject(subject)
                        .build());
            }
        }

        if (!newEnrollments.isEmpty()) {
            userSubjectRepository.saveAll(newEnrollments);
        }
    }

    /**
     * Synchronize a user's subjects with a new set.
     * This will remove subjects not in the new set and add missing ones.
     */
    @Transactional
    public void syncUserSubjects(User user, java.util.Set<String> subjectCodes) {
        if (subjectCodes == null) subjectCodes = new java.util.HashSet<>();
        
        // Remove subjects not in the new set
        List<UserSubject> currentUserSubjects = userSubjectRepository.findByUser(user);
        java.util.List<UserSubject> toDelete = new java.util.ArrayList<>();
        
        for (UserSubject us : currentUserSubjects) {
            String name = us.getSubject().getName();
            if (!subjectCodes.contains(name)) {
                toDelete.add(us);
            }
        }
        
        if (!toDelete.isEmpty()) {
            userSubjectRepository.deleteAll(toDelete);
        }

        // Add subjects in the new set that aren't already present
        enrollUserInSubjects(user, subjectCodes);
    }

    /**
     * Get all available subjects.
     */
    @org.springframework.cache.annotation.Cacheable(value = "all_subjects")
    public List<Subject> getAllSubjects() {
        return subjectRepository.findAll();
    }

    /**
     * Assign a subject to a user by the AllSubject enum.
     */
    @org.springframework.cache.annotation.CacheEvict(value = "all_subjects", allEntries = true)
    @Transactional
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
    @org.springframework.cache.annotation.CacheEvict(value = "all_subjects", allEntries = true)
    @Transactional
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
