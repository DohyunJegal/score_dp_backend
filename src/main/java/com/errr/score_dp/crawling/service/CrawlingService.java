package com.errr.score_dp.crawling.service;

import com.errr.score_dp.song.entity.SongEntity;
import com.errr.score_dp.song.entity.SongDifficultyEntity;
import com.errr.score_dp.song.repository.SongEntityRepository;
import com.errr.score_dp.util.TitleNormalizer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
@Service
@RequiredArgsConstructor
public class CrawlingService {

    private final SongEntityRepository songEntityRepository;
    private static final String TARGET_URL = "https://zasa.sakura.ne.jp/dp/run.php";

    private int versionCounter = 1;

    @Transactional
    @CacheEvict(value = {"songsByLevel", "songsWithUserData"}, allEntries = true)
    public List<SongEntity> crawlAndSaveSongs() throws IOException {
        log.info("Starting crawling transaction from: {}", TARGET_URL);

        try {
            Document doc = Jsoup.connect(TARGET_URL).get();
            List<SongEntity> songs = new ArrayList<>();
            versionCounter = 1;

        // 디버깅을 위한 HTML 구조 로깅
        log.info("Total elements found: h1={}, h2={}, h3={}, h4={}, h5={}, h6={}, table={}",
                doc.select("h1").size(),
                doc.select("h2").size(),
                doc.select("h3").size(),
                doc.select("h4").size(),
                doc.select("h5").size(),
                doc.select("h6").size(),
                doc.select("table").size());

        // 가능한 모든 헤더 태그 확인
        Elements allHeaders = doc.select("h1, h2, h3, h4, h5, h6, div, p, span");
        log.info("All potential headers found: {}", allHeaders.size());

        // 첫 몇 개 요소의 텍스트 확인
        for (int i = 0; i < Math.min(20, allHeaders.size()); i++) {
            Element elem = allHeaders.get(i);
            String text = elem.text().trim();
            if (!text.isEmpty() && text.length() < 100) {
                log.info("Element {}: tag={}, class={}, text={}", i, elem.tagName(), elem.className(), text);
            }
        }

        // 모든 테이블을 찾아서 처리
        Elements tables = doc.select("table");
        log.info("Found {} tables", tables.size());

        // 버전별 헤더와 테이블을 매칭해서 처리
        Elements headers = doc.select("h1, h2, h3, h4, h5, h6");
        log.info("Found {} headers", headers.size());

        if (!headers.isEmpty()) {
            // 헤더가 있는 경우: 헤더-테이블 매칭 방식
            for (Element header : headers) {
                String headerText = header.text().trim();
                if (headerText.isEmpty()) continue;

                log.info("Processing header: {}", headerText);

                // 헤더 다음의 테이블 찾기
                Element nextElement = header.nextElementSibling();
                while (nextElement != null) {
                    if (nextElement.tagName().equals("table")) {
                        Integer versionNo = getVersionNumber(headerText);
                        log.info("Mapped '{}' to version number: {}", headerText, versionNo);

                        Elements rows = nextElement.select("tr");
                        int processedRows = 0;

                        for (Element row : rows) {
                            try {
                                String normalizedVersionName = getNormalizedVersionName(headerText);
                                SongEntity song = parseSongFromTableRow(row, versionNo, normalizedVersionName);
                                if (song != null) {
                                    SongEntity savedSong = saveOrUpdateSong(song);
                                    songs.add(savedSong);
                                    processedRows++;
                                    log.debug("Successfully saved song: {}", song.getTitle());
                                }
                            } catch (Exception e) {
                                log.error("Failed to process row in version '{}': {}", headerText, row.text(), e);
                                throw new RuntimeException("Failed to process song data: " + e.getMessage(), e);
                            }
                        }

                        log.info("Processed {} songs from version: {} ({})", processedRows, versionNo, headerText);
                        break;
                    } else if (nextElement.tagName().matches("h[1-6]")) {
                        break; // 다음 헤더를 만나면 중단
                    }
                    nextElement = nextElement.nextElementSibling();
                }
            }
        } else {
            // 헤더가 없는 경우: 테이블 내의 th 태그에서 버전 정보 찾기
            log.info("No headers found, looking for version info in table headers");
            for (Element table : tables) {
                log.info("Processing table with {} rows", table.select("tr").size());

                Elements rows = table.select("tr");
                String currentVersionName = null;
                Integer currentVersionNo = 1;
                int processedRows = 0;

                for (Element row : rows) {
                    // th가 포함된 행에서 버전 정보 확인
                    Elements thElements = row.select("th[colspan]");
                    if (!thElements.isEmpty()) {
                        Element th = thElements.first();
                        String thText = th.text().trim();
                        if (!thText.isEmpty()) {
                            currentVersionName = thText;
                            currentVersionNo = getVersionNumber(thText);
                            log.info("Found version header: '{}' -> version {}", thText, currentVersionNo);
                        }
                        continue; // 헤더 행은 스킵
                    }

                    // 일반 데이터 행 처리
                    if (currentVersionName != null) {
                        try {
                            String normalizedVersionName = getNormalizedVersionName(currentVersionName);
                            SongEntity song = parseSongFromTableRow(row, currentVersionNo, normalizedVersionName);
                            if (song != null) {
                                SongEntity savedSong = saveOrUpdateSong(song);
                                songs.add(savedSong);
                                processedRows++;
                                log.debug("Successfully saved song: {}", song.getTitle());
                            }
                        } catch (Exception e) {
                            log.error("Failed to process row in version '{}': {}", currentVersionName, row.text(), e);
                            throw new RuntimeException("Failed to process song data: " + e.getMessage(), e);
                        }
                    }
                }

                log.info("Processed {} songs total", processedRows);
            }
        }

            log.info("Crawling transaction completed successfully. Processed {} songs", songs.size());
            return songs;

        } catch (IOException e) {
            log.error("Failed to crawl data from URL: {}", TARGET_URL, e);
            throw e; // IOException 재발생으로 트랜잭션 롤백
        } catch (Exception e) {
            log.error("Unexpected error during crawling transaction", e);
            throw new RuntimeException("Crawling failed: " + e.getMessage(), e); // RuntimeException으로 트랜잭션 롤백
        }
    }

