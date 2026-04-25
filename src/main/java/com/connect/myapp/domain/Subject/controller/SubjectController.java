package com.connect.myapp.domain.Subject.controller;

import com.connect.myapp.domain.Subject.entity.CurrentSubject.Subject;
import com.connect.myapp.domain.Subject.entity.CurrentSubject.UserSubject;
import com.connect.myapp.domain.Subject.entity.enums.AllSubject;
import com.connect.myapp.domain.Subject.service.SubjectService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/subjects")
public class SubjectController {

    private final SubjectService subjectService;

    @Autowired
    public SubjectController(SubjectService subjectService) {
        this.subjectService = subjectService;
    }

    /**
     * Get all subjects available in the system.
     */
    @GetMapping
    public ResponseEntity<List<Subject>> getAllSubjects() {
        return ResponseEntity.ok(subjectService.getAllSubjects());
    }

    /**
     * Enroll a user in a subject.
     */
    @PostMapping("/enroll")
    public ResponseEntity<UserSubject> enroll(@RequestParam UUID userId, @RequestParam AllSubject subject) {
        return ResponseEntity.ok(subjectService.enrollUserInSubject(userId, subject));
    }

    /**
     * Get subjects for a specific user.
     */
    @GetMapping("/user/{userId}")
    public ResponseEntity<List<UserSubject>> getUserSubjects(@PathVariable UUID userId) {
        return ResponseEntity.ok(subjectService.getUserSubjects(userId));
    }

    /**
     * Admin endpoint to populate the database with subjects from the Enum.
     */
    @PostMapping("/seed")
    public ResponseEntity<String> seedSubjects() {
        subjectService.seedSubjects();
        return ResponseEntity.ok("Subjects seeded successfully from AllSubject enum.");
    }
}
