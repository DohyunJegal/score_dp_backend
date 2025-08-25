package com.errr.score_dp.user.repository;

import com.errr.score_dp.user.entity.UserScoreEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserScoreEntityRepository extends JpaRepository<UserScoreEntity, Long> {
    
    Optional<UserScoreEntity> findByUserIdAndSongIdAndDifficulty(
        Long userId, Long songId, UserScoreEntity.Difficulty difficulty);
    
    List<UserScoreEntity> findByUserId(Long userId);
    
    @Query(value = """
        SELECT 
            s.id as song_id, s.title, s.version_no, s.version_name,
            sd.difficulty, sd.level, sd.perceived_level,
            us.score, us.dj_level, us.clear_lamp, us.p_great,
            CASE WHEN us.id IS NOT NULL THEN 1 ELSE 0 END as has_played
        FROM songs s
        JOIN song_difficulties sd ON s.id = sd.song_id
        LEFT JOIN user_scores us ON s.id = us.song_id 
            AND us.user_id = :userId 
            AND us.difficulty = sd.difficulty
        WHERE sd.level = :level
        ORDER BY sd.perceived_level DESC, s.title ASC
        """, nativeQuery = true)
    List<Object[]> findSongsWithUserScoresByLevel(@Param("level") Integer level, 
                                                 @Param("userId") Long userId);
}