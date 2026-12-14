package ru.mobbattle.game.mode;

import ru.mobbattle.battle.Difficulty;

public record TypingMetrics(int correctCharacters, int incorrectCharacters, long elapsedMillis) {
    /** Accuracy among characters actually entered (useful for a live counter). */
    public double accuracyPercent() {
        int total = correctCharacters + incorrectCharacters;
        return total == 0 ? 100.0 : correctCharacters * 100.0 / total;
    }

    /**
     * Accuracy against the whole prompt. Missing characters count as not yet correct,
     * so submitting a short prefix cannot receive a perfect accuracy score.
     */
    public double accuracyPercent(int expectedCharacters) {
        int total = Math.max(Math.max(0, expectedCharacters), correctCharacters + incorrectCharacters);
        return total == 0 ? 100.0 : correctCharacters * 100.0 / total;
    }

    public double wordsPerMinute() {
        if (elapsedMillis <= 0) return 0;
        double minutes = elapsedMillis / 60000.0;
        return (correctCharacters / 5.0) / minutes;
    }

    public int coldnessScore(Difficulty difficulty) {
        return coldnessScore(difficulty, correctCharacters + incorrectCharacters);
    }

    /** Accuracy is weighted at 80%, speed at 20%; the target speed scales by difficulty. */
    public int coldnessScore(Difficulty difficulty, int expectedCharacters) {
        if (difficulty == null) throw new IllegalArgumentException("Difficulty is required");
        if (correctCharacters + incorrectCharacters == 0 && expectedCharacters <= 0) return 0;
        double[] targetWpm = {12, 20, 28, 38, 48};
        double speed = Math.min(100.0, wordsPerMinute() * 100.0 / targetWpm[difficulty.level() - 1]);
        double accuracy = accuracyPercent(expectedCharacters);
        return Math.max(0, Math.min(100, (int) Math.round(accuracy * 0.8 + speed * 0.2)));
    }
}
