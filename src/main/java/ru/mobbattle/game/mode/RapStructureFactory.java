package ru.mobbattle.game.mode;

import ru.mobbattle.battle.Difficulty;

public final class RapStructureFactory {
    private static final int[] LINES = {2, 3, 4, 6, 8};
    private static final int[] SLOTS = {4, 5, 6, 7, 8};
    private RapStructureFactory() {}

    public static RapStructure forDifficulty(Difficulty difficulty, String rhymeTarget) {
        int index = difficulty.level() - 1;
        return new RapStructure(LINES[index], SLOTS[index], rhymeTarget);
    }
}
