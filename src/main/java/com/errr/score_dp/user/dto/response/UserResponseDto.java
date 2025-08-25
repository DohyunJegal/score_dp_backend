package com.errr.score_dp.user.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserResponseDto {
    
    private boolean success;
    private String message;
    private Long userId;
    private String djName;
    private String iidxId;
    private String dpRank;
    private Integer totalScores;
    private Integer updatedScores;
    private Integer newScores;
}