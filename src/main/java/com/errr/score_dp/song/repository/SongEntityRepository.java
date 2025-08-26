package com.errr.score_dp.song.repository;

import com.errr.score_dp.song.entity.SongEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SongEntityRepository extends JpaRepository<SongEntity, Long> {
    
    Optional<SongEntity> findByTitleAndVersionNo(String title, Integer versionNo);
    
    @Query("""
        SELECT s FROM SongEntity s 
        WHERE s.versionNo = :versionNo
        ORDER BY s.title ASC
        """)
    List<SongEntity> findByVersionNo(@Param("versionNo") Integer versionNo);
    
    @Query("""
        SELECT DISTINCT s FROM SongEntity s 
        JOIN s.difficulties sd 
        WHERE sd.level = :level
        ORDER BY s.title ASC
        """)
    List<SongEntity> findByLevel(@Param("level") Integer level);
}