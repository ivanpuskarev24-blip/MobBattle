package ru.mobbattle.dialogue;

import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Deterministic "does this look like a real Russian word" gate. It rejects keyboard smashes, random
 * characters, repeated fragments and vowel-less strings so that nonsense can never score well.
 * It is a heuristic, not a dictionary: it is tuned to have no false positives on ordinary words.
 */
public final class AnswerQuality {
    private AnswerQuality() {}

    private static final String VOWELS = "аеёиоуыэюяaeiouy";
    private static final Pattern CYRILLIC_ONLY = Pattern.compile("[а-яё]+(?:-[а-яё]+)*");
    private static final String[] KEYBOARD_ROWS = {
            "йцукенгшщзхъ", "фывапролджэ", "ячсмитьбю", "qwertyuiop", "asdfghjkl", "zxcvbnm"};
    private static final Pattern THREE_SAME = Pattern.compile("(.)\\1{2,}");
    private static final Pattern REPEATED_UNIT = Pattern.compile("(..+?)\\1{2,}");
    private static final Pattern CONSONANT_RUN = Pattern.compile("[бвгджзйклмнпрстфхцчшщ]{5,}");
    /** Real Russian words with long consonant clusters; allowed explicitly. */
    private static final List<String> CLUSTER_WORDS = List.of("встр", "взгл", "здравств", "чувств", "контр", "мгнов", "всплес", "дрожь");

    public static boolean looksLikeWord(String raw) {
        if (raw == null) return false;
        String w = raw.toLowerCase(Locale.ROOT).replace('ё', 'е').strip();
        if (w.isEmpty() || w.length() > 24) return false;
        if (w.length() == 1) return "яиавксоуж".indexOf(w.charAt(0)) >= 0;
        if (!CYRILLIC_ONLY.matcher(raw.toLowerCase(Locale.ROOT).strip()).matches()) return false;
        String letters = w.replace("-", "");
        boolean hasVowel = false;
        for (char c : letters.toCharArray()) if (VOWELS.indexOf(c) >= 0) { hasVowel = true; break; }
        if (!hasVowel) return letters.length() <= 3 && List.of("вс", "тс", "ст", "нс", "чт", "мм", "бр", "хм", "тсс", "шш").contains(letters) ;
        if (THREE_SAME.matcher(letters).find()) return false;
        if (letters.length() >= 6 && REPEATED_UNIT.matcher(letters).find()) return false;
        if (isKeyboardSmash(letters)) return false;
        var m = CONSONANT_RUN.matcher(letters);
        while (m.find()) {
            String run = m.group();
            boolean allowed = false;
            for (String known : CLUSTER_WORDS) if (letters.contains(known)) { allowed = true; break; }
            if (!allowed && run.length() >= 5) return false;
        }
        long unique = letters.chars().distinct().count();
        if (letters.length() >= 8 && unique * 3 < letters.length()) return false;
        return true;
    }

    private static boolean isKeyboardSmash(String w) {
        if (w.length() < 4) return false;
        for (String row : KEYBOARD_ROWS) {
            for (int i = 0; i + 4 <= row.length(); i++) {
                String frag = row.substring(i, i + 4);
                if (w.contains(frag)) return true;
                if (w.contains(new StringBuilder(frag).reverse().toString())) return true;
            }
        }
        return false;
    }

    /** Share of tokens that are not word-like, 0..1. */
    public static double badRatio(List<String> tokens) {
        if (tokens == null || tokens.isEmpty()) return 1.0;
        int bad = 0;
        for (String t : tokens) if (!looksLikeWord(t)) bad++;
        return bad / (double) tokens.size();
    }
}
