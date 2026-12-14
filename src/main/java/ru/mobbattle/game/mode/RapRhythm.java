package ru.mobbattle.game.mode;

import ru.mobbattle.battle.Difficulty;

/** Deterministic 4/4 delivery timing shared by the client HUD and rap composer. */
public final class RapRhythm {
    public static final int BEATS_PER_BAR = 4;
    public static final int BEATS_PER_MOB_LINE = 2;
    private static final int[] BPM_BY_LEVEL = {80, 84, 88, 92, 96};
    private static final double TICKS_PER_MINUTE_AT_20_TPS = 1200.0;

    private RapRhythm() { }

    public static int bpmFor(Difficulty difficulty) {
        if (difficulty == null) throw new IllegalArgumentException("difficulty is required");
        return bpmForLevel(difficulty.level());
    }

    public static int bpmForLevel(int level) {
        if (level < 1 || level > BPM_BY_LEVEL.length) {
            throw new IllegalArgumentException("difficulty level must be 1..5");
        }
        return BPM_BY_LEVEL[level - 1];
    }

    /** Approximate whole-tick interval; rhythm phase calculations retain fractional ticks. */
    public static long ticksPerBeat(int bpm) {
        validateBpm(bpm);
        return Math.max(1L, Math.round(TICKS_PER_MINUTE_AT_20_TPS / bpm));
    }

    /** Rounded duration of two beats; use phase-based reveal methods to avoid cumulative drift. */
    public static long ticksPerMobLine(int bpm) {
        validateBpm(bpm);
        return Math.max(1L, Math.round(TICKS_PER_MINUTE_AT_20_TPS * BEATS_PER_MOB_LINE / bpm));
    }

    private static void validateBpm(int bpm) {
        if (bpm < 1 || bpm > 300) throw new IllegalArgumentException("bpm must be 1..300");
    }

    private static double beatPhase(long elapsedTicks, int bpm) {
        validateBpm(bpm);
        return Math.max(0L, elapsedTicks) * (double) bpm / TICKS_PER_MINUTE_AT_20_TPS;
    }

    public static int beatIndex(long elapsedTicks, int bpm) {
        return (int) (Math.floor(beatPhase(elapsedTicks, bpm)) % BEATS_PER_BAR);
    }

    /** Fraction through the current beat, from 0 to just below 1. */
    public static float beatProgress(long elapsedTicks, int bpm) {
        double phase = beatPhase(elapsedTicks, bpm);
        return (float) (phase - Math.floor(phase));
    }

    /** First line is visible immediately; each following line arrives after exactly two beat phases. */
    public static int visibleLineCount(long elapsedTicks, int bpm, int lineCount) {
        if (lineCount <= 0) return 0;
        double completedLines = beatPhase(elapsedTicks, bpm) / BEATS_PER_MOB_LINE;
        long revealed = (long) Math.floor(completedLines) + 1L;
        return (int) Math.min((long) lineCount, revealed);
    }

    public static long mobPerformanceDurationTicks(int bpm, int lineCount) {
        validateBpm(bpm);
        if (lineCount <= 0) return 0L;
        double ticks = (double) lineCount * BEATS_PER_MOB_LINE * TICKS_PER_MINUTE_AT_20_TPS / bpm;
        return (long) Math.ceil(ticks);
    }

    public static boolean isMobPerformanceComplete(long elapsedTicks, int bpm, int lineCount) {
        return lineCount > 0 && Math.max(0L, elapsedTicks) >= mobPerformanceDurationTicks(bpm, lineCount);
    }
}
