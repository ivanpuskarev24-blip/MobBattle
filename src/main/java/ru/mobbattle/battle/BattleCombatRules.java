package ru.mobbattle.battle;

/** Pure combat-interruption rules shared by Forge event handlers and regression tests. */
public final class BattleCombatRules {
    private BattleCombatRules() { }

    /** Ordinary mob damage is always suppressed: mob encounters are handled by the battle system. */
    public static boolean shouldCancelMobDamage(boolean mobSource) {
        return mobSource;
    }

    /** Player hits are blocked when either player is already reserved, or when a duel actually started. */
    public static boolean shouldCancelPlayerHit(boolean attackerBusy, boolean targetBusy, boolean duelStarted) {
        return attackerBusy || targetBusy || duelStarted;
    }
}
