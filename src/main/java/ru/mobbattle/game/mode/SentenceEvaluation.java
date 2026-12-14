package ru.mobbattle.game.mode;

/** Server-side local judge result for creative sentence mode. Punctuation is intentionally absent. */
public record SentenceEvaluation(
        boolean grammarCorrect,
        boolean spellingCorrect,
        boolean meaningPreserved,
        boolean original,
        int coldness,
        String verdict,
        String feedback
) {
    public SentenceEvaluation {
        coldness = Math.max(0, Math.min(100, coldness));
        verdict = ru.mobbattle.ai.AiJudge.exactlyThreeWords(verdict);
        feedback = feedback == null ? "" : feedback;
    }

    /** Compatibility constructor for local tests and simple fallback judges. */
    public SentenceEvaluation(boolean grammarCorrect, boolean spellingCorrect,
                              boolean meaningPreserved, boolean original, String feedback) {
        this(grammarCorrect, spellingCorrect, meaningPreserved, original, 0, "", feedback);
    }

    public boolean passed() {
        return grammarCorrect && spellingCorrect && meaningPreserved && original;
    }

    /** Weighted server score: language quality 80%, creative coldness 20%. */
    public int serverScore() {
        int quality = (grammarCorrect ? 25 : 0) + (spellingCorrect ? 20 : 0)
                + (meaningPreserved ? 25 : 0) + (original ? 10 : 0);
        return Math.max(0, Math.min(100, quality + Math.round(coldness * 0.20f)));
    }
}
