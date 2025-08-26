package com.errr.score_dp.user.service;

import com.errr.score_dp.song.entity.SongEntity;
import com.errr.score_dp.song.repository.SongEntityRepository;
import com.errr.score_dp.user.dto.request.UserCrawledDataRequestDto;
import com.errr.score_dp.user.dto.response.UserResponseDto;
import com.errr.score_dp.user.entity.UserEntity;
import com.errr.score_dp.user.entity.UserScoreEntity;
import com.errr.score_dp.user.repository.UserEntityRepository;
import com.errr.score_dp.user.repository.UserScoreEntityRepository;
import com.errr.score_dp.util.TitleNormalizer;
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

            // DJ Name 변경 시 갱신
            String newDjName = requestDto.getUserInfo().getDjName();
            if (newDjName != null && !newDjName.equals(user.getDjName()))
                user.setDjName(newDjName);

            // DP 단위가 높아지면 갱신
            String newDpRank = requestDto.getUserInfo().getDpRank();
            if (newDpRank != null && isDpRankHigher(newDpRank, user.getDpRank())) {
                user.setDpRank(newDpRank);
            }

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
            // NO PLAY이면서 score가 0인 곡은 저장하지 않음
            if ((songDto.getScore() == null || songDto.getScore() <= 0) && 
                "NO PLAY".equalsIgnoreCase(songDto.getClearLamp())) {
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
            // NO PLAY이면서 score가 0인 곡은 처리하지 않음
            if ((songDto.getScore() == null || songDto.getScore() <= 0) && 
                "NO PLAY".equalsIgnoreCase(songDto.getClearLamp())) {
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
                    // 기존 스코어와 비교하여 선택적 업데이트
                    UserScoreEntity existingScoreEntity = existingScore.get();

                    Integer newScore = songDto.getScore();
                    UserScoreEntity.DjLevel newDjLevel = parseDjLevel(songDto.getDjLevel());
                    UserScoreEntity.ClearLamp newClearLamp = parseClearLamp(songDto.getClearLamp());
                    Integer newPGreat = songDto.getPGreat();
                    
                    boolean needsUpdate = false;
                    
                    // 점수가 더 높아졌을 때만 점수, 랭크, PGreat 업데이트
                    if (newScore > existingScoreEntity.getScore()) {
                        existingScoreEntity.setScore(newScore);
                        existingScoreEntity.setDjLevel(newDjLevel);
                        existingScoreEntity.setPGreat(newPGreat);
                        needsUpdate = true;
                    }
                    
                    // 클리어 램프가 더 높아졌을 때만 업데이트
                    if (newClearLamp.ordinal() > existingScoreEntity.getClearLamp().ordinal()) {
                        existingScoreEntity.setClearLamp(newClearLamp);
                        needsUpdate = true;
                    }
                    
                    if (needsUpdate) {
                        userScoreEntityRepository.save(existingScoreEntity);
                        updatedCount++;
                    }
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
        // 먼저 정확한 제목으로 검색
        Optional<SongEntity> exactMatch = songEntityRepository
                .findByTitleAndVersionNo(songDto.getTitle(), songDto.getVersionNo());
        
        if (exactMatch.isPresent()) {
            return exactMatch.get();
        }
        
        // 정확한 매치가 없으면 같은 버전의 곡들 중에서 정규화된 제목으로 검색
        List<SongEntity> songsInVersion = songEntityRepository.findByVersionNo(songDto.getVersionNo());
        
        for (SongEntity existingSong : songsInVersion) {
            if (TitleNormalizer.isMatching(songDto.getTitle(), existingSong.getTitle())) {
                log.info("Found matching song with normalized title: '{}' -> '{}'", 
                        songDto.getTitle(), existingSong.getTitle());
                return existingSong;
            }
        }
        
        // 매칭되는 곡이 없으면 새로운 Song 생성
        SongEntity newSong = SongEntity.builder()
                .title(songDto.getTitle())
                .versionNo(songDto.getVersionNo())
                .versionName(songDto.getVersionName())
                .build();
        
        log.info("Created new song: '{}' (Version: {})", songDto.getTitle(), songDto.getVersionNo());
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
    
    // 단위 비교
    private boolean isDpRankHigher(String newRank, String currentRank) {
        int newRankValue = getDpRankValue(newRank);
        int currentRankValue = getDpRankValue(currentRank);
        
        return newRankValue > currentRankValue;
    }
    
    // 단위 -> 숫자 변환
    private int getDpRankValue(String rank) {
        String normalizedRank = rank.trim();
        
        // 개전
        if (normalizedRank.contains("皆伝")) {
            return 1000;
        }
        // 중전
        if (normalizedRank.contains("中伝")) {
            return 900;
        }
        // 단
        if (normalizedRank.contains("段")) {
            if (normalizedRank.contains("十")) return 810;
            if (normalizedRank.contains("九")) return 809;
            if (normalizedRank.contains("八")) return 808;
            if (normalizedRank.contains("七")) return 807;
            if (normalizedRank.contains("六")) return 806;
            if (normalizedRank.contains("五")) return 805;
            if (normalizedRank.contains("四")) return 804;
            if (normalizedRank.contains("三")) return 803;
            if (normalizedRank.contains("二")) return 802;
            if (normalizedRank.contains("初")) return 801;
        }
        // 급
        if (normalizedRank.contains("級")) {
            if (normalizedRank.contains("一")) return 107;
            if (normalizedRank.contains("二")) return 106;
            if (normalizedRank.contains("三")) return 105;
            if (normalizedRank.contains("四")) return 104;
            if (normalizedRank.contains("五")) return 103;
            if (normalizedRank.contains("六")) return 102;
            if (normalizedRank.contains("七")) return 101;
        }

        // 예외
        return 0;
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