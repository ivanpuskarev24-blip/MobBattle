package ru.mobbattle.ai;

import ru.mobbattle.config.MobBattleConfig;

import java.util.ArrayList;
import java.util.List;

/**
 * Server-wide AI judge settings. Values come from the server config (set from the in-game setup screen by the
 * server owner or an operator) and fall back to the MOBBATTLE_AI_* environment variables of a dedicated server.
 */
public final class AiRuntimeSettings {
    private AiRuntimeSettings() {}

    private static volatile String testEndpoint;
    private static volatile String testKey;

    public static String endpoint() {
        String configured = read(true, "");
        if (!configured.isBlank()) return configured.trim();
        String env = System.getenv("MOBBATTLE_AI_ENDPOINT");
        if (env != null && !env.isBlank()) return env;
        if (testEndpoint != null) return testEndpoint;
        // A key without an address means the default OpenAI endpoint.
        return keys().isEmpty() ? "" : "https://api.openai.com/v1/chat/completions";
    }

    public static String model() {
        try { String v = MobBattleConfig.AI_MODEL.get(); if (!v.isBlank()) return v.trim(); }
        catch (IllegalStateException ignored) { }
        return System.getenv().getOrDefault("MOBBATTLE_AI_MODEL", "gpt-4o-mini");
    }

    /** Keys in rotation order. A local model may legitimately have none: then configured() is decided by the endpoint. */
    public static List<String> keys() {
        List<String> keys = new ArrayList<>();
        try { String v = MobBattleConfig.AI_API_KEY.get(); if (!v.isBlank()) keys.add(v.trim()); }
        catch (IllegalStateException ignored) { }
        if (keys.isEmpty() && testKey != null) keys.add(testKey);
        if (keys.isEmpty()) {
            for (String name : new String[]{"MOBBATTLE_AI_API_KEYS", "MOBBATTLE_AI_API_KEY"}) {
                String env = System.getenv(name);
                if (env == null) continue;
                for (String part : env.split("[,;\\s]+")) if (!part.isBlank()) keys.add(part.trim());
            }
        }
        return keys;
    }

    public static JudgeTier tier() {
        try { return JudgeTier.parse(MobBattleConfig.JUDGE_TIER.get()); }
        catch (IllegalStateException notLoaded) { return JudgeTier.FAST; }
    }

    public static boolean skipped() {
        try { return MobBattleConfig.AI_SETUP_SKIPPED.get(); }
        catch (IllegalStateException notLoaded) { return false; }
    }

    /** True when an AI endpoint is available: a cloud endpoint needs a key, a local one (loopback/LAN) does not. */
    public static boolean configured() {
        String endpoint = endpoint();
        if (endpoint.isBlank()) return false;
        if (!keys().isEmpty()) return true;
        return isLocalEndpoint(endpoint);
    }

    public static boolean isLocal(String endpoint) { return isLocalEndpoint(endpoint); }

    static boolean isLocalEndpoint(String endpoint) {
        String e = endpoint.toLowerCase(java.util.Locale.ROOT);
        return e.startsWith("http://localhost") || e.startsWith("http://127.") || e.startsWith("http://[::1]")
                || e.startsWith("http://192.168.") || e.startsWith("http://10.");
    }

    /** The tier that is really in force: without a working AI the judge is always the local FAST one. */
    public static JudgeTier effectiveTier() {
        return configured() ? tier() : JudgeTier.FAST;
    }

    public static void update(String endpoint, String model, String key, JudgeTier tier, boolean skipped) {
        MobBattleConfig.AI_ENDPOINT.set(endpoint == null ? "" : endpoint.trim());
        MobBattleConfig.AI_MODEL.set(model == null ? "" : model.trim());
        MobBattleConfig.AI_API_KEY.set(key == null ? "" : key.trim());
        MobBattleConfig.JUDGE_TIER.set((tier == null ? JudgeTier.FAST : tier).name());
        MobBattleConfig.AI_SETUP_SKIPPED.set(skipped);
        MobBattleConfig.SPEC.save();
    }

    private static String read(boolean endpoint, String fallback) {
        try { return MobBattleConfig.AI_ENDPOINT.get(); }
        catch (IllegalStateException notLoaded) { return fallback; }
    }

    /** Test hook: configure without Forge config. */
    public static void setForTests(String endpoint, String key) { testEndpoint = endpoint; testKey = key; }
}
