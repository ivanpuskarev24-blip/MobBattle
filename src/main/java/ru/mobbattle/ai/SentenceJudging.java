package ru.mobbattle.ai;

import ru.mobbattle.game.mode.SentenceEvaluation;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

/**
 * Chooses how an answer is judged so that AI tokens are spent only where they change the result.
 * FAST: local only. ACCURATE: local gate, then one AI call. SUPER: local gate, then two AI calls,
 * the median of (local, AI, AI) decides. Obvious junk never reaches the AI, identical answers are cached,
 * and an AI failure falls back to the local score marked as approximate (never to a free win).
 */
public final class SentenceJudging {
    private SentenceJudging() {}

    public record Result(SentenceEvaluation evaluation, boolean approximate, int aiCalls, boolean cached) {}

    private static final int CACHE_LIMIT = 256;
    private static final Map<String, SentenceEvaluation> CACHE = new LinkedHashMap<>(64, 0.75f, true) {
        @Override protected boolean removeEldestEntry(Map.Entry<String, SentenceEvaluation> eldest) { return size() > CACHE_LIMIT; }
    };

    /** The local judge already says "this is junk or broken": spending tokens cannot improve the result. */
    static boolean skipAi(SentenceEvaluation local) {
        return !local.meaningPreserved() || local.coldness() <= 10;
    }

    public static CompletableFuture<Result> evaluate(JudgeTier tier, String cacheKey, SentenceEvaluation local,
                                                     Supplier<CompletableFuture<SentenceEvaluation>> ai) {
        if (tier == JudgeTier.FAST || skipAi(local)) {
            return CompletableFuture.completedFuture(new Result(local, false, 0, false));
        }
        String key = tier.name() + "|" + cacheKey;
        synchronized (CACHE) {
            SentenceEvaluation hit = CACHE.get(key);
            if (hit != null) return CompletableFuture.completedFuture(new Result(hit, false, 0, true));
        }
        CompletableFuture<SentenceEvaluation> first = ai.get();
        CompletableFuture<Result> result;
        if (tier == JudgeTier.ACCURATE) {
            result = first.thenApply(a -> new Result(combineAccurate(local, a), false, 1, false));
        } else {
            CompletableFuture<SentenceEvaluation> second = ai.get();
            result = first.thenCombine(second, (a, b) -> new Result(combineSuper(local, a, b), false, 2, false));
        }
        return result.handle((value, error) -> {
            if (error != null || value == null) return new Result(local, true, 0, false);
            synchronized (CACHE) { CACHE.put(key, value.evaluation()); }
            return value;
        });
    }

    /** One AI opinion; the local structural checks can only lower it. */
    static SentenceEvaluation combineAccurate(SentenceEvaluation local, SentenceEvaluation ai) {
        return new SentenceEvaluation(
                ai.grammarCorrect() && local.grammarCorrect(),
                ai.spellingCorrect() && local.spellingCorrect(),
                ai.meaningPreserved() && local.meaningPreserved(),
                ai.original() && local.original(),
                Math.min(ai.coldness(), 100), ai.verdict(), ai.feedback());
    }

    /** Median of three opinions: no single judge, local or AI, can swing the result alone. */
    static SentenceEvaluation combineSuper(SentenceEvaluation local, SentenceEvaluation a, SentenceEvaluation b) {
        return new SentenceEvaluation(
                majority(local.grammarCorrect(), a.grammarCorrect(), b.grammarCorrect()),
                majority(local.spellingCorrect(), a.spellingCorrect(), b.spellingCorrect()),
                majority(local.meaningPreserved(), a.meaningPreserved(), b.meaningPreserved()),
                majority(local.original(), a.original(), b.original()),
                median(local.coldness(), a.coldness(), b.coldness()),
                a.verdict(), a.feedback());
    }

    static int median(int x, int y, int z) { return Math.max(Math.min(x, y), Math.min(Math.max(x, y), z)); }

    static boolean majority(boolean x, boolean y, boolean z) { return (x ? 1 : 0) + (y ? 1 : 0) + (z ? 1 : 0) >= 2; }

    public static void clearCacheForTests() { synchronized (CACHE) { CACHE.clear(); } }
}
