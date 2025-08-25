package com.errr.score_dp.song.entity;

import com.errr.score_dp.user.entity.UserScoreEntity;
import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "songs", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"title", "version_no"})
})
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SongEntity {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(nullable = false, length = 255)
    private String title;
    
    @Column(name = "version_no", nullable = false)
    private Integer versionNo;
    
    @Column(name = "version_name", nullable = false, length = 50)
    private String versionName;
    
    @CreatedDate
    @Column(name = "created_at")
    private LocalDateTime createdAt;
    
    @OneToMany(mappedBy = "song", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @Builder.Default
    private List<SongDifficultyEntity> difficulties = new ArrayList<>();
    
    @OneToMany(mappedBy = "song", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @Builder.Default
    private List<UserScoreEntity> userScores = new ArrayList<>();
}