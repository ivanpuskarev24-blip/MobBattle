package ru.mobbattle.game.mode;

import org.junit.jupiter.api.Test;
import ru.mobbattle.dialogue.MobDialogueLibrary;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class RapGrooveTest {
    @Test
    void everyCuratedMobHasAStyleAndTempoPerLevelNearTheLoopTempo() {
        for (String mob : MobDialogueLibrary.curatedMobIds()) {
            assertTrue(RapGroove.knows(mob), "no groove for " + mob);
            for (int level = 1; level <= 5; level++) {
                int base = RapGroove.baseBpm(mob, level);
                int bpm = RapGroove.bpm(mob, level);
                assertTrue(Math.abs(bpm - base) <= RapGroove.MAX_MOB_OFFSET, mob + " " + level);
                assertTrue(bpm >= 60 && bpm <= 140, mob + " " + level + " " + bpm);
                float pitch = RapGroove.pitch(mob, level);
                assertTrue(pitch > 0.95f && pitch < 1.05f, mob + " pitch " + pitch);
            }
        }
    }

    @Test
    void mobsDifferInStyleAndTempoAcrossLevels() {
        java.util.Set<String> styles = new java.util.HashSet<>();
        java.util.Set<Integer> bpms = new java.util.HashSet<>();
        for (String mob : MobDialogueLibrary.curatedMobIds()) {
            styles.add(RapGroove.style(mob));
            for (int level = 1; level <= 5; level++) bpms.add(RapGroove.bpm(mob, level));
        }
        assertEquals(RapGroove.styles(), styles);
        assertTrue(bpms.size() >= 15, "tempo variety: " + bpms.size());
        assertNotEquals(RapGroove.bpm("creeper", 1), RapGroove.bpm("creeper", 5));
    }

    @Test
    void everyLoopFileAndSoundEventExists() throws Exception {
        String json;
        try (InputStream in = RapGrooveTest.class.getResourceAsStream("/assets/mobbattle/sounds.json")) {
            assertNotNull(in, "sounds.json");
            json = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        for (String style : RapGroove.styles()) {
            for (int level = 1; level <= 5; level++) {
                assertTrue(json.contains("\"rap." + style + "_" + level + "\""), style + level);
                try (InputStream in = RapGrooveTest.class.getResourceAsStream("/assets/mobbattle/sounds/rap/" + style + "_" + level + ".ogg")) {
                    assertNotNull(in, style + "_" + level + ".ogg");
                    assertTrue(in.readNBytes(4).length == 4);
                }
            }
        }
    }
}
