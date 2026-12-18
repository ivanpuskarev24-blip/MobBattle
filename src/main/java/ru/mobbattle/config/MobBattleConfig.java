package ru.mobbattle.config;

import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;

public final class MobBattleConfig {
    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();
    public static final ForgeConfigSpec.IntValue WINS_TO_MASTER;
    public static final ForgeConfigSpec.IntValue BATTLE_TIME_SECONDS;
    public static final ForgeConfigSpec.IntValue MOB_BASE_SCORE;
    public static final ForgeConfigSpec.BooleanValue SENTENCE_MODE;
    public static final ForgeConfigSpec.BooleanValue TYPING_MODE;
    public static final ForgeConfigSpec.BooleanValue RAP_MODE;
    public static final ForgeConfigSpec.DoubleValue AUTO_DEFEAT_RADIUS;
    public static final ForgeConfigSpec.DoubleValue CHALLENGE_RADIUS;
    public static final ForgeConfigSpec.IntValue CHALLENGE_COOLDOWN_SECONDS;
    public static final ForgeConfigSpec.ConfigValue<String> AI_ENDPOINT;
    public static final ForgeConfigSpec.ConfigValue<String> AI_MODEL;
    public static final ForgeConfigSpec.ConfigValue<String> AI_API_KEY;
    public static final ForgeConfigSpec.ConfigValue<String> JUDGE_TIER;
    public static final ForgeConfigSpec.BooleanValue AI_SETUP_SKIPPED;
    public static final ForgeConfigSpec SPEC;

    static {
        BUILDER.push("general");
        WINS_TO_MASTER = BUILDER.comment("Wins needed to master a mob type").defineInRange("winsToMaster", 5, 1, 100);
        BATTLE_TIME_SECONDS = BUILDER.comment("Default battle time limit").defineInRange("battleTimeSeconds", 90, 15, 600);
        MOB_BASE_SCORE = BUILDER.comment("Default mob score used when the battle timer expires").defineInRange("mobBaseScore", 50, 0, 100);
        SENTENCE_MODE = BUILDER.define("sentenceModeEnabled", true);
        TYPING_MODE = BUILDER.define("typingModeEnabled", true);
        RAP_MODE = BUILDER.define("rapModeEnabled", true);
        AUTO_DEFEAT_RADIUS = BUILDER.comment("Radius in blocks for automatic defeat of mastered hostile mobs")
                .defineInRange("autoDefeatRadius", 8.0D, 1.0D, 32.0D);
        CHALLENGE_RADIUS = BUILDER.comment("Radius in blocks in which hostile mobs can challenge a free player")
                .defineInRange("challengeRadius", 6.0D, 2.0D, 24.0D);
        CHALLENGE_COOLDOWN_SECONDS = BUILDER.comment("Minimum delay before the same mob can challenge again")
                .defineInRange("challengeCooldownSeconds", 30, 5, 600);
        BUILDER.pop();
        BUILDER.push("judge");
        AI_ENDPOINT = BUILDER.comment("OpenAI-compatible chat completions URL (also works with a local server, e.g. http://127.0.0.1:11434/v1/chat/completions)")
                .define("aiEndpoint", "");
        AI_MODEL = BUILDER.define("aiModel", "");
        AI_API_KEY = BUILDER.comment("API key of the AI judge. Empty for a local model without a key. Stored in plain text on the server.")
                .define("aiApiKey", "");
        JUDGE_TIER = BUILDER.comment("FAST (local, no tokens), ACCURATE (one AI call), SUPER (two AI calls + local, median)")
                .define("judgeTier", "FAST");
        AI_SETUP_SKIPPED = BUILDER.comment("The AI setup step was skipped: scores are approximate local scores")
                .define("aiSetupSkipped", false);
        BUILDER.pop();
        SPEC = BUILDER.build();
    }

    /**
     * Reads the configured battle duration. Forge config values are unavailable until
     * the SERVER config has loaded; callers that run in isolated tests or during early
     * lifecycle setup receive the same documented default as the config declaration.
     */
    public static int battleTimeSeconds() {
        try {
            return BATTLE_TIME_SECONDS.get();
        } catch (IllegalStateException notLoadedYet) {
            return 90;
        }
    }

    public static void register() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, SPEC);
    }

    private MobBattleConfig() {}
}
