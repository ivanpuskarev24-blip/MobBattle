package ru.mobbattle.battle;

/** Shared result comparison for the sentence, typing, and rap modes. */
public final class BattleScoring {
    public enum Winner { PLAYER, MOB, DRAW }
    public record Result(int playerScore, int mobScore, Winner winner) {}

    private BattleScoring() {}

    public static Result compare(int playerScore, int mobScore) {
        int player = clamp(playerScore);
        int mob = clamp(mobScore);
        Winner winner = player > mob ? Winner.PLAYER : player < mob ? Winner.MOB : Winner.DRAW;
        return new Result(player, mob, winner);
    }

    public static int clamp(int score) { return Math.max(0, Math.min(100, score)); }

    /** Average of equally weighted rows/players, rounded to the nearest whole score. */
    public static int averageScore(java.util.Collection<Integer> scores) {
        if (scores == null || scores.isEmpty()) return 0;
        long total = 0L;
        int count = 0;
        for (Integer score : scores) {
            if (score == null) continue;
            total += clamp(score);
            count++;
        }
        return count == 0 ? 0 : clamp((int) Math.round((double) total / count));
    }

    /** Converts normalized 0..100 quality into the project's -60..+30 thermometer. */
    public static int toThermometer(int score) {
        return -60 + (int) Math.round(clamp(score) * 0.9);
    }

    /** Average of per-row thermometer values, bounded to the actual thermometer scale. */
    public static int averageThermometer(java.util.Collection<Integer> values) {
        if (values == null || values.isEmpty()) return 0;
        long total = 0L;
        int count = 0;
        for (Integer value : values) {
            if (value == null) continue;
            total += Math.max(-60, Math.min(30, value));
            count++;
        }
        return count == 0 ? 0 : Math.max(-60, Math.min(30, (int) Math.round((double) total / count)));
    }
}
