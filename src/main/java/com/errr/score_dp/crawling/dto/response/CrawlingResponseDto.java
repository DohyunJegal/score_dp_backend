package com.errr.score_dp.crawling.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CrawlingResponseDto {
    private boolean success;
    private String message;
    private int totalSongs;
    private int updatedSongs;
}