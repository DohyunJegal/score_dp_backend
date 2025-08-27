package com.errr.score_dp.util;

import lombok.extern.slf4j.Slf4j;

import java.util.regex.Pattern;

@Slf4j
public class TitleNormalizer {
    // 영문자, 숫자, 한글, 일본어(히라가나/가타카나/한자)만 남기고 모든 특수문자 제거
    private static final Pattern SPECIAL_CHARS = Pattern.compile("[^a-zA-Z0-9\\u4e00-\\u9fff\\u3040-\\u309f\\u30a0-\\u30ff\\uac00-\\ud7af]+");
    private static final Pattern FULL_WIDTH = Pattern.compile("[\uFF01-\uFF5E]");

    // 그리스 문자 -> 라틴 문자 매핑
    private static final String[][] GREEK_TO_LATIN = {
        {"Α", "A"}, {"α", "a"}, {"Β", "B"}, {"β", "b"}, {"Γ", "G"}, {"γ", "g"},
        {"Δ", "D"}, {"δ", "d"}, {"Ε", "E"}, {"ε", "e"}, {"Ζ", "Z"}, {"ζ", "z"},
        {"Η", "H"}, {"η", "h"}, {"Θ", "TH"}, {"θ", "th"}, {"Ι", "I"}, {"ι", "i"},
        {"Κ", "K"}, {"κ", "k"}, {"Λ", "L"}, {"λ", "l"}, {"Μ", "M"}, {"μ", "m"},
        {"Ν", "N"}, {"ν", "n"}, {"Ξ", "X"}, {"ξ", "x"}, {"Ο", "O"}, {"ο", "o"},
        {"Π", "P"}, {"π", "p"}, {"Ρ", "R"}, {"ρ", "r"}, {"Σ", "S"}, {"σ", "s"}, {"ς", "s"},
        {"Τ", "T"}, {"τ", "t"}, {"Υ", "Y"}, {"υ", "y"}, {"Φ", "F"}, {"φ", "f"},
        {"Χ", "X"}, {"χ", "x"}, {"Ψ", "PS"}, {"ψ", "ps"}, {"Ω", "O"}, {"ω", "o"},
        {"Λ", "L"}, {"λ", "l"}
    };
    
    // 특수 문자 정규화 매핑 (유니코드 특수문자들)
    private static final String[][] SPECIAL_CHAR_NORMALIZATIONS = {
        // 라틴 확장 문자
        {"Ø", "0"}, {"ø", "o"}, {"§", "SS"}, {"ə", "e"}, {"ə̃", "en"},
        {"Æ", "AE"}, {"æ", "ae"},
        // 매크론 문자
        {"Ā", "A"}, {"ā", "a"}, {"Ē", "E"}, {"ē", "e"}, {"Ī", "I"}, {"ī", "i"},
        {"Ō", "O"}, {"ō", "o"}, {"Ū", "U"}, {"ū", "u"}, {"Ȳ", "Y"}, {"ȳ", "y"},
        // 액센트 문자
        {"É", "E"}, {"È", "E"}, {"Ê", "E"}, {"Ë", "E"},
        {"é", "e"}, {"è", "e"}, {"ê", "e"}, {"ë", "e"},
        {"Á", "A"}, {"À", "A"}, {"Â", "A"}, {"Ä", "A"}, {"Ã", "A"},
        {"á", "a"}, {"à", "a"}, {"â", "a"}, {"ä", "a"}, {"ã", "a"},
        {"Í", "I"}, {"Ì", "I"}, {"Î", "I"}, {"Ï", "I"},
        {"í", "i"}, {"ì", "i"}, {"î", "i"}, {"ï", "i"},
        {"Ó", "O"}, {"Ò", "O"}, {"Ô", "O"}, {"Ö", "O"}, {"Õ", "O"},
        {"ó", "o"}, {"ò", "o"}, {"ô", "o"}, {"ö", "o"}, {"õ", "o"},
        {"Ú", "U"}, {"Ù", "U"}, {"Û", "U"}, {"Ü", "U"},
        {"ú", "u"}, {"ù", "u"}, {"û", "u"}, {"ü", "u"},
        {"ñ", "n"}, {"ç", "c"}, {"ß", "ss"},
        // 키릴 문자
        {"И", "I"}, {"и", "i"}, {"Н", "H"}, {"н", "h"}, {"Р", "P"}, {"р", "p"},
        {"А", "A"}, {"а", "a"}, {"М", "M"}, {"м", "m"}, {"Л", "L"}, {"л", "l"},
        // 뒤집힌/특수 라틴 문자
        {"Ʞ", "K"}, {"ʞ", "k"},
        // 수학 기호
        {"∀", "forall"}, {"∃", "exists"}, {"∄", "notexists"}, {"∞", "infinity"},
        {"≡", "equiv"}, {"≠", "notequal"}, {"≤", "lessequal"}, {"≥", "greaterequal"},
        {"∈", "in"}, {"∉", "notin"}, {"⊂", "subset"}, {"⊃", "superset"},
        {"∩", "intersect"}, {"∪", "union"}, {"∅", "emptyset"},
        // 물결표 변형들
        {"～", ""}, {"〜", ""}, {"∼", ""}
    };
    
