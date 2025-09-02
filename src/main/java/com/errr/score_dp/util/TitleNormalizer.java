package com.errr.score_dp.util;

import lombok.extern.slf4j.Slf4j;

import java.util.regex.Pattern;

@Slf4j
public class TitleNormalizer {
    // 영문자, 숫자, 한글, 일본어(히라가나/가타카나/한자)만 남기고 모든 특수문자 제거
    private static final Pattern SPECIAL_CHARS = Pattern.compile("[^a-zA-Z0-9\\u4e00-\\u9fff\\u3040-\\u309f\\u30a0-\\u30ff\\uac00-\\ud7af]+");

    // 문자 정규화 매핑
    private static final String[][] SPECIAL_CHAR_NORMALIZATIONS = {
        {"Á", "A"}, {"À", "A"}, {"Â", "A"}, {"Ä", "A"}, {"Ã", "A"},
        {"á", "a"}, {"à", "a"}, {"â", "a"}, {"ä", "a"}, {"ã", "a"}, {"ā", "a"},
        {"É", "E"}, {"È", "E"}, {"Ê", "E"}, {"Ë", "E"}, {"Ē", "E"},
        {"é", "e"}, {"è", "e"}, {"ê", "e"}, {"ë", "e"}, {"ē", "e"},
        {"Í", "I"}, {"Ì", "I"}, {"Î", "I"}, {"Ï", "I"}, {"Ī", "I"},
        {"í", "i"}, {"ì", "i"}, {"î", "i"}, {"ï", "i"}, {"ī", "i"},
        {"Ó", "O"}, {"Ò", "O"}, {"Ô", "O"}, {"Ö", "O"}, {"Õ", "O"}, {"Ō", "O"},
        {"ó", "o"}, {"ò", "o"}, {"ô", "o"}, {"ö", "o"}, {"õ", "o"}, {"ō", "o"}, {"ø", "o"},
        {"Ú", "U"}, {"Ù", "U"}, {"Û", "U"}, {"Ü", "U"}, {"Ū", "U"},
        {"ú", "u"}, {"ù", "u"}, {"û", "u"}, {"ü", "u"}, {"ū", "u"},
        {"Ȳ", "Y"}, {"ȳ", "y"}, {"ñ", "n"}, {"ç", "c"},

        // 물결표
        {"～", "~"}, {"〜", "~"},

        // CODE:Ø, ACTØ
        {"Ø", "0"},
        // オルタネイトβ
        {"Β", "B"}, {"β", "b"},
        // ΕΛΠΙΣ
        {"Ε", "E"}, {"ε", "e"}, {"Λ", "L"}, {"λ", "l"}, {"Π", "P"}, {"π", "p"},
        {"Ι", "I"}, {"ι", "i"}, {"Σ", "S"}, {"σ", "s"}, {"ς", "s"},
        // XHRONOXAPSULΞ
        {"Ξ", "E"}, {"ξ", "e"},
        // SµG@R RU$#
        {"Μ", "U"}, {"μ", "u"},
        // NΦ CRIME
        {"Φ", "O"}, {"φ", "o"},
        // Χ-DEN
        {"Χ", "X"}, {"χ", "x"},
        // BLO§OM (...)
        {"§", "SS"},
        // uən
        {"ə", "e"},
        // ÆTHER (...)
        {"Æ", "A"},
        // Ignis†Iræ (...)
        {"æ", "ae"},
        // POLꞰAMAИIA, RINИE, ZEИITH
        {"И", "N"}, {"и", "n"},
        // POLꞰAMAИIA
        {"Ʞ", "K"}, {"ʞ", "k"},
        // smooooch・∀・, THE F∀UST, ∀ (...)
        {"∀", "A"},
        // AO-∞, R∞tAge
        {"∞", "oo"},
        // ≡+≡
        {"≡", "三"}, {"+", "十"},
        // ULTiM∧TE
        {"Ｔ", "T"}, {"ｉ", "i"}, {"Ｍ", "M"}, {"Λ", "A"}, {"∧", "A"}, {"Ｅ", "E"},
        // LOVE WILL・・・
        {"・", "."},

        // VIBRΛ
        {"VIBRΛ", "VIBRA"},
        // 焱影 (홈페이지는 火影)
        {"火影", "焱影"},
        // L'amour et la liberté (홈페이지는 libert?)
        {"libert?", "liberte"}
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
        
        // 특수 문자 정규화
        normalized = normalizeSpecialChars(normalized);
        
        // 특수 문자 제거 및 공백 정리
        normalized = SPECIAL_CHARS.matcher(normalized).replaceAll("");
        
        // 소문자로 변환
        normalized = normalized.toLowerCase();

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
    
    
    public static boolean isMatching(String title1, String title2) {
        if (title1 == null || title2 == null) {
            return false;
        }
        
        String normalized1 = normalize(title1);
        String normalized2 = normalize(title2);

        return normalized1.equals(normalized2);
    }
}