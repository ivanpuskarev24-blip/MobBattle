package ru.mobbattle.game.mode;

import ru.mobbattle.battle.Difficulty;

/** Deterministic 4/4 delivery timing shared by the client HUD and rap composer. */
public final class RapRhythm {
    public static final int BEATS_PER_BAR = 4;
    public static final int BEATS_PER_MOB_LINE = 2;
    private static final int[] BPM_BY_LEVEL = {80, 84, 88, 92, 96};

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

    /** Number of 20 TPS game ticks in one beat, rounded to the nearest tick. */
    public static long ticksPerBeat(int bpm) {
        if (bpm < 1 || bpm > 300) throw new IllegalArgumentException("bpm must be 1..300");
        return Math.max(1L, Math.round(1200.0 / bpm));
    }

    public static long ticksPerMobLine(int bpm) {
        return ticksPerBeat(bpm) * BEATS_PER_MOB_LINE;
    }

    public static int beatIndex(long elapsedTicks, int bpm) {
        long elapsed = Math.max(0L, elapsedTicks);
        return (int) ((elapsed / ticksPerBeat(bpm)) % BEATS_PER_BAR);
    }

    /** Fraction through the current beat, from 0 to just below 1. */
    public static float beatProgress(long elapsedTicks, int bpm) {
        long ticks = ticksPerBeat(bpm);
        long elapsed = Math.max(0L, elapsedTicks);
        return (float) (elapsed % ticks) / ticks;
    }

    /** First line is visible immediately; each following line arrives after two beats. */
    public static int visibleLineCount(long elapsedTicks, int bpm, int lineCount) {
        if (lineCount <= 0) return 0;
        long elapsed = Math.max(0L, elapsedTicks);
        long revealed = elapsed / ticksPerMobLine(bpm) + 1L;
        return (int) Math.min((long) lineCount, revealed);
    }

    public static long mobPerformanceDurationTicks(int bpm, int lineCount) {
        if (lineCount <= 0) return 0L;
        return ticksPerMobLine(bpm) * lineCount;
    }

    public static boolean isMobPerformanceComplete(long elapsedTicks, int bpm, int lineCount) {
        return lineCount > 0 && Math.max(0L, elapsedTicks) >= mobPerformanceDurationTicks(bpm, lineCount);
    }
}