    // 가타카나 반각 -> 전각 매핑
    private static final String[][] KATAKANA_HALF_TO_FULL = {
        {"ｱ", "ア"}, {"ｲ", "イ"}, {"ｳ", "ウ"}, {"ｴ", "エ"}, {"ｵ", "オ"},
        {"ｶ", "カ"}, {"ｷ", "キ"}, {"ｸ", "ク"}, {"ｹ", "ケ"}, {"ｺ", "コ"},
        {"ｻ", "サ"}, {"ｼ", "シ"}, {"ｽ", "ス"}, {"ｾ", "セ"}, {"ｿ", "ソ"},
        {"ﾀ", "タ"}, {"ﾁ", "チ"}, {"ﾂ", "ツ"}, {"ﾃ", "テ"}, {"ﾄ", "ト"},
        {"ﾅ", "ナ"}, {"ﾆ", "ニ"}, {"ﾇ", "ヌ"}, {"ﾈ", "ネ"}, {"ﾉ", "ノ"},
        {"ﾊ", "ハ"}, {"ﾋ", "ヒ"}, {"ﾌ", "フ"}, {"ﾍ", "ヘ"}, {"ﾎ", "ホ"},
        {"ﾏ", "マ"}, {"ﾐ", "ミ"}, {"ﾑ", "ム"}, {"ﾒ", "メ"}, {"ﾓ", "モ"},
        {"ﾔ", "ヤ"}, {"ﾕ", "ユ"}, {"ﾖ", "ヨ"},
        {"ﾗ", "ラ"}, {"ﾘ", "リ"}, {"ﾙ", "ル"}, {"ﾚ", "レ"}, {"ﾛ", "ロ"},
        {"ﾜ", "ワ"}, {"ｦ", "ヲ"}, {"ﾝ", "ン"},
        {"ｯ", "ッ"}, {"ｬ", "ャ"}, {"ｭ", "ュ"}, {"ｮ", "ョ"},
        // 탁음 반각 가타카나
        {"ｶﾞ", "ガ"}, {"ｷﾞ", "ギ"}, {"ｸﾞ", "グ"}, {"ｹﾞ", "ゲ"}, {"ｺﾞ", "ゴ"},
        {"ｻﾞ", "ザ"}, {"ｼﾞ", "ジ"}, {"ｽﾞ", "ズ"}, {"ｾﾞ", "ゼ"}, {"ｿﾞ", "ゾ"},
        {"ﾀﾞ", "ダ"}, {"ﾁﾞ", "ヂ"}, {"ﾂﾞ", "ヅ"}, {"ﾃﾞ", "デ"}, {"ﾄﾞ", "ド"},
        {"ﾊﾞ", "バ"}, {"ﾋﾞ", "ビ"}, {"ﾌﾞ", "ブ"}, {"ﾍﾞ", "ベ"}, {"ﾎﾞ", "ボ"},
        {"ﾊﾟ", "パ"}, {"ﾋﾟ", "ピ"}, {"ﾌﾟ", "プ"}, {"ﾍﾟ", "ペ"}, {"ﾎﾟ", "ポ"}
    };
    
    public static String normalize(String title) {
        if (title == null || title.trim().isEmpty()) {
            return "";
        }
        
        String normalized = title.trim();
        
        // 전각 문자를 반각으로 변환
        normalized = convertFullWidthToHalfWidth(normalized);
        
        // 가타카나 반각을 전각으로 변환
        normalized = convertKatakanaHalfToFull(normalized);
        
        // 일부 특수 문자 정규화
        normalized = normalizeSpecialChars(normalized);
        
        // 그리스 문자를 라틴 문자로 변환
        normalized = convertGreekToLatin(normalized);
        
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
    
    private static String convertKatakanaHalfToFull(String input) {
        String result = input;
        
        for (String[] mapping : KATAKANA_HALF_TO_FULL) {
            result = result.replace(mapping[0], mapping[1]);
        }
        
        return result;
    }
    
    private static String normalizeSpecialChars(String input) {
        String result = input;
        
        for (String[] mapping : SPECIAL_CHAR_NORMALIZATIONS) {
            result = result.replace(mapping[0], mapping[1]);
        }
        
        return result;
    }
    
    private static String convertGreekToLatin(String input) {
        String result = input;
        
        for (String[] mapping : GREEK_TO_LATIN) {
            result = result.replace(mapping[0], mapping[1]);
        }
        
        return result;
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