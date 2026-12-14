package ru.mobbattle.battle;

/** Pure movement-lock decisions kept separate from Forge event handling for regression tests. */
public final class BattleMovementLockPolicy {
    private static final double POSITION_EPSILON_SQUARED = 1.0E-4;

    private BattleMovementLockPolicy() { }

    public static boolean shouldLock(boolean activeMobBattle, boolean activePvp,
                                     boolean creative, boolean spectator) {
        return !creative && !spectator && (activeMobBattle || activePvp);
    }

    /** Ignore tiny floating-point position noise; every real unapproved displacement is corrected. */
    public static boolean needsPositionCorrection(double dx, double dy, double dz) {
        double distanceSquared = dx * dx + dy * dy + dz * dz;
        return distanceSquared > POSITION_EPSILON_SQUARED;
    }

    public static boolean isServerCommandTeleport(boolean teleportCommand, boolean spreadPlayersCommand) {
        return teleportCommand || spreadPlayersCommand;
    }
}
