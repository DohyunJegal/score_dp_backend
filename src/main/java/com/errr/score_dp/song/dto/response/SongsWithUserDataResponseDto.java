package com.errr.score_dp.song.dto.response;

import com.errr.score_dp.user.entity.UserScoreEntity;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.List;

@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SongsWithUserDataResponseDto {
    
    private boolean success;
    private String message;
    private String iidxId;
    private String djName;
    private Integer level;
    private List<SongWithUserInfo> songs;
    private Integer totalSongs;
    
    @Getter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class SongWithUserInfo {
        private String title;
        private Integer versionNo;
        private String versionName;
        private Integer level;
        private Double perceivedLevel;
        private String difficulty;
        private UserClearInfo userClearInfo;
    }
    
    @Getter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class UserClearInfo {
        private boolean hasPlayed;
        private Integer score;
        private UserScoreEntity.DjLevel djLevel;
        private UserScoreEntity.ClearLamp clearLamp;
        private Integer pGreat;
    }
}