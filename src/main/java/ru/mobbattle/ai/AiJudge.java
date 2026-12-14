package ru.mobbattle.ai;

import ru.mobbattle.battle.*;
import ru.mobbattle.game.mode.*;

import java.util.concurrent.CompletableFuture;

/** Provider-neutral contract. Implementations must keep credentials on the server. */
public interface AiJudge {
    CompletableFuture<SentenceEvaluation> evaluateSentence(SentenceTask task, String playerAnswer, AgeCategory category);
    CompletableFuture<String> generateMobSentence(BattleMode mode, Difficulty difficulty, AgeCategory category);

    record RapEvaluation(int coldness, String verdict, String strengths, String errors) {
        public RapEvaluation {
            coldness = Math.max(0, Math.min(100, coldness));
            verdict = exactlyThreeWords(verdict);
            strengths = strengths == null ? "" : strengths;
            errors = errors == null ? "" : errors;
        }
    }

    public static String exactlyThreeWords(String value) {
        String safe = value == null ? "" : value.replaceAll("[\\p{Cntrl}]", " ").trim();
        if (safe.isBlank()) return "Оценка без вердикта";
        String[] words = safe.split("\\s+");
        if (words.length >= 3) return String.join(" ", java.util.Arrays.copyOf(words, 3));
        if (words.length == 1) return completeSingleWordVerdict(words[0]);
        return safe + " отлично";
    }

    /**
     * Adds a grammatically safe three-word verdict for the short labels used by the local judges.
     * Unknown one-word model output uses a neutral subject so that number/gender agreement cannot
     * become incorrect (for example, "Рифмы звучит").
     */
    private static String completeSingleWordVerdict(String word) {
        String normalized = word.toLowerCase(java.util.Locale.ROOT);
        return switch (normalized) {
            case "слова" -> "Слова звучат мощно";
            case "рифмы" -> "Рифмы звучат мощно";
            case "строки" -> "Строки звучат мощно";
            case "ритм" -> "Ритм звучит мощно";
            case "фраза" -> "Фраза звучит мощно";
            case "стих" -> "Стих звучит мощно";
            default -> "Это звучит мощно";
        };
    }
}
