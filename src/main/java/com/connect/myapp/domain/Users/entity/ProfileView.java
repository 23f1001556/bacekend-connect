package com.connect.myapp.domain.Users.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;
import java.util.UUID;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

@Entity
@Table(name = "profile_view_v2")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProfileView {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "viewer_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private User viewer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "viewed_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private User viewed;

    @Column(nullable = false)
    private LocalDateTime viewTime;

    @Column(nullable = false)
    @Builder.Default
    private boolean seen = false;
}
