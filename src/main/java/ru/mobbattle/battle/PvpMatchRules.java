package ru.mobbattle.battle;

import java.util.Objects;
import java.util.Random;
import java.util.UUID;

/** Pure, server-side rules for a head-to-head match. Does not use a mob score. */
public final class PvpMatchRules {
    public enum Winner { FIRST_PLAYER, SECOND_PLAYER, DRAW, NO_CONTEST }

    public record Outcome(UUID firstPlayer, UUID secondPlayer,
                          int firstScore, int secondScore, Winner winner) { }

    private PvpMatchRules() { }

    /** One difficulty is rolled once for the match and must be shared by both players. */
    public static Difficulty rollSharedDifficulty(Random random) {
        Objects.requireNonNull(random, "random");
        Difficulty[] values = Difficulty.values();
        return values[random.nextInt(values.length)];
    }

    /** Scores are normalized 0..100; higher is better in every game mode. */
    public static Outcome resolve(UUID firstPlayer, int firstScore,
                                  UUID secondPlayer, int secondScore) {
        Objects.requireNonNull(firstPlayer, "firstPlayer");
        Objects.requireNonNull(secondPlayer, "secondPlayer");
        if (firstPlayer.equals(secondPlayer)) throw new IllegalArgumentException("PvP requires two different players");
        int first = BattleScoring.clamp(firstScore);
        int second = BattleScoring.clamp(secondScore);
        Winner winner = first > second ? Winner.FIRST_PLAYER
                : second > first ? Winner.SECOND_PLAYER : Winner.DRAW;
        return new Outcome(firstPlayer, secondPlayer, first, second, winner);
    }

    /**
     * A technical no-contest result is used only when neither competitor submitted an answer.
     * It is not a draw and must not award either player's PvP-win counter.
     */
    public static Outcome noContest(UUID firstPlayer, UUID secondPlayer) {
        Objects.requireNonNull(firstPlayer, "firstPlayer");
        Objects.requireNonNull(secondPlayer, "secondPlayer");
        if (firstPlayer.equals(secondPlayer)) throw new IllegalArgumentException("PvP requires two different players");
        return new Outcome(firstPlayer, secondPlayer, 0, 0, Winner.NO_CONTEST);
    }

    /** Resolves a match without draws; equal scores go to the supplied deterministic tie-break winner. */
    public static Outcome resolveWithTieBreak(UUID firstPlayer, int firstScore,
                                              UUID secondPlayer, int secondScore, UUID tieBreakWinner) {
        Objects.requireNonNull(tieBreakWinner, "tieBreakWinner");
        if (!tieBreakWinner.equals(firstPlayer) && !tieBreakWinner.equals(secondPlayer)) {
            throw new IllegalArgumentException("Tie-break winner must be a match participant");
        }
        Outcome scored = resolve(firstPlayer, firstScore, secondPlayer, secondScore);
        if (scored.winner() != Winner.DRAW) return scored;
        Winner winner = tieBreakWinner.equals(firstPlayer) ? Winner.FIRST_PLAYER : Winner.SECOND_PLAYER;
        return new Outcome(firstPlayer, secondPlayer, scored.firstScore(), scored.secondScore(), winner);
    }

}
