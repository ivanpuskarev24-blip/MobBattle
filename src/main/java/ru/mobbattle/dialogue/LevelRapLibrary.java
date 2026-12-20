package ru.mobbattle.dialogue;

import ru.mobbattle.battle.AgeCategory;

import java.util.HashMap;
import java.util.Map;

/**
 * Hand-written verses written separately for each difficulty level (line counts 2/3/4/6/8).
 * Key: "mob|AGE_x|level|variant". Mobs without an entry fall back to the 8-line verse of
 * {@link HandcraftedAgeRapLibrary}, trimmed by the level.
 */
final class LevelRapLibrary {
    static final int[] LINE_COUNTS = {2, 3, 4, 6, 8};
    private static final Map<String, String[]> VERSES = new HashMap<>();

    private static void put(String mob, AgeCategory age, int level, String... lines) {
        if (lines.length != LINE_COUNTS[level - 1]) {
            throw new IllegalStateException(mob + " " + age + " L" + level + ": " + lines.length + " lines");
        }
        VERSES.put(mob + "|" + age.name() + "|" + level + "|0", lines);
    }

    static {
        ZombieLevelVerses.register(LevelRapLibrary::put);
    }

    private LevelRapLibrary() {}

    interface Sink { void put(String mob, AgeCategory age, int level, String... lines); }

    static String[] verse(String mobId, AgeCategory age, int level, int variant) {
        String[] lines = VERSES.get(mobId + "|" + age.name() + "|" + level + "|" + variant);
        return lines == null ? null : lines.clone();
    }

    static boolean has(String mobId, AgeCategory age, int level) {
        return verse(mobId, age, level, 0) != null;
    }

    static int mobCount() {
        return (int) VERSES.keySet().stream().map(k -> k.substring(0, k.indexOf('|'))).distinct().count();
    }
}
