package ru.mobbattle.game.mode;

import ru.mobbattle.battle.Difficulty;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Per-mob rap rhythm profile: a musical style (one of eight instrumental loop families) plus a tempo for each of the
 * five levels. The loop for (style, level) is rendered at {@link #baseBpm(String, int)}; a mob's own tempo differs by
 * at most {@value #MAX_MOB_OFFSET} BPM, which the client applies as a small playback-pitch change.
 * Shared by server and client; loops are produced by tools/gen_rap_loops.py (tempo table must stay in sync).
 */
public final class RapGroove {
    public static final int MAX_MOB_OFFSET = 2;
    public static final String DEFAULT_STYLE = "boombap";
    private static final Map<String, Integer> STYLE_SHIFT = Map.of(
            "boombap", 0, "trap", -4, "spooky", -6, "playful", 4,
            "heavy", -2, "aquatic", -4, "desert", 0, "chill", 2);
    private static final Map<String, String> MOB_STYLE = new HashMap<>();

    private static void style(String style, String mobs) {
        for (String mob : mobs.split(" ")) MOB_STYLE.put(mob, style);
    }

    static {
        style("boombap", "creeper spider cave_spider silverfish villager pillager vindicator wandering_trader iron_golem piglin wolf");
        style("trap", "enderman endermite shulker ender_dragon wither warden witch evoker illusioner vex");
        style("heavy", "blaze ghast magma_cube piglin_brute hoglin zoglin ravager zombified_piglin strider wither_skeleton");
        style("spooky", "zombie zombie_villager skeleton stray bogged phantom skeleton_horse zombie_horse");
        style("aquatic", "drowned guardian elder_guardian dolphin turtle squid glow_squid cod salmon pufferfish tropical_fish axolotl frog tadpole");
        style("desert", "husk camel sniffer llama trader_llama mule donkey horse");
        style("playful", "slime chicken pig sheep rabbit bee parrot allay snow_golem panda cow mooshroom bat");
        style("chill", "cat ocelot fox goat polar_bear");
    }

    private RapGroove() { }

    public static String normalize(String mobId) {
        if (mobId == null) return "";
        String v = mobId.toLowerCase(Locale.ROOT).replace('-', '_');
        int colon = v.indexOf(':');
        return colon >= 0 ? v.substring(colon + 1) : v;
    }

    public static boolean knows(String mobId) { return MOB_STYLE.containsKey(normalize(mobId)); }

    public static String style(String mobId) { return MOB_STYLE.getOrDefault(normalize(mobId), DEFAULT_STYLE); }

    /** Tempo the (style, level) loop was rendered at. */
    public static int baseBpm(String mobId, int level) {
        return RapRhythm.bpmForLevel(level) + STYLE_SHIFT.get(style(mobId));
    }

    /** Stable per-mob, per-level tempo variation in [-2, +2]. */
    static int mobOffset(String mobId, int level) {
        int h = 7;
        for (char c : normalize(mobId).toCharArray()) h = h * 31 + c;
        return Math.floorMod(h + level * 3, 2 * MAX_MOB_OFFSET + 1) - MAX_MOB_OFFSET;
    }

    public static int bpm(String mobId, int level) {
        return baseBpm(mobId, level) + mobOffset(mobId, level);
    }

    public static int bpm(String mobId, Difficulty difficulty) { return bpm(mobId, difficulty.level()); }

    /** Sound event name suffix, e.g. "rap.trap_3". */
    public static String soundEvent(String mobId, int level) { return "rap." + style(mobId) + "_" + level; }

    /** Playback pitch that turns the loop's base tempo into this mob's tempo. */
    public static float pitch(String mobId, int level) {
        return (float) bpm(mobId, level) / (float) baseBpm(mobId, level);
    }

    public static java.util.Set<String> styles() { return STYLE_SHIFT.keySet(); }
}
