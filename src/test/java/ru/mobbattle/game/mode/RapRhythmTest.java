package ru.mobbattle.game.mode;

import org.junit.jupiter.api.Test;
import ru.mobbattle.battle.Difficulty;

import static org.junit.jupiter.api.Assertions.*;

class RapRhythmTest {
    @Test
    void tempoIsStableAndIncreasesWithDifficulty() {
        assertEquals(80, RapRhythm.bpmFor(Difficulty.LEVEL_1));
        assertEquals(84, RapRhythm.bpmFor(Difficulty.LEVEL_2));
        assertEquals(88, RapRhythm.bpmFor(Difficulty.LEVEL_3));
        assertEquals(92, RapRhythm.bpmFor(Difficulty.LEVEL_4));
        assertEquals(96, RapRhythm.bpmFor(Difficulty.LEVEL_5));
    }

    @Test
    void oneBarHasFourBeatsAndBeatIndexWrapsWithoutIntegerTickDrift() {
        assertEquals(0, RapRhythm.beatIndex(0, 80));
        assertEquals(1, RapRhythm.beatIndex(15, 80));
        assertEquals(2, RapRhythm.beatIndex(30, 80));
        assertEquals(3, RapRhythm.beatIndex(45, 80));
        assertEquals(0, RapRhythm.beatIndex(60, 80));
        assertEquals(2, RapRhythm.beatIndex(50, 96));
        assertEquals(0, RapRhythm.beatIndex(50, 96));
    }

    @Test
    void mobVerseRevealsOneLineEveryTwoBeatPhases() {
        assertEquals(1, RapRhythm.visibleLineCount(0, 80, 4));
        assertEquals(1, RapRhythm.visibleLineCount(29, 80, 4));
        assertEquals(2, RapRhythm.visibleLineCount(30, 80, 4));
        assertEquals(3, RapRhythm.visibleLineCount(60, 80, 4));
        assertEquals(4, RapRhythm.visibleLineCount(90, 80, 4));
        assertEquals(1, RapRhythm.visibleLineCount(24, 96, 2));
        assertEquals(2, RapRhythm.visibleLineCount(25, 96, 2));
    }

    @Test
    void playerTurnStartsAfterTheLastLineHasHadItsTwoBeats() {
        assertFalse(RapRhythm.isMobPerformanceComplete(59, 80, 2));
        assertTrue(RapRhythm.isMobPerformanceComplete(60, 80, 2));
        assertEquals(120L, RapRhythm.mobPerformanceDurationTicks(80, 4));
        assertEquals(200L, RapRhythm.mobPerformanceDurationTicks(96, 8));
    }

    @Test
    void beatProgressStaysWithinTheCurrentBeat() {
        assertEquals(0.0f, RapRhythm.beatProgress(0, 96), 0.0001f);
        assertTrue(RapRhythm.beatProgress(1, 96) > 0.0f);
        assertTrue(RapRhythm.beatProgress(1, 96) < 1.0f);
    }

    @Test
    void invalidTempoAndDifficultyAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> RapRhythm.bpmForLevel(0));
        assertThrows(IllegalArgumentException.class, () -> RapRhythm.ticksPerBeat(0));
        assertThrows(IllegalArgumentException.class, () -> RapRhythm.bpmFor(null));
    }
}
