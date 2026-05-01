package com.connect.myapp.domain.Library.entity;

import com.connect.myapp.domain.Users.entity.User;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.LocalDateTime;

@Entity
@Table(name = "library_documents")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LibraryDocument {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    private String category;

    private String description;

    @Column(nullable = false)
    private String fileUrl;

    private String fileName;

    private String fileType;

    private long fileSize;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "uploader_id")
    @OnDelete(action = OnDeleteAction.CASCADE)
    private User uploader;

    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
