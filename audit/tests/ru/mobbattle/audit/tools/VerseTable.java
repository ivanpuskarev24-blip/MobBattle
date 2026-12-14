package ru.mobbattle.audit.tools;

import ru.mobbattle.battle.*;
import ru.mobbattle.dialogue.*;
import java.util.*;

public class VerseTable {
    public static void main(String[] a) {
        String[] mobs = {"examplemod:some_beast", "alexsmobs:grizzly_bear", "mod:xx", "minecraft:not_in_library", "weirdmob"};
        System.out.println("age/level: rejected/total, maxLen, maxLine");
        for (AgeCategory age : AgeCategory.values()) for (Difficulty d : Difficulty.values()) {
            int bad = 0, tot = 0, maxLen = 0, maxLine = 0;
            for (String mob : mobs) {
                BattleSession s = new BattleSession(UUID.randomUUID(), mob, BattleMode.RAP_BATTLE, age, d);
                for (int i = 0; i < 100; i++) {
                    String v = MobDialogueLibrary.rapVerse(mob, d, s.rapStructure(), age);
                    tot++; if (!s.setMobRapText(v)) bad++;
                    maxLen = Math.max(maxLen, v.length());
                    for (String l : v.split("\n")) maxLine = Math.max(maxLine, l.length());
                }
            }
            System.out.printf("%s/%s: %d/%d, maxLen=%d, maxLine=%d%n", age, d, bad, tot, maxLen, maxLine);
        }
        // coverage of AgeRapLibrary vs the vanilla 1.20.1 mob ids the auditor knows
        String[] vanilla = ("allay axolotl bat bee blaze camel cat cave_spider chicken cod cow creeper dolphin donkey drowned elder_guardian ender_dragon enderman endermite evoker fox frog ghast giant glow_squid goat guardian hoglin horse husk illusioner iron_golem llama magma_cube mooshroom mule ocelot panda parrot phantom pig piglin piglin_brute pillager polar_bear pufferfish rabbit ravager salmon sheep shulker silverfish skeleton skeleton_horse slime sniffer snow_golem spider squid stray strider tadpole trader_llama tropical_fish turtle vex villager vindicator wandering_trader warden witch wither wither_skeleton wolf zoglin zombie zombie_horse zombie_villager zombified_piglin").split(" ");
        List<String> missing = new ArrayList<>();
        for (String v : vanilla) if (!AgeRapLibrary.supports("minecraft:" + v)) missing.add(v);
        System.out.println("vanilla ids checked=" + vanilla.length + " notSupportedByAgeRapLibrary=" + missing);
        Set<String> extra = new TreeSet<>(MobDialogueLibrary.curatedMobIds());
        extra.removeAll(Arrays.asList(vanilla));
        System.out.println("profile ids not in auditor's vanilla list: " + extra + "  (profiles=" + MobDialogueLibrary.curatedMobCount() + ")");
    }
}
