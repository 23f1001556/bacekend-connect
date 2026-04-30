package com.connect.myapp.domain.Subject.entity.CurrentSubject;

import com.connect.myapp.domain.Subject.entity.enums.AllSubject;
import lombok.*;
import jakarta.persistence.*;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Subject {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(unique = true, nullable = false)
    private AllSubject name;

    @Column(unique = true)
    private String shareToken;
    
    @PrePersist
    public void generateToken() {
        if (shareToken == null) {
            shareToken = java.util.UUID.randomUUID().toString();
        }
    }
}