package ru.mobbattle.dialogue;

import org.junit.jupiter.api.Test;
import ru.mobbattle.battle.AgeCategory;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class LevelRapLibraryTest {
    @Test
    void zombieHasDistinctTextPerLevelAndAge() {
        for (AgeCategory age : AgeCategory.values()) {
            Set<String> firstLines = new HashSet<>();
            for (int level = 1; level <= 5; level++) {
                String[] v = LevelRapLibrary.verse("zombie", age, level, 0);
                assertNotNull(v, age + " L" + level);
                assertEquals(LevelRapLibrary.LINE_COUNTS[level - 1], v.length);
                for (String l : v) assertFalse(l.isBlank());
                firstLines.add(v[0]);
            }
            assertEquals(5, firstLines.size(), age + ": levels must not share the same opening line");
        }
    }

    @Test
    void missingMobFallsBack() {
        assertNull(LevelRapLibrary.verse("cow", AgeCategory.AGE_6, 3, 0));
    }
}
