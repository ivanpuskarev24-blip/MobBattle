package ru.mobbattle.dialogue;

import org.junit.jupiter.api.Test;
import ru.mobbattle.battle.AgeCategory;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** Editorial guard: age categories must carry genuinely different texts, not one text with a swapped word. */
class AgeRapContentTest {
    private static final String[] MOBS = {"zombie", "skeleton", "creeper", "shulker", "silverfish", "skeleton_horse", "slime", "villager", "wolf"};

    private static Set<String> lines(String mob, AgeCategory age, int variant) {
        Set<String> out = new HashSet<>();
        for (String l : HandcraftedAgeRapLibrary.verse(mob, age, variant)) out.add(l.toLowerCase().replaceAll("[^а-яё ]", ""));
        return out;
    }

    @Test
    void adultVersesAreNotNearCopiesOfYoungerCategories() {
        for (String mob : MOBS) for (int variant = 0; variant < 2; variant++) {
            Set<String> adult = lines(mob, AgeCategory.AGE_18, variant);
            for (AgeCategory younger : List.of(AgeCategory.AGE_6, AgeCategory.AGE_12, AgeCategory.AGE_16)) {
                Set<String> other = new HashSet<>(lines(mob, younger, variant));
                other.retainAll(adult);
                assertTrue(other.size() <= 3, mob + "#" + variant + " AGE_18 shares " + other.size() + "/8 lines with " + younger);
            }
        }
    }

    @Test
    void neighbouringAgeCategoriesDiffer() {
        List<AgeCategory> ages = List.of(AgeCategory.AGE_6, AgeCategory.AGE_12, AgeCategory.AGE_16, AgeCategory.AGE_18);
        for (String mob : MOBS) for (int v = 0; v < 2; v++) for (int i = 0; i + 1 < ages.size(); i++) {
            Set<String> shared = new HashSet<>(lines(mob, ages.get(i), v));
            shared.retainAll(lines(mob, ages.get(i + 1), v));
            assertTrue(shared.size() <= 4, mob + "#" + v + " " + ages.get(i) + "/" + ages.get(i + 1) + " share " + shared.size());
        }
    }
}
