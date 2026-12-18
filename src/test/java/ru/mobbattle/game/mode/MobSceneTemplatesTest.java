package ru.mobbattle.game.mode;

import org.junit.jupiter.api.Test;
import ru.mobbattle.battle.AgeCategory;
import ru.mobbattle.battle.Difficulty;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class MobSceneTemplatesTest {
    private static final String[] MOBS = {"creeper", "zombie", "skeleton", "spider", "enderman", "witch", "villager",
            "iron_golem", "wolf", "blaze", "ghast", "piglin", "slime", "phantom", "drowned", "warden", "wither",
            "ender_dragon", "cow", "chicken", "bee"};

    @Test
    void everyCuratedMobHasScenes() {
        for (String id : ru.mobbattle.dialogue.MobDialogueLibrary.curatedMobIds()) {
            assertTrue(MobSceneTemplates.supports(id), "no scenes for " + id);
        }
    }

    @Test
    void everySceneMobHasTwoScenesPerAgeAndExactBlankCounts() {
        Random rnd = new Random(7);
        for (String mob : MOBS) {
            assertTrue(MobSceneTemplates.supports(mob), mob);
            for (AgeCategory age : AgeCategory.values()) {
                assertEquals(2, MobSceneTemplates.scenes(mob, age).size(), mob + " " + age);
                for (Difficulty d : Difficulty.values()) {
                    for (int i = 0; i < 20; i++) {
                        String t = MobSceneTemplates.template(mob, age, d, rnd);
                        assertNotNull(t);
                        assertFalse(t.contains("{S}"));
                        assertEquals(d.level() + 1, SentenceTaskFactory.countBlanks(t), mob + " " + age + " " + t);
                    }
                }
            }
        }
        assertTrue(MobSceneTemplates.supportedMobCount() >= MOBS.length);
    }

    @Test
    void scenesDifferBetweenAgeCategories() {
        for (String mob : MOBS) {
            assertNotEquals(MobSceneTemplates.scenes(mob, AgeCategory.AGE_6), MobSceneTemplates.scenes(mob, AgeCategory.AGE_18), mob);
            assertNotEquals(MobSceneTemplates.scenes(mob, AgeCategory.AGE_12), MobSceneTemplates.scenes(mob, AgeCategory.AGE_16), mob);
        }
    }
}
