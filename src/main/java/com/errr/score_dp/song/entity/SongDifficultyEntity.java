package com.errr.score_dp.song.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "song_difficulties", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"song_id", "difficulty"})
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SongDifficultyEntity {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "song_id", nullable = false)
    private SongEntity song;
    
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Difficulty difficulty;
    
    @Column(nullable = false)
    private Integer level;
    
    @Column(name = "perceived_level", precision = 3, scale = 1)
    private BigDecimal perceivedLevel;
    
    public enum Difficulty {
        HYPER, ANOTHER, LEGGENDARIA
    }
}