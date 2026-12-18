package ru.mobbattle.ai;

/** How much the server spends on judging one answer. */
public enum JudgeTier {
    /** Local deterministic judge only. No network, no tokens. */
    FAST("Быстрый судья", "локальная проверка, без ИИ и токенов", 0),
    /** Local gates reject junk for free; one compact AI call for a plausible answer. */
    ACCURATE("Точный судья", "один запрос к ИИ на ответ", 1),
    /** Local judge plus two independent AI calls; the median score decides. */
    SUPER("Супер-точный судья", "два запроса к ИИ + локальная проверка, берётся медиана", 2);

    private final String title;
    private final String description;
    private final int aiCalls;

    JudgeTier(String title, String description, int aiCalls) {
        this.title = title;
        this.description = description;
        this.aiCalls = aiCalls;
    }

    public String title() { return title; }
    public String description() { return description; }
    public int aiCalls() { return aiCalls; }

    public static JudgeTier parse(String value) {
        try { return value == null ? FAST : valueOf(value.trim().toUpperCase(java.util.Locale.ROOT)); }
        catch (IllegalArgumentException ignored) { return FAST; }
    }

    public JudgeTier next() { return values()[(ordinal() + 1) % values().length]; }
}