    private SongEntity parseSongFromTableRow(Element row, Integer versionNo, String versionName) {
        try {
            Elements cells = row.select("td");
            log.debug("Row has {} cells: {}", cells.size(), row.html());

            if (cells.size() < 2) return null; // 최소 2개 열 필요

            // 곡 제목은 보통 마지막 열에 있음
            String title = cells.last().text().trim();
            if (title.isEmpty() || title.equals("-")) {
                log.debug("Skipping row with empty/dash title: {}", title);
                return null;
            }

            log.debug("Processing song: {}", title);

            // RDBMS: SongEntity 생성
            SongEntity songEntity = SongEntity.builder()
                    .title(title)
                    .versionNo(versionNo)
                    .versionName(versionName)
                    .build();

            // 각 셀에서 난이도 정보 추출하여 SongDifficultyEntity 생성
            for (int i = 0; i < cells.size() - 1; i++) { // 마지막 열은 제목이므로 제외
                Element cell = cells.get(i);
                log.debug("Processing cell {}: {}", i, cell.html());

                SongDifficultyEntity difficulty = extractDifficultyFromCell(cell, songEntity);

                if (difficulty != null) {
                    songEntity.getDifficulties().add(difficulty);
                    log.debug("Added difficulty {}: ☆{} ({})", 
                            difficulty.getDifficulty().name(), 
                            difficulty.getLevel(), 
                            difficulty.getPerceivedLevel());
                }
            }

            if (songEntity.getDifficulties().isEmpty()) {
                log.debug("No difficulties found for song: {}", title);
                return null;
            }

            log.info("Successfully parsed song: {} with {} difficulties", title, songEntity.getDifficulties().size());

            return songEntity;

        } catch (Exception e) {
            log.warn("Failed to parse song from table row: {}", row.text(), e);
            return null;
        }
    }

    private SongDifficultyEntity extractDifficultyFromCell(Element cell, SongEntity songEntity) {
        try {
            String cellText = cell.text().trim();
            if (cellText.isEmpty() || cellText.equals("-")) return null;

            // span 태그에서 class 정보와 텍스트 추출
            Elements spans = cell.select("span");
            for (Element span : spans) {
                String spanText = span.text().trim();
                String spanClass = span.className();

                // ☆6 (5.9) 형태의 텍스트에서 데이터 추출
                Pattern pattern = Pattern.compile("☆(\\d+)\\s*\\((\\d+(?:\\.\\d+)?)\\)");
                Matcher matcher = pattern.matcher(spanText);

                if (matcher.find()) {
                    Integer level = Integer.parseInt(matcher.group(1));
                    Double perceivedLevel = Double.parseDouble(matcher.group(2));

                    // span 클래스를 기반으로 난이도 타입 결정
                    SongDifficultyEntity.Difficulty difficultyType = getRdbmsDifficultyFromClass(spanClass);
                    
                    if (difficultyType != null) {
                        return SongDifficultyEntity.builder()
                                .song(songEntity)
                                .difficulty(difficultyType)
                                .level(level)
                                .perceivedLevel(java.math.BigDecimal.valueOf(perceivedLevel))
                                .build();
                    }
                }
            }

            return null;

        } catch (Exception e) {
            log.warn("Failed to extract difficulty from cell: {}", cell.text(), e);
            return null;
        }
    }

    private SongDifficultyEntity.Difficulty getRdbmsDifficultyFromClass(String spanClass) {
        // span 클래스를 기반으로 난이도 타입 결정
        return switch (spanClass.toUpperCase()) {
            case "H" -> SongDifficultyEntity.Difficulty.HYPER;
            case "A" -> SongDifficultyEntity.Difficulty.ANOTHER;
            case "L" -> SongDifficultyEntity.Difficulty.LEGGENDARIA;
            default -> null; // 알 수 없는 클래스는 null 반환
        };
    }

    private String getNormalizedVersionName(String headerText) {
        String normalized = headerText.toLowerCase().trim();
        if (normalized.contains("1st") || normalized.contains("1st style") || normalized.contains("substream")) {
            return "1st&substream";
        }
        return headerText;
    }

    private Integer getVersionNumber(String headerText) {
        // 버전명을 버전 번호로 매핑
        String normalized = headerText.toLowerCase().trim();

        if (normalized.contains("1st") || normalized.contains("1st style")) return 1;
        if (normalized.contains("substream")) return 1;
        if (normalized.contains("2nd") || normalized.contains("2nd style")) return 2;
        if (normalized.contains("3rd") || normalized.contains("3rd style")) return 3;
        if (normalized.contains("4th") || normalized.contains("4th style")) return 4;
        if (normalized.contains("5th") || normalized.contains("5th style")) return 5;
        if (normalized.contains("6th") || normalized.contains("6th style")) return 6;
        if (normalized.contains("7th") || normalized.contains("7th style")) return 7;
        if (normalized.contains("8th") || normalized.contains("8th style")) return 8;
        if (normalized.contains("9th") || normalized.contains("9th style")) return 9;
        if (normalized.contains("10th") || normalized.contains("10th style")) return 10;
        if (normalized.contains("red") || normalized.contains("iidx red")) return 11;
        if (normalized.contains("happy sky")) return 12;
        if (normalized.contains("distorted")) return 13;
        if (normalized.contains("gold")) return 14;
        if (normalized.contains("dj troopers")) return 15;
        if (normalized.contains("empress")) return 16;
        if (normalized.contains("sirius")) return 17;
        if (normalized.contains("resort anthem")) return 18;
        if (normalized.contains("lincle")) return 19;
        if (normalized.contains("tricoro")) return 20;
        if (normalized.contains("spada")) return 21;
        if (normalized.contains("pendual")) return 22;
        if (normalized.contains("copula")) return 23;
        if (normalized.contains("sinobuz")) return 24;
        if (normalized.contains("cannon ballers")) return 25;
        if (normalized.contains("rootage")) return 26;
        if (normalized.contains("heroic verse")) return 27;
        if (normalized.contains("bistrover")) return 28;
        if (normalized.contains("casthour")) return 29;
        if (normalized.contains("resident")) return 30;
        if (normalized.contains("epolis")) return 31;
        if (normalized.contains("pinky crush")) return 32;

        // 숫자가 포함된 경우 추출 시도
        Pattern pattern = Pattern.compile("(\\d+)");
        Matcher matcher = pattern.matcher(normalized);
        if (matcher.find()) {
            return Integer.parseInt(matcher.group(1));
        }

        // 매핑되지 않는 경우 기본값
        log.warn("Could not map version header '{}' to version number", headerText);
        return versionCounter++;
    }

    private SongDifficultyEntity.Difficulty getDifficultyTypeByIndex(int index) {
        // 테이블 열 순서에 따라 난이도 타입 결정 (fallback)
        return switch (index) {
            case 0 -> SongDifficultyEntity.Difficulty.HYPER;
            case 1 -> SongDifficultyEntity.Difficulty.ANOTHER;
            case 2 -> SongDifficultyEntity.Difficulty.LEGGENDARIA;
            default -> null;
        };
    }

    private SongEntity saveOrUpdateSong(SongEntity song) {
        // 먼저 정확한 제목으로 검색
        Optional<SongEntity> exactMatch = songEntityRepository.findByTitleAndVersionNo(
                song.getTitle(), song.getVersionNo());

        if (exactMatch.isPresent()) {
            return updateExistingSong(exactMatch.get(), song);
        }
        
        // 정확한 제목이 없으면 같은 버전의 곡들 중에서 정규화된 제목으로 검색
        List<SongEntity> songsInVersion = songEntityRepository.findByVersionNo(song.getVersionNo());
        
        for (SongEntity existingSong : songsInVersion) {
            if (TitleNormalizer.isMatching(song.getTitle(), existingSong.getTitle())) {
                return updateExistingSong(existingSong, song);
            }
        }
        
        // 매칭되는 곡이 없으면 새로운 Song 생성
        log.info("Created new song from crawling: '{}' (Version: {})", song.getTitle(), song.getVersionNo());
        return songEntityRepository.save(song);
    }
    
    private SongEntity updateExistingSong(SongEntity existing, SongEntity newSong) {
        existing.setVersionNo(newSong.getVersionNo());
        existing.setVersionName(newSong.getVersionName());
        
        // 기존 난이도들을 개별적으로 업데이트하거나 추가
        for (SongDifficultyEntity newDifficulty : newSong.getDifficulties()) {
            // 기존에 같은 난이도가 있는지 확인
            SongDifficultyEntity existingDifficulty = existing.getDifficulties().stream()
                .filter(d -> d.getDifficulty() == newDifficulty.getDifficulty())
                .findFirst()
                .orElse(null);
            
            if (existingDifficulty != null) {
                // 기존 난이도 업데이트
                existingDifficulty.setLevel(newDifficulty.getLevel());
                existingDifficulty.setPerceivedLevel(newDifficulty.getPerceivedLevel());
            } else {
                // 새로운 난이도 추가
                newDifficulty.setSong(existing);
                existing.getDifficulties().add(newDifficulty);
            }
        }
        
        return songEntityRepository.save(existing);
    }
}