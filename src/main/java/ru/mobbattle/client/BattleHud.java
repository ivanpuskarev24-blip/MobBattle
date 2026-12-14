package ru.mobbattle.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Pixel-panel HUD renderer, shown when a battle state is activated by the future S2C battle sync. */
@Mod.EventBusSubscriber(modid = "mobbattle", value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class BattleHud {
    private static boolean active;
    private static String opponent = Component.translatable("hud.mobbattle.default_opponent").getString();
    private static String difficulty = Component.translatable("difficulty.mobbattle.level_3").getString();
    private static String turn = "TURN:1";
    private static int cold = 0;
    private static String task = "";
    private static java.util.UUID sessionId;
    private static String mode = "";
    private static java.util.List<String> rows = java.util.List.of();
    private static int sentenceScore = -1;
    private static String evaluationStatus = "";
    private static String evaluationFeedback = "";
    private static int remainingSeconds = 0;
    private static int rapSlots = 0;

    private BattleHud() {}
    public static void show(String enemy, String level, String currentTurn, int value) {
        opponent = enemy;
        difficulty = level != null && level.startsWith("LEVEL_")
                ? Component.translatable("difficulty.mobbattle." + level.toLowerCase(java.util.Locale.ROOT)).getString()
                : level;
        turn = currentTurn;
        cold = "SPEED_TYPING".equals(mode) ? Math.max(0, Math.min(100, value))
                : Math.max(-60, Math.min(30, value));
        active = true;
    }
    public static void hide() { resetForDisconnect(); }
    public static void resetForDisconnect() {
        active = false;
        opponent = Component.translatable("hud.mobbattle.default_opponent").getString();
        difficulty = Component.translatable("difficulty.mobbattle.level_3").getString();
        turn = "TURN:1";
        cold = 0;
        task = "";
        sessionId = null;
        mode = "";
        rows = java.util.List.of();
        sentenceScore = -1;
        evaluationStatus = "";
        evaluationFeedback = "";
        remainingSeconds = 0;
        rapSlots = 0;
    }
    public static boolean isActive() { return active; }
    public static boolean isPvp() { return active && turn != null && turn.startsWith("PVP_"); }
    /** Requests a voluntary leave; the server remains authoritative and validates membership. */
    public static void leaveBattle() {
        if (!active || sessionId == null) return;
        ru.mobbattle.network.BattleNetwork.leaveBattle(sessionId);
    }
    public static void openInput() {
        if (active && sessionId != null) {
            if ("RAP_BATTLE".equals(mode)) {
                Minecraft.getInstance().setScreen(new RapBattleInputScreen(sessionId, task, rapSlots));
            } else if ("SENTENCE_COMPLETION".equals(mode) || "SPEED_TYPING".equals(mode)) {
                Minecraft.getInstance().setScreen(new BattleInputScreen(sessionId, mode, task));
            }
        }
    }
    public static void update(java.util.UUID id, String battleMode, String enemy, String level, String currentTurn,
                              int coldScore, String taskText, java.util.List<String> lines, int score,
                              String status, String feedback, int remaining, int rhythmSlots) {
        mode = battleMode == null ? "" : battleMode;
        show(enemy, level, currentTurn, coldScore);
        sessionId = id;
        task = taskText == null ? "" : taskText;
        rows = lines == null ? java.util.List.of() : java.util.List.copyOf(lines);
        sentenceScore = score;
        evaluationStatus = status == null ? "" : status;
        evaluationFeedback = feedback == null ? "" : feedback;
        remainingSeconds = Math.max(0, Math.min(600, remaining));
        rapSlots = Math.max(0, Math.min(8, rhythmSlots));
    }

    private static Component localizeStatus(String value) {
        if (value == null || value.isBlank()) return Component.empty();
        if (value.equals("AI_EVALUATING")) return Component.translatable("hud.mobbattle.ai_evaluating");
        if (value.equals("RAP_EVALUATING")) return Component.translatable("hud.mobbattle.rap_evaluating");
        if (value.equals("AI_ERROR")) return Component.translatable("hud.mobbattle.ai_error");
        if (value.equals("RAP_ERROR")) return Component.translatable("hud.mobbattle.rap_error");
        if (value.startsWith("AI_SCORE:")) return Component.translatable("hud.mobbattle.ai_score", value.substring("AI_SCORE:".length()));
        if (value.startsWith("RAP_SCORE:")) return Component.translatable("hud.mobbattle.rap_score", value.substring("RAP_SCORE:".length()));
        if (value.startsWith("SCORE:")) return Component.translatable("hud.mobbattle.score", value.substring("SCORE:".length()));
        if (value.equals("WAITING_SCORE")) return Component.translatable("hud.mobbattle.waiting_score");
        if (value.equals("WAITING_ANSWER")) return Component.translatable("hud.mobbattle.waiting_answer");
        return Component.literal(value);
    }

    private static String localizeTurn(String value) {
        if (value == null) return "";
        if (value.startsWith("TURN:")) {
            return Component.translatable("hud.mobbattle.turn", value.substring("TURN:".length())).getString();
        }
        if (value.equals("PVP_EVALUATION")) {
            return Component.translatable("hud.mobbattle.pvp_turn", Component.translatable("hud.mobbattle.pvp_evaluation")).getString();
        }
        if (value.equals("PVP_ONE_ON_ONE")) {
            return Component.translatable("hud.mobbattle.pvp_turn", Component.translatable("hud.mobbattle.pvp_one_on_one")).getString();
        }
        return value;
    }

    @SubscribeEvent
    public static void render(RenderGuiOverlayEvent.Post event) {
        if (!active || Minecraft.getInstance().player == null) return;
        GuiGraphics g = event.getGuiGraphics();
        int w = event.getWindow().getGuiScaledWidth();
        int h = event.getWindow().getGuiScaledHeight();
        int left = w / 2 - 170, top = h - 112;
        // Header strip and turn label
        g.fill(w / 2 - 145, 8, w / 2 + 145, 25, 0xD91A1A27);
        g.renderOutline(w / 2 - 145, 8, 290, 17, 0xFF555D7C);
        g.drawCenteredString(Minecraft.getInstance().font,
                ClientNickname.get() + "  VS  " + opponent + " · " + difficulty,
                w / 2, 13, 0xFFE8D8FF);
        g.drawCenteredString(Minecraft.getInstance().font, localizeTurn(turn) + " · " + String.format(java.util.Locale.ROOT, "%02d:%02d", remainingSeconds / 60, remainingSeconds % 60), w / 2, 31, 0xFF9CAEFF);
        g.drawCenteredString(Minecraft.getInstance().font, "RAP_BATTLE".equals(mode)
                ? Component.translatable("hud.mobbattle.enter_rap", rapSlots)
                : Component.translatable("hud.mobbattle.enter_answer"),
                w / 2, 43, 0xFFB7A7D8);
        // Task prompt panel above the participant response rows.
        g.fill(left, top - 59, left + 340, top - 5, 0xE8171824);
        g.renderOutline(left, top - 59, 340, 54, 0xFF606887);
        if ("RAP_BATTLE".equals(mode)) {
            java.util.List<net.minecraft.util.FormattedCharSequence> verse = Minecraft.getInstance().font.split(
                    net.minecraft.network.chat.Component.literal(task), 324);
            for (int i = 0; i < Math.min(3, verse.size()); i++) {
                g.drawString(Minecraft.getInstance().font, verse.get(i), left + 8, top - 50 + i * 11, 0xFFFFD98A);
            }
            if (!evaluationStatus.isBlank()) g.drawString(Minecraft.getInstance().font, localizeStatus(evaluationStatus),
                    left + 8, top - 16, 0xFF9CE8F0);
        } else {
            String visibleTask = task.length() > 54 ? task.substring(0, 53) + "…" : task;
            g.drawString(Minecraft.getInstance().font, visibleTask, left + 8, top - 48, 0xFFFFD98A);
            if (!evaluationStatus.isBlank()) {
                g.drawString(Minecraft.getInstance().font, localizeStatus(evaluationStatus), left + 8, top - 32, 0xFF9CE8F0);
            }
            if (!evaluationFeedback.isBlank()) {
                String feedback = evaluationFeedback.length() > 48 ? evaluationFeedback.substring(0, 47) + "…" : evaluationFeedback;
                g.drawString(Minecraft.getInstance().font, feedback, left + 8, top - 17, 0xFFD8D8E8);
            }
        }
        // Battle lines panel
        g.fill(left, top, left + 340, top + 92, 0xE8171824);
        g.renderOutline(left, top, 340, 92, 0xFF606887);
        for (int i = 0; i < 4; i++) {
            int y = top + 5 + i * 21;
            g.fill(left + 5, y, left + 335, y + 18, i == 0 ? 0xFF25334B : 0xFF20212E);
            g.fill(left + 190, y, left + 333, y + 18, i < 2 ? 0xFFC28AF0 : 0xFFFF7777);
            String line = i < rows.size() ? rows.get(i) : "";
            String label = line.contains("|") ? line.substring(0, line.indexOf('|')) : (i == 0 ? ClientNickname.get() : "—");
            String answer = line.contains("|") ? line.substring(line.indexOf('|') + 1) : "";
            if ("__WAITING__".equals(answer)) answer = Component.translatable("hud.mobbattle.waiting_opponent_answer").getString();
            g.drawString(Minecraft.getInstance().font, label, left + 13, y + 5, 0xFFDCEBFF);
            g.drawString(Minecraft.getInstance().font, answer, left + 195, y + 5, 0xFF171522, false);
        }
        // Mode 2 is measured in points, not thermometer degrees. Modes 1 and 3 use -60..+30°.
        int x = w - 76;
        g.fill(x, 8, w - 8, 165, 0xE9171824);
        g.renderOutline(x, 8, 68, 157, 0xFF626A8A);
        boolean pointsMode = "SPEED_TYPING".equals(mode);
        g.drawCenteredString(Minecraft.getInstance().font, pointsMode ? Component.translatable("hud.mobbattle.points") : Component.translatable("hud.mobbattle.cold"),
                x + 34, 17, pointsMode ? 0xFFFFD98A : 0xFF83E8FF);
        int trackTop = 42, trackBottom = 132;
        g.fill(x + 27, trackTop, x + 41, trackBottom, 0xFF080B14);
        g.renderOutline(x + 27, trackTop, 14, 90, 0xFF9BAAC5);
        int fillHeight = pointsMode ? (int) (cold / 100.0 * 86) : (int) ((cold + 60) / 90.0 * 86);
        g.fill(x + 29, trackBottom - 2 - fillHeight, x + 39, trackBottom - 2,
                pointsMode ? 0xFFFFC45C : (cold >= 0 ? 0xFFFF777F : 0xFF75D9E8));
        g.drawCenteredString(Minecraft.getInstance().font,
                pointsMode ? cold + "/100" : (cold > 0 ? "+" : "") + cold + "°",
                x + 34, 140, 0xFFFFFFFF);
    }
}
