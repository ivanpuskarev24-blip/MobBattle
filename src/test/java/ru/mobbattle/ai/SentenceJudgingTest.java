package ru.mobbattle.ai;

import org.junit.jupiter.api.Test;
import ru.mobbattle.game.mode.SentenceEvaluation;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class SentenceJudgingTest {
    private static SentenceEvaluation eval(int coldness, boolean ok) {
        return new SentenceEvaluation(ok, ok, ok, ok, coldness, "Очень хороший ответ", "разбор");
    }

    @Test
    void fastTierNeverCallsAi() {
        AtomicInteger calls = new AtomicInteger();
        var r = SentenceJudging.evaluate(JudgeTier.FAST, "a", eval(70, true), () -> { calls.incrementAndGet(); return CompletableFuture.completedFuture(eval(90, true)); }).join();
        assertEquals(0, calls.get());
        assertEquals(70, r.evaluation().coldness());
        assertFalse(r.approximate());
    }

    @Test
    void junkIsRejectedLocallyWithoutSpendingTokens() {
        SentenceJudging.clearCacheForTests();
        AtomicInteger calls = new AtomicInteger();
        var r = SentenceJudging.evaluate(JudgeTier.SUPER, "junk", eval(5, true), () -> { calls.incrementAndGet(); return CompletableFuture.completedFuture(eval(100, true)); }).join();
        assertEquals(0, calls.get());
        assertEquals(5, r.evaluation().coldness());
    }

    @Test
    void accurateUsesOneCallAndCachesIdenticalAnswers() {
        SentenceJudging.clearCacheForTests();
        AtomicInteger calls = new AtomicInteger();
        var supplier = (java.util.function.Supplier<CompletableFuture<SentenceEvaluation>>) () -> { calls.incrementAndGet(); return CompletableFuture.completedFuture(eval(80, true)); };
        var first = SentenceJudging.evaluate(JudgeTier.ACCURATE, "k", eval(60, true), supplier).join();
        var second = SentenceJudging.evaluate(JudgeTier.ACCURATE, "k", eval(60, true), supplier).join();
        assertEquals(1, calls.get());
        assertEquals(80, first.evaluation().coldness());
        assertTrue(second.cached());
    }

    @Test
    void superTierTakesTheMedianOfThreeJudges() {
        SentenceJudging.clearCacheForTests();
        AtomicInteger n = new AtomicInteger();
        int[] scores = {100, 20};
        var r = SentenceJudging.evaluate(JudgeTier.SUPER, "s", eval(60, true),
                () -> CompletableFuture.completedFuture(eval(scores[n.getAndIncrement()], true))).join();
        assertEquals(2, n.get());
        assertEquals(60, r.evaluation().coldness());
    }

    @Test
    void aiFailureFallsBackToApproximateLocalScoreNotToAWin() {
        SentenceJudging.clearCacheForTests();
        var r = SentenceJudging.evaluate(JudgeTier.ACCURATE, "f", eval(55, true),
                () -> CompletableFuture.failedFuture(new IllegalStateException("net"))).join();
        assertTrue(r.approximate());
        assertEquals(55, r.evaluation().coldness());
    }

    @Test
    void aiCannotRaiseAStructurallyBrokenAnswer() {
        var combined = SentenceJudging.combineAccurate(eval(60, false), eval(95, true));
        assertFalse(combined.meaningPreserved());
    }

    @Test
    void settingsWithoutKeyOrEndpointFallBackToFastTier() {
        AiRuntimeSettings.setForTests(null, null);
        assertEquals(JudgeTier.FAST, AiRuntimeSettings.effectiveTier());
    }
}
