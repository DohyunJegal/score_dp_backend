package com.errr.score_dp.song.service;

import com.errr.score_dp.song.dto.response.SongsByLevelResponseDto;
import com.errr.score_dp.song.dto.response.SongsWithUserDataResponseDto;
import com.errr.score_dp.song.entity.SongDifficultyEntity;
import com.errr.score_dp.song.entity.SongEntity;
import com.errr.score_dp.song.repository.SongEntityRepository;
import com.errr.score_dp.user.entity.UserEntity;
import com.errr.score_dp.user.entity.UserScoreEntity;
import com.errr.score_dp.user.repository.UserEntityRepository;
import com.errr.score_dp.user.repository.UserScoreEntityRepository;
import com.errr.score_dp.util.TitleNormalizer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class SongService {
    
    private final SongEntityRepository songEntityRepository;
    private final UserEntityRepository userEntityRepository;
    private final UserScoreEntityRepository userScoreEntityRepository;
    
    @Cacheable(value = "songsByLevel", key = "#level")
    public SongsByLevelResponseDto getSongsByLevel(Integer level) {
        log.info("Getting songs by level: {}", level);
        
        try {
            // RDBMS: 해당 레벨의 곡들 조회
            List<SongEntity> songs = songEntityRepository.findByLevel(level);
            
            if (songs.isEmpty()) {
                return SongsByLevelResponseDto.builder()
                        .success(true)
                        .message("No songs found for level " + level)
                        .level(level)
                        .songs(new ArrayList<>())
                        .totalSongs(0)
                        .build();
            }
            
            // 곡 목록 생성
            List<SongsByLevelResponseDto.SongInfo> songInfos = new ArrayList<>();
            
            for (SongEntity song : songs) {
                for (SongDifficultyEntity difficulty : song.getDifficulties()) {
                    // 요청한 레벨과 일치하는지 확인
                    if (!difficulty.getLevel().equals(level)) {
                        continue;
                    }
                    
                    SongsByLevelResponseDto.SongInfo songInfo = SongsByLevelResponseDto.SongInfo.builder()
                            .title(song.getTitle())
                            .versionNo(song.getVersionNo())
                            .versionName(song.getVersionName())
                            .level(difficulty.getLevel())
                            .perceivedLevel(difficulty.getPerceivedLevel().doubleValue())
                            .difficulty(difficulty.getDifficulty().name())
                            .build();
                    
                    songInfos.add(songInfo);
                }
            }
            
            // 결과 정렬 (체감 난이도 역순, 그 다음 정규화된 곡명 순)
            songInfos.sort((a, b) -> {
                // 체감 난이도 역순 (높은 것이 먼저)
                int perceivedLevelCompare = Double.compare(b.getPerceivedLevel(), a.getPerceivedLevel());
                if (perceivedLevelCompare != 0) {
                    return perceivedLevelCompare;
                }
                // 체감 난이도가 같으면 정규화된 곡명 순
                String normalizedA = TitleNormalizer.normalize(a.getTitle());
                String normalizedB = TitleNormalizer.normalize(b.getTitle());
                return normalizedA.compareToIgnoreCase(normalizedB);
            });
            
            return SongsByLevelResponseDto.builder()
                    .success(true)
                    .message("Successfully retrieved songs for level " + level)
                    .level(level)
                    .songs(songInfos)
                    .totalSongs(songInfos.size())
                    .build();
                    
        } catch (Exception e) {
            log.error("Failed to get songs by level {}", level, e);
            return SongsByLevelResponseDto.builder()
                    .success(false)
                    .message("Failed to retrieve songs: " + e.getMessage())
                    .build();
        }
    }
    
    @Cacheable(value = "songsWithUserData", key = "#iidxId + '_' + #level")
    public SongsWithUserDataResponseDto getSongsByLevelWithUserData(String iidxId, Integer level) {
        log.info("Getting songs by level {} with user data for IIDX ID: {}", level, iidxId);
        
        try {
            // 유저 정보 조회
            Optional<UserEntity> userOpt = userEntityRepository.findByIidxId(iidxId);
            if (userOpt.isEmpty()) {
                return SongsWithUserDataResponseDto.builder()
                        .success(false)
                        .message("User not found with IIDX ID: " + iidxId)
                        .build();
            }
            
            UserEntity user = userOpt.get();
            
            // 네이티브 쿼리를 사용하여 한 번에 조회
            List<Object[]> songDataList = userScoreEntityRepository.findSongsWithUserScoresByLevel(level, user.getId());
            
            if (songDataList.isEmpty()) {
                return SongsWithUserDataResponseDto.builder()
                        .success(true)
                        .message("No songs found for level " + level)
                        .iidxId(iidxId)
                        .djName(user.getDjName())
                        .level(level)
                        .songs(new ArrayList<>())
                        .totalSongs(0)
                        .build();
            }
            
            // 네이티브 쿼리 결과를 DTO로 변환
            List<SongsWithUserDataResponseDto.SongWithUserInfo> songWithUserInfos = new ArrayList<>();
            
            for (Object[] row : songDataList) {
                // 네이티브 쿼리 결과 매핑
                // s.id, s.title, s.version_no, s.version_name, sd.difficulty, sd.level, sd.perceived_level,
                // us.score, us.dj_level, us.clear_lamp, us.p_great, has_played
                
                String title = (String) row[1];
                Integer versionNo = (Integer) row[2];
                String versionName = (String) row[3];
                String difficulty = (String) row[4];
                Integer levelValue = (Integer) row[5];
                Double perceivedLevel = ((Number) row[6]).doubleValue();
                
                // 유저 클리어 정보
                Integer score = (Integer) row[7];
                String djLevel = (String) row[8];
                String clearLamp = (String) row[9];
                Integer pGreat = (Integer) row[10];
                Integer hasPlayedInt = (Integer) row[11];
                Boolean hasPlayed = hasPlayedInt != null && hasPlayedInt == 1;
                
                SongsWithUserDataResponseDto.UserClearInfo userClearInfo = 
                        SongsWithUserDataResponseDto.UserClearInfo.builder()
                                .hasPlayed(hasPlayed)
                                .score(score)
                                .djLevel(djLevel != null ? UserScoreEntity.DjLevel.valueOf(djLevel) : null)
                                .clearLamp(clearLamp != null ? UserScoreEntity.ClearLamp.valueOf(clearLamp) : null)
                                .pGreat(pGreat)
                                .build();
                
                SongsWithUserDataResponseDto.SongWithUserInfo songWithUserInfo = 
                        SongsWithUserDataResponseDto.SongWithUserInfo.builder()
                                .title(title)
                                .versionNo(versionNo)
                                .versionName(versionName)
                                .level(levelValue)
                                .perceivedLevel(perceivedLevel)
                                .difficulty(difficulty)
                                .userClearInfo(userClearInfo)
                                .build();
                
                songWithUserInfos.add(songWithUserInfo);
            }
            
            // 결과 정렬 (체감 난이도 역순, 그 다음 정규화된 곡명 순)
            songWithUserInfos.sort((a, b) -> {
                // 체감 난이도 역순 (높은 것이 먼저)
                int perceivedLevelCompare = Double.compare(b.getPerceivedLevel(), a.getPerceivedLevel());
                if (perceivedLevelCompare != 0) {
                    return perceivedLevelCompare;
                }
                // 체감 난이도가 같으면 정규화된 곡명 순
                String normalizedA = TitleNormalizer.normalize(a.getTitle());
                String normalizedB = TitleNormalizer.normalize(b.getTitle());
                return normalizedA.compareToIgnoreCase(normalizedB);
            });
            
            return SongsWithUserDataResponseDto.builder()
                    .success(true)
                    .message("Successfully retrieved songs with user data for level " + level)
                    .iidxId(iidxId)
                    .djName(user.getDjName())
                    .level(level)
                    .songs(songWithUserInfos)
                    .totalSongs(songWithUserInfos.size())
                    .build();
                    
        } catch (Exception e) {
            log.error("Failed to get songs by level {} with user data for IIDX ID {}", level, iidxId, e);
            return SongsWithUserDataResponseDto.builder()
                    .success(false)
                    .message("Failed to retrieve songs with user data: " + e.getMessage())
                    .build();
        }
    }
    
}