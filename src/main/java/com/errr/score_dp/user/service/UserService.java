package com.errr.score_dp.user.service;

import com.errr.score_dp.song.entity.SongEntity;
import com.errr.score_dp.song.repository.SongEntityRepository;
import com.errr.score_dp.user.dto.request.UserCrawledDataRequestDto;
import com.errr.score_dp.user.dto.response.UserResponseDto;
import com.errr.score_dp.user.entity.UserEntity;
import com.errr.score_dp.user.entity.UserScoreEntity;
import com.errr.score_dp.user.repository.UserEntityRepository;
import com.errr.score_dp.user.repository.UserScoreEntityRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserService {
    
    private final UserEntityRepository userEntityRepository;
    private final UserScoreEntityRepository userScoreEntityRepository;
    private final SongEntityRepository songEntityRepository;
    
    public List<UserEntity> getAllUsers() {
        return userEntityRepository.findAll();
    }
    
    @Transactional
    public UserResponseDto registerUser(String iidxId, UserCrawledDataRequestDto requestDto) {
        log.info("Registering new user with IIDX ID: {}", iidxId);
        
        // 이미 존재하는지 확인
        if (userEntityRepository.existsByIidxId(iidxId)) {
            return UserResponseDto.builder()
                    .success(false)
                    .message("User already exists with IIDX ID: " + iidxId)
                    .build();
        }
        
        try {
            // 사용자 생성
            UserEntity user = UserEntity.builder()
                    .djName(requestDto.getUserInfo().getDjName())
                    .iidxId(requestDto.getUserInfo().getIidxId())
                    .dpRank(requestDto.getUserInfo().getDpRank())
                    .build();
            
            UserEntity savedUser = userEntityRepository.save(user);
            log.info("Created new user: {} ({})", savedUser.getDjName(), savedUser.getIidxId());
            
            // 스코어 데이터 저장
            int newScores = saveUserScores(savedUser, requestDto);
            
            return UserResponseDto.builder()
                    .success(true)
                    .message("User registered successfully")
                    .userId(savedUser.getId())
                    .djName(savedUser.getDjName())
                    .iidxId(savedUser.getIidxId())
                    .dpRank(savedUser.getDpRank())
                    .totalScores(newScores)
                    .updatedScores(0)
                    .newScores(newScores)
                    .build();
                    
        } catch (Exception e) {
            log.error("Failed to register user with IIDX ID: {}", iidxId, e);
            return UserResponseDto.builder()
                    .success(false)
                    .message("Failed to register user: " + e.getMessage())
                    .build();
        }
    }
    
    @Transactional
    public UserResponseDto updateUserData(String iidxId, UserCrawledDataRequestDto requestDto) {
        log.info("Updating user data for IIDX ID: {}", iidxId);
        
        Optional<UserEntity> userOpt = userEntityRepository.findByIidxId(iidxId);
        if (userOpt.isEmpty()) {
            return UserResponseDto.builder()
                    .success(false)
                    .message("User not found with IIDX ID: " + iidxId)
                    .build();
        }
        
        try {
            UserEntity user = userOpt.get();
            
            // 사용자 정보 업데이트
            user.setDjName(requestDto.getUserInfo().getDjName());
            user.setDpRank(requestDto.getUserInfo().getDpRank());
            UserEntity updatedUser = userEntityRepository.save(user);
            
            log.info("Updated user info: {} ({})", updatedUser.getDjName(), updatedUser.getIidxId());
            
            // 스코어 데이터 업데이트
            ScoreUpdateResult result = updateUserScores(updatedUser, requestDto);
            
            return UserResponseDto.builder()
                    .success(true)
                    .message("User data updated successfully")
                    .userId(updatedUser.getId())
                    .djName(updatedUser.getDjName())
                    .iidxId(updatedUser.getIidxId())
                    .dpRank(updatedUser.getDpRank())
                    .totalScores(result.getTotal())
                    .updatedScores(result.getUpdated())
                    .newScores(result.getNew())
                    .build();
                    
        } catch (Exception e) {
            log.error("Failed to update user data for IIDX ID: {}", iidxId, e);
            return UserResponseDto.builder()
                    .success(false)
                    .message("Failed to update user data: " + e.getMessage())
                    .build();
        }
    }
    
    private int saveUserScores(UserEntity user, UserCrawledDataRequestDto requestDto) {
        int savedCount = 0;
        
        for (UserCrawledDataRequestDto.SongScoreDto songDto : requestDto.getSongs()) {
            // score가 0인 곡은 저장하지 않음
            if (songDto.getScore() == null || songDto.getScore() <= 0) {
                continue;
            }
            
            try {
                // Song 엔티티 찾기 또는 생성
                SongEntity songEntity = findOrCreateSong(songDto);
                
                // pGreat 디버깅 로그 추가
                Integer pGreat = songDto.getPGreat();
                log.debug("Song: {}, pGreat from DTO: {}", songDto.getTitle(), pGreat);
                
                // UserScore 엔티티 생성
                UserScoreEntity userScore = UserScoreEntity.builder()
                        .user(user)
                        .song(songEntity)
                        .difficulty(parseDifficulty(songDto.getDifficulty()))
                        .score(songDto.getScore())
                        .djLevel(parseDjLevel(songDto.getDjLevel()))
                        .clearLamp(parseClearLamp(songDto.getClearLamp()))
                        .pGreat(pGreat)
                        .build();
                
                log.debug("UserScore entity pGreat before save: {}", userScore.getPGreat());
                
                userScoreEntityRepository.save(userScore);
                savedCount++;
                
            } catch (Exception e) {
                log.warn("Failed to save score for song: {} ({})", songDto.getTitle(), songDto.getDifficulty(), e);
            }
        }
        
        log.info("Saved {} scores for user: {}", savedCount, user.getDjName());
        return savedCount;
    }
    
    private ScoreUpdateResult updateUserScores(UserEntity user, UserCrawledDataRequestDto requestDto) {
        int totalCount = 0;
        int updatedCount = 0;
        int newCount = 0;
        
        for (UserCrawledDataRequestDto.SongScoreDto songDto : requestDto.getSongs()) {
            // score가 0인 곡은 처리하지 않음
            if (songDto.getScore() == null || songDto.getScore() <= 0) {
                continue;
            }
            
            try {
                // Song 엔티티 찾기 또는 생성
                SongEntity songEntity = findOrCreateSong(songDto);
                UserScoreEntity.Difficulty difficulty = parseDifficulty(songDto.getDifficulty());
                
                Optional<UserScoreEntity> existingScore = userScoreEntityRepository
                        .findByUserIdAndSongIdAndDifficulty(
                                user.getId(), songEntity.getId(), difficulty);
                
                if (existingScore.isPresent()) {
                    // 기존 스코어 업데이트
                    UserScoreEntity score = existingScore.get();
                    Integer pGreat = songDto.getPGreat();
                    log.debug("Updating score for song: {}, pGreat from DTO: {}", songDto.getTitle(), pGreat);
                    
                    score.setScore(songDto.getScore());
                    score.setDjLevel(parseDjLevel(songDto.getDjLevel()));
                    score.setClearLamp(parseClearLamp(songDto.getClearLamp()));
                    score.setPGreat(pGreat);
                    
                    log.debug("UserScore entity pGreat before update: {}", score.getPGreat());
                    
                    userScoreEntityRepository.save(score);
                    updatedCount++;
                } else {
                    // 새로운 스코어 생성
                    Integer pGreat = songDto.getPGreat();
                    log.debug("Creating new score for song: {}, pGreat from DTO: {}", songDto.getTitle(), pGreat);
                    
                    UserScoreEntity newScore = UserScoreEntity.builder()
                            .user(user)
                            .song(songEntity)
                            .difficulty(difficulty)
                            .score(songDto.getScore())
                            .djLevel(parseDjLevel(songDto.getDjLevel()))
                            .clearLamp(parseClearLamp(songDto.getClearLamp()))
                            .pGreat(pGreat)
                            .build();
                    
                    log.debug("New UserScore entity pGreat before save: {}", newScore.getPGreat());
                    
                    userScoreEntityRepository.save(newScore);
                    newCount++;
                }
                
                totalCount++;
                
            } catch (Exception e) {
                log.warn("Failed to update score for song: {} ({})", songDto.getTitle(), songDto.getDifficulty(), e);
            }
        }
        
        log.info("Updated scores for user {}: {} total, {} updated, {} new", 
                user.getDjName(), totalCount, updatedCount, newCount);
        
        return new ScoreUpdateResult(totalCount, updatedCount, newCount);
    }
    
    private SongEntity findOrCreateSong(UserCrawledDataRequestDto.SongScoreDto songDto) {
        Optional<SongEntity> existingSong = songEntityRepository
                .findByTitleAndVersionNo(songDto.getTitle(), songDto.getVersionNo());
        
        if (existingSong.isPresent()) {
            return existingSong.get();
        }
        
        // 새로운 Song 생성
        SongEntity newSong = SongEntity.builder()
                .title(songDto.getTitle())
                .versionNo(songDto.getVersionNo())
                .versionName(songDto.getVersionName())
                .build();
        
        return songEntityRepository.save(newSong);
    }
    
    private UserScoreEntity.Difficulty parseDifficulty(String difficulty) {
        return switch (difficulty.toUpperCase()) {
            case "HYPER" -> UserScoreEntity.Difficulty.HYPER;
            case "ANOTHER" -> UserScoreEntity.Difficulty.ANOTHER;
            case "LEGGENDARIA" -> UserScoreEntity.Difficulty.LEGGENDARIA;
            default -> throw new IllegalArgumentException("Unknown difficulty: " + difficulty);
        };
    }
    
    private UserScoreEntity.DjLevel parseDjLevel(String djLevel) {
        return switch (djLevel.toUpperCase()) {
            case "F" -> UserScoreEntity.DjLevel.F;
            case "E" -> UserScoreEntity.DjLevel.E;
            case "D" -> UserScoreEntity.DjLevel.D;
            case "C" -> UserScoreEntity.DjLevel.C;
            case "B" -> UserScoreEntity.DjLevel.B;
            case "A" -> UserScoreEntity.DjLevel.A;
            case "AA" -> UserScoreEntity.DjLevel.AA;
            case "AAA" -> UserScoreEntity.DjLevel.AAA;
            default -> UserScoreEntity.DjLevel.F;
        };
    }
    
    private UserScoreEntity.ClearLamp parseClearLamp(String clearLamp) {
        return UserScoreEntity.ClearLamp.fromDisplayName(clearLamp);
    }
    
    private static class ScoreUpdateResult {
        private final int total;
        private final int updated;
        private final int newScores;
        
        public ScoreUpdateResult(int total, int updated, int newScores) {
            this.total = total;
            this.updated = updated;
            this.newScores = newScores;
        }
        
        public int getTotal() { return total; }
        public int getUpdated() { return updated; }
        public int getNew() { return newScores; }
    }
}