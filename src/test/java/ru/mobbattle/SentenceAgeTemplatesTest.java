package ru.mobbattle;

import org.junit.jupiter.api.Test;
import ru.mobbattle.battle.AgeCategory;
import ru.mobbattle.battle.Difficulty;
import ru.mobbattle.game.mode.SentenceTask;
import ru.mobbattle.game.mode.SentenceTaskFactory;

import static org.junit.jupiter.api.Assertions.*;

class SentenceAgeTemplatesTest {
    @Test
    void everyAgeAndLevelProducesExactBlankCountAndMob() {
        for (AgeCategory age : AgeCategory.values()) {
            for (Difficulty d : Difficulty.values()) {
                for (int i = 0; i < 60; i++) {
                    SentenceTask t = SentenceTaskFactory.create(d, "creeper", age);
                    assertEquals(d.level() + 1, SentenceTaskFactory.countBlanks(t.template()), age + " " + d + " " + t.template());
                    assertTrue(t.template().contains("крипера") || !t.template().contains("@MOB@"));
                    assertFalse(t.template().contains("@MOB@"));
                }
            }
        }
    }

    @Test
    void ageCategoriesUseDifferentTemplates() {
        java.util.Set<String> six = new java.util.HashSet<>(), adult = new java.util.HashSet<>();
        for (int i = 0; i < 200; i++) {
            six.add(SentenceTaskFactory.create(Difficulty.LEVEL_3, "zombie", AgeCategory.AGE_6).template());
            adult.add(SentenceTaskFactory.create(Difficulty.LEVEL_3, "zombie", AgeCategory.AGE_18).template());
        }
        six.retainAll(adult);
        assertTrue(six.isEmpty());
    }
}
