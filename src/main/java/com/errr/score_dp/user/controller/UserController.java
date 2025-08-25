package com.errr.score_dp.user.controller;

import com.errr.score_dp.user.dto.request.UserCrawledDataRequestDto;
import com.errr.score_dp.user.dto.response.UserResponseDto;
import com.errr.score_dp.user.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping("/users")
    public ResponseEntity<?> getAllUsers() {
        try {
            return ResponseEntity.ok(userService.getAllUsers());
        } catch (Exception e) {
            log.error("Unexpected error during get all users", e);
            return ResponseEntity.internalServerError().body("Internal server error: " + e.getMessage());
        }
    }

    @PostMapping("/register/{iidxId}")
    public ResponseEntity<UserResponseDto> registerUser(
            @PathVariable String iidxId,
            @RequestBody UserCrawledDataRequestDto requestDto) {

        log.info("Received registration request for IIDX ID: {}", iidxId);
        log.info("Request data - DJ Name: {}, Songs count: {}, Versions processed: {}/{}",
                requestDto.getUserInfo().getDjName(),
                requestDto.getSongs().size(),
                requestDto.getProcessedVersions(),
                requestDto.getTotalVersions());

        // IIDX ID 검증
        if (!iidxId.equals(requestDto.getUserInfo().getIidxId())) {
            UserResponseDto errorResponse = UserResponseDto.builder()
                    .success(false)
                    .message("Path IIDX ID does not match request data IIDX ID")
                    .build();
            return ResponseEntity.badRequest().body(errorResponse);
        }

        try {
            UserResponseDto response = userService.registerUser(iidxId, requestDto);

            if (response.isSuccess()) {
                log.info("Successfully registered user: {} with {} scores",
                        response.getDjName(), response.getTotalScores());
                return ResponseEntity.ok(response);
            } else {
                log.warn("Failed to register user: {}", response.getMessage());
                return ResponseEntity.badRequest().body(response);
            }

        } catch (Exception e) {
            log.error("Unexpected error during user registration for IIDX ID: {}", iidxId, e);

            UserResponseDto errorResponse = UserResponseDto.builder()
                    .success(false)
                    .message("Internal server error: " + e.getMessage())
                    .build();

            return ResponseEntity.internalServerError().body(errorResponse);
        }
    }

    @PostMapping("/update/{iidxId}")
    public ResponseEntity<UserResponseDto> updateUser(
            @PathVariable String iidxId,
            @RequestBody UserCrawledDataRequestDto requestDto) {

        log.info("Received update request for IIDX ID: {}", iidxId);
        log.info("Request data - DJ Name: {}, Songs count: {}, Versions processed: {}/{}",
                requestDto.getUserInfo().getDjName(),
                requestDto.getSongs().size(),
                requestDto.getProcessedVersions(),
                requestDto.getTotalVersions());

        // IIDX ID 검증
        if (!iidxId.equals(requestDto.getUserInfo().getIidxId())) {
            UserResponseDto errorResponse = UserResponseDto.builder()
                    .success(false)
                    .message("Path IIDX ID does not match request data IIDX ID")
                    .build();
            return ResponseEntity.badRequest().body(errorResponse);
        }

        try {
            UserResponseDto response = userService.updateUserData(iidxId, requestDto);

            if (response.isSuccess()) {
                log.info("Successfully updated user: {} - {} total, {} updated, {} new scores",
                        response.getDjName(),
                        response.getTotalScores(),
                        response.getUpdatedScores(),
                        response.getNewScores());
                return ResponseEntity.ok(response);
            } else {
                log.warn("Failed to update user: {}", response.getMessage());
                return ResponseEntity.badRequest().body(response);
            }

        } catch (Exception e) {
            log.error("Unexpected error during user update for IIDX ID: {}", iidxId, e);

            UserResponseDto errorResponse = UserResponseDto.builder()
                    .success(false)
                    .message("Internal server error: " + e.getMessage())
                    .build();

            return ResponseEntity.internalServerError().body(errorResponse);
        }
    }
}
