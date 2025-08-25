package com.errr.score_dp.user.entity;

import com.errr.score_dp.song.entity.SongEntity;
import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

@Entity
@Table(name = "user_scores", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"user_id", "song_id", "difficulty"})
})
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserScoreEntity {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private UserEntity user;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "song_id", nullable = false)
    private SongEntity song;
    
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Difficulty difficulty;
    
    @Column(nullable = false)
    private Integer score;
    
    @Enumerated(EnumType.STRING)
    @Column(name = "dj_level", nullable = false)
    private DjLevel djLevel;
    
    @Enumerated(EnumType.STRING)
    @Column(name = "clear_lamp", nullable = false)
    private ClearLamp clearLamp;
    
    @Column(name = "p_great")
    private Integer pGreat;
    
    @CreatedDate
    @Column(name = "created_at")
    private LocalDateTime createdAt;
    
    @LastModifiedDate
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
    
    public enum Difficulty {
        HYPER, ANOTHER, LEGGENDARIA
    }
    
    public enum DjLevel {
        F, E, D, C, B, A, AA, AAA
    }
    
    public enum ClearLamp {
        NO_PLAY("NO PLAY"),
        FAILED("FAILED"),
        ASSIST_CLEAR("ASSIST CLEAR"),
        EASY_CLEAR("EASY CLEAR"),
        CLEAR("CLEAR"),
        HARD_CLEAR("HARD CLEAR"),
        EX_HARD_CLEAR("EX HARD CLEAR"),
        FULL_COMBO("FULL COMBO");
        
        private final String displayName;
        
        ClearLamp(String displayName) {
            this.displayName = displayName;
        }
        
        public String getDisplayName() {
            return displayName;
        }
        
        public static ClearLamp fromDisplayName(String displayName) {
            for (ClearLamp lamp : values()) {
                if (lamp.displayName.equals(displayName)) {
                    return lamp;
                }
            }
            return NO_PLAY;
        }
    }
}