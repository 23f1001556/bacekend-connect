package com.connect.myapp.domain.Subject.entity.CurrentSubject;

import lombok.*;
import jakarta.persistence.*;

@Entity
@Table(name = "subjects", indexes = {
    @Index(name = "idx_subject_name", columnList = "name"),
    @Index(name = "idx_subject_token", columnList = "shareToken")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Subject {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String name;

    @Column(unique = true)
    private String shareToken;

    @Column(nullable = true)
    private String category;
    
    @PrePersist
    public void generateToken() {
        if (shareToken == null) {
            shareToken = java.util.UUID.randomUUID().toString();
        }
    }
}