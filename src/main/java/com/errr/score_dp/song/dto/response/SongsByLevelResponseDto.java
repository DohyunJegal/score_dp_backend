package com.errr.score_dp.song.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.List;

@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SongsByLevelResponseDto {
    
    private boolean success;
    private String message;
    private Integer level;
    private List<SongInfo> songs;
    private Integer totalSongs;
    
    @Getter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class SongInfo {
        private String title;
        private Integer versionNo;
        private String versionName;
        private Integer level;
        private Double perceivedLevel;
        private String difficulty;
    }
}