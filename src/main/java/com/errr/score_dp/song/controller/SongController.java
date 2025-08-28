package com.errr.score_dp.song.controller;

import com.errr.score_dp.song.dto.response.SongsByLevelResponseDto;
import com.errr.score_dp.song.dto.response.SongsWithUserDataResponseDto;
import com.errr.score_dp.song.service.SongService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class SongController {
    
    private final SongService songService;
    
    @GetMapping("/songs/{level}")
    public ResponseEntity<SongsByLevelResponseDto> getSongsByLevel(@PathVariable Integer level) {
        log.info("Received request for songs of level: {}", level);
        
        try {
            SongsByLevelResponseDto response = songService.getSongsByLevel(level);
            
            if (response.isSuccess()) {
                log.info("Successfully retrieved {} songs for level {}", response.getTotalSongs(), level);
                return ResponseEntity.ok(response);
            } else {
                log.warn("Failed to retrieve songs for level {}: {}", level, response.getMessage());
                return ResponseEntity.badRequest().body(response);
            }
            
        } catch (Exception e) {
            log.error("Unexpected error during songs retrieval for level: {}", level, e);
            
            SongsByLevelResponseDto errorResponse = SongsByLevelResponseDto.builder()
                    .success(false)
                    .message("Internal server error: " + e.getMessage())
                    .build();
            
            return ResponseEntity.internalServerError().body(errorResponse);
        }
    }
    
    @GetMapping("/{iidxId}/{level}")
    public ResponseEntity<SongsWithUserDataResponseDto> getSongsByLevelWithUserData(
            @PathVariable String iidxId, 
            @PathVariable Integer level) {
        
        log.info("Received request for songs of level {} with user data for IIDX ID: {}", level, iidxId);
        
        try {
            SongsWithUserDataResponseDto response = songService.getSongsByLevelWithUserData(iidxId, level);
            
            if (response.isSuccess()) {
                log.info("Successfully retrieved {} songs for level {} with user data for IIDX ID: {}", 
                        response.getTotalSongs(), level, iidxId);
                return ResponseEntity.ok(response);
            } else {
                log.warn("Failed to retrieve songs for level {} with user data for IIDX ID {}: {}", 
                        level, iidxId, response.getMessage());
                return ResponseEntity.badRequest().body(response);
            }
            
        } catch (Exception e) {
            log.error("Unexpected error during songs retrieval for level {} and IIDX ID: {}", level, iidxId, e);
            
            SongsWithUserDataResponseDto errorResponse = SongsWithUserDataResponseDto.builder()
                    .success(false)
                    .message("Internal server error: " + e.getMessage())
                    .build();
            
            return ResponseEntity.internalServerError().body(errorResponse);
        }
    }
}