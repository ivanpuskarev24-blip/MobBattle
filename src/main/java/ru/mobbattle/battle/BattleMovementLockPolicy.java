package ru.mobbattle.battle;

/** Pure movement-lock decisions kept separate from Forge event handling for regression tests. */
public final class BattleMovementLockPolicy {
    private static final double POSITION_EPSILON_SQUARED = 1.0E-4;
    private static final double SERVER_TELEPORT_THRESHOLD_SQUARED = 4.0;

    private BattleMovementLockPolicy() { }

    public static boolean shouldLock(boolean activeMobBattle, boolean activePvp,
                                     boolean creative, boolean spectator) {
        return !creative && !spectator && (activeMobBattle || activePvp);
    }

    /** Ignore tiny floating-point position noise. */
    public static boolean needsPositionCorrection(double dx, double dy, double dz) {
        double distanceSquared = dx * dx + dy * dy + dz * dz;
        return distanceSquared > POSITION_EPSILON_SQUARED
                && distanceSquared <= SERVER_TELEPORT_THRESHOLD_SQUARED;
    }

    /**
     * Large server-side position changes are treated as teleports, not walking.
     * Vanilla movement validation rejects client packets that exceed its allowed speed.
     */
    public static boolean isExternalTeleport(double dx, double dy, double dz) {
        double distanceSquared = dx * dx + dy * dy + dz * dz;
        return distanceSquared > SERVER_TELEPORT_THRESHOLD_SQUARED;
    }
}
