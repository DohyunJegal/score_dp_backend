package com.errr.score_dp.crawling.controller;

import com.errr.score_dp.crawling.dto.response.CrawlingResponseDto;
import com.errr.score_dp.crawling.service.CrawlingService;
import com.errr.score_dp.song.entity.SongEntity;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class CrawlingController {
    
    private final CrawlingService crawlingService;
    
    @PostMapping("/crawling")
    public ResponseEntity<CrawlingResponseDto> updateSongs() {
        try {
            log.info("Starting song data update from crawling");
            
            List<SongEntity> songs = crawlingService.crawlAndSaveSongs();
            
            CrawlingResponseDto response = CrawlingResponseDto.builder()
                    .success(true)
                    .message("Songs updated successfully")
                    .totalSongs(songs.size())
                    .updatedSongs(songs.size())
                    .build();
            
            log.info("Song data update completed successfully. Total songs: {}", songs.size());
            
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            log.error("Failed to update songs", e);
            
            CrawlingResponseDto response = CrawlingResponseDto.builder()
                    .success(false)
                    .message("Failed to update songs: " + e.getMessage())
                    .totalSongs(0)
                    .updatedSongs(0)
                    .build();
            
            return ResponseEntity.internalServerError().body(response);
        }
    }
}