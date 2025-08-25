package com.errr.score_dp.util;

import lombok.extern.slf4j.Slf4j;

import java.util.regex.Pattern;

@Slf4j
public class TitleNormalizer {
    
    private static final Pattern SPECIAL_CHARS = Pattern.compile("[\\s\\-_\\(\\)\\[\\]\\{\\}†‡~\\|\\\\]+");
    private static final Pattern FULL_WIDTH = Pattern.compile("[\uFF01-\uFF5E]");
    
    public static String normalize(String title) {
        if (title == null || title.trim().isEmpty()) {
            return "";
        }
        
        String normalized = title.trim();
        
        // 전각 문자를 반각으로 변환
        normalized = convertFullWidthToHalfWidth(normalized);
        
        // 특수 문자 제거 및 공백 정리
        normalized = SPECIAL_CHARS.matcher(normalized).replaceAll("");
        
        // 소문자로 변환
        normalized = normalized.toLowerCase();
        
        log.debug("Title normalized: '{}' -> '{}'", title, normalized);
        return normalized;
    }
    
    private static String convertFullWidthToHalfWidth(String input) {
        StringBuilder result = new StringBuilder();
        
        for (char c : input.toCharArray()) {
            if (c >= '\uFF01' && c <= '\uFF5E') {
                // 전각 문자를 반각으로 변환
                result.append((char) (c - 0xFEE0));
            } else {
                result.append(c);
            }
        }
        
        return result.toString();
    }
    
    public static boolean isMatching(String title1, String title2) {
        if (title1 == null || title2 == null) {
            return false;
        }
        
        String normalized1 = normalize(title1);
        String normalized2 = normalize(title2);
        
        boolean matches = normalized1.equals(normalized2);
        
        if (!matches) {
            log.debug("Title mismatch: '{}' vs '{}' (normalized: '{}' vs '{}')", 
                     title1, title2, normalized1, normalized2);
        }
        
        return matches;
    }
}