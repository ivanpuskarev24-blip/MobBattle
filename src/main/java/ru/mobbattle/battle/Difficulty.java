package ru.mobbattle.battle;

public enum Difficulty {
    LEVEL_1(1), LEVEL_2(2), LEVEL_3(3), LEVEL_4(4), LEVEL_5(5);

    private final int level;
    Difficulty(int level) { this.level = level; }
    public int level() { return level; }

    public static Difficulty fromLevel(int level) {
        int bounded = Math.max(1, Math.min(5, level));
        return values()[bounded - 1];
    }

    /** Ordinary mobs scale with the lowest participant's wins; bosses always use level five. */
    public static Difficulty forEncounter(boolean boss, int groupMinimumWins) {
        return fromLevel(boss ? 5 : Math.max(0, groupMinimumWins) + 1);
    }
}
