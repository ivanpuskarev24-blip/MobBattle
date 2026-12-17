package ru.mobbattle.battle;

/**
 * Server-side round state machine shared by mob battles and PvP duels.
 *
 * <p>A battle is exactly {@link #TOTAL_ROUNDS} consecutive exchanges "mob (or task) turn → player turn".
 * Legal transitions only (the server drives them from its tick, clients never choose a phase):
 * <pre>
 * MOB_TURN → PLAYER_TURN → EVALUATION → ROUND_BREAK → MOB_TURN (next round)
 *                                    ↘ FINISHED (after round 4)
 * </pre>
 * The class is pure Java so that every transition can be unit-tested without Minecraft.
 */
public final class BattleRounds {
    public static final int TOTAL_ROUNDS = 4;
    /** Delay between the mob's task being shown and the player's input window opening. */
    public static final long DEFAULT_MOB_TURN_TICKS = 60L;
    /** Pause that shows the finished round's result before the next round begins. */
    public static final long DEFAULT_ROUND_BREAK_TICKS = 60L;

    public enum Phase { MOB_TURN, PLAYER_TURN, EVALUATION, ROUND_BREAK, FINISHED }

    private final int totalRounds;
    private int round = 1;
    private Phase phase = Phase.MOB_TURN;
    private long phaseStartedAt;

    public BattleRounds() { this(TOTAL_ROUNDS); }

    public BattleRounds(int totalRounds) {
        if (totalRounds < 1 || totalRounds > 16) throw new IllegalArgumentException("totalRounds");
        this.totalRounds = totalRounds;
    }

    public int round() { return round; }
    public int totalRounds() { return totalRounds; }
    public Phase phase() { return phase; }
    public long phaseStartedAt() { return phaseStartedAt; }
    public boolean isPlayerTurn() { return phase == Phase.PLAYER_TURN; }
    public boolean isFinished() { return phase == Phase.FINISHED; }
    public boolean isLastRound() { return round >= totalRounds; }

    /** (Re)starts at round 1: the mob speaks first. */
    public void begin(long now) {
        round = 1;
        phase = Phase.MOB_TURN;
        phaseStartedAt = now;
    }

    /** MOB_TURN → PLAYER_TURN once the mob's turn has been on screen for {@code mobTurnTicks}. */
    public boolean openPlayerTurnIfDue(long now, long mobTurnTicks) {
        if (phase != Phase.MOB_TURN || now - phaseStartedAt < Math.max(0L, mobTurnTicks)) return false;
        phase = Phase.PLAYER_TURN;
        phaseStartedAt = now;
        return true;
    }

    /** PLAYER_TURN → EVALUATION. Called when every participant answered or the round timer expired. */
    public boolean beginEvaluation(long now) {
        if (phase != Phase.PLAYER_TURN) return false;
        phase = Phase.EVALUATION;
        phaseStartedAt = now;
        return true;
    }

    /** EVALUATION → ROUND_BREAK (rounds 1..N-1) or FINISHED (round N). Returns the new phase or null if illegal. */
    public Phase completeEvaluation(long now) {
        if (phase != Phase.EVALUATION) return null;
        phase = round >= totalRounds ? Phase.FINISHED : Phase.ROUND_BREAK;
        phaseStartedAt = now;
        return phase;
    }

    /** ROUND_BREAK → MOB_TURN of the next round once the pause elapsed. */
    public boolean startNextRoundIfDue(long now, long breakTicks) {
        if (phase != Phase.ROUND_BREAK || now - phaseStartedAt < Math.max(0L, breakTicks)) return false;
        round++;
        phase = Phase.MOB_TURN;
        phaseStartedAt = now;
        return true;
    }
}
