package com.errr.score_dp.user.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserCrawledDataRequestDto {
    
    private UserInfoDto userInfo;
    private List<SongScoreDto> songs;
    private String extractedAt;
    private Integer totalVersions;
    private Integer processedVersions;
    private List<String> errors;
    
    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class UserInfoDto {
        private String djName;
        private String iidxId;
        private String dpRank;
    }
    
    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class SongScoreDto {
        private String title;
        private Integer versionNo;
        private String versionName;
        private String difficulty;
        private Integer score;
        private String djLevel;
        private String clearLamp;
        @JsonProperty("pGreat")
        private Integer pGreat;
    }
}