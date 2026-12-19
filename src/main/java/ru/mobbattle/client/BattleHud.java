package ru.mobbattle.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import ru.mobbattle.game.mode.RapRhythm;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

/** Responsive battle HUD; rap lines are revealed in time with the 4/4 delivery. */
@Mod.EventBusSubscriber(modid = "mobbattle", value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class BattleHud {
    private static boolean active;
    private static String opponent = Component.translatable("hud.mobbattle.default_opponent").getString();
    private static String difficulty = Component.translatable("difficulty.mobbattle.level_3").getString();
    private static int difficultyLevel = 3;
    private static String turn = "TURN:1";
    private static int cold;
    private static String task = "";
    private static UUID sessionId;
    private static String mode = "";
    private static List<String> rows = List.of();
    private static int sentenceScore = -1;
    private static String evaluationStatus = "";
    private static String evaluationFeedback = "";
    private static int remainingSeconds;
    private static int rapSlots;
    private static int rapBpm = RapRhythm.bpmForLevel(3);
    private static String grooveMob = "";
    private static long rapStartedAtGameTime;
    private static boolean rapInputOpened;
    private static int round;
    private static String phase = "";
    private static String mobLine = "";
    private static String autoOpenKey = "";

    private BattleHud() { }

    public static void show(String enemy, String level, String currentTurn, int value) {
        opponent = enemy == null || enemy.isBlank()
                ? Component.translatable("hud.mobbattle.default_opponent").getString() : enemy;
        difficultyLevel = parseDifficultyLevel(level);
        difficulty = level != null && level.startsWith("LEVEL_")
                ? Component.translatable("difficulty.mobbattle." + level.toLowerCase(Locale.ROOT)).getString()
                : (level == null || level.isBlank()
                    ? Component.translatable("difficulty.mobbattle.level_3").getString() : level);
        turn = currentTurn == null ? "" : currentTurn;
        cold = "SPEED_TYPING".equals(mode) ? Math.max(0, Math.min(100, value))
                : Math.max(-60, Math.min(30, value));
        active = true;
    }

    private static int parseDifficultyLevel(String value) {
        if (value != null && value.startsWith("LEVEL_")) {
            try {
                return Math.max(1, Math.min(5, Integer.parseInt(value.substring("LEVEL_".length()))));
            } catch (NumberFormatException ignored) {
                return 3;
            }
        }
        return 3;
    }

    public static void hide() {
        resetForDisconnect();
    }

    public static void resetForDisconnect() {
        active = false;
        grooveMob = "";
        RapMusic.stop();
        opponent = Component.translatable("hud.mobbattle.default_opponent").getString();
        difficulty = Component.translatable("difficulty.mobbattle.level_3").getString();
        difficultyLevel = 3;
        turn = "TURN:1";
        cold = 0;
        task = "";
        sessionId = null;
        mode = "";
        rows = List.of();
        sentenceScore = -1;
        evaluationStatus = "";
        evaluationFeedback = "";
        remainingSeconds = 0;
        rapSlots = 0;
        rapBpm = RapRhythm.bpmForLevel(3);
        rapStartedAtGameTime = 0L;
        rapInputOpened = false;
        round = 0;
        phase = "";
        mobLine = "";
        autoOpenKey = "";
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof RapBattleInputScreen || mc.screen instanceof BattleInputScreen) mc.setScreen(null);
    }

    public static boolean isActive() { return active; }
    public static boolean isPvp() { return active && turn != null && turn.startsWith("PVP_"); }

    public static void openInput() {
        if (!active || sessionId == null) return;
        Minecraft mc = Minecraft.getInstance();
        if ("RAP_BATTLE".equals(mode)) {
            if (!isPvp() && !isMobRapPerformanceComplete()) return;
            if (!(mc.screen instanceof RapBattleInputScreen)) {
                rapInputOpened = true;
                mc.setScreen(new RapBattleInputScreen(sessionId, task, rapSlots, rapBpm));
            }
        } else if ("SENTENCE_COMPLETION".equals(mode) || "SPEED_TYPING".equals(mode)) {
            mc.setScreen(new BattleInputScreen(sessionId, mode, task));
        }
    }

    public static void update(UUID id, String battleMode, String enemy, String level, String currentTurn,
                              int coldScore, String taskText, List<String> lines, int score,
                              String status, String feedback, int remaining, int rhythmSlots,
                              int roundNumber, String roundPhase, String mobSays) {
        Minecraft mc = Minecraft.getInstance();
        long now = mc.level == null ? 0L : mc.level.getGameTime();
        boolean newSession = !active || !Objects.equals(sessionId, id);
        boolean firstVerseArrival = "RAP_BATTLE".equals(battleMode)
                && (task == null || task.isBlank()) && taskText != null && !taskText.isBlank();
        if (newSession || firstVerseArrival) {
            rapStartedAtGameTime = now;
            rapInputOpened = false;
        }
        mode = battleMode == null ? "" : battleMode;
        show(enemy, level, currentTurn, coldScore);
        sessionId = id;
        task = taskText == null ? "" : taskText;
        rows = lines == null ? List.of() : List.copyOf(lines);
        sentenceScore = score;
        evaluationStatus = status == null ? "" : status;
        evaluationFeedback = feedback == null ? "" : feedback;
        remainingSeconds = Math.max(0, Math.min(600, remaining));
        rapSlots = Math.max(0, Math.min(8, rhythmSlots));
        boolean mobRap = "RAP_BATTLE".equals(mode) && !isPvp();
        grooveMob = mobRap && enemy != null ? enemy : "";
        rapBpm = grooveMob.isBlank() ? RapRhythm.bpmForLevel(difficultyLevel) : ru.mobbattle.game.mode.RapGroove.bpm(grooveMob, difficultyLevel);
        round = Math.max(0, Math.min(8, roundNumber));
        phase = roundPhase == null ? "" : roundPhase;
        mobLine = mobSays == null ? "" : mobSays;
        if (grooveMob.isBlank() || "FINISHED".equals(phase)) RapMusic.stop(); else RapMusic.sync(grooveMob, difficultyLevel);
        syncInputScreen(mc);
    }

    /** The player's turn opens the input by itself (no Enter) and closes it when the turn ends. */
    private static void syncInputScreen(Minecraft mc) {
        if (mc.player == null) return;
        boolean textMode = "SENTENCE_COMPLETION".equals(mode) || "SPEED_TYPING".equals(mode);
        if (!textMode) return;
        boolean playerTurn = "PLAYER_TURN".equals(phase);
        if (!playerTurn) {
            if (mc.screen instanceof BattleInputScreen) mc.setScreen(null);
            return;
        }
        String key = sessionId + ":" + round;
        boolean unanswered = evaluationStatus.isBlank() || "WAITING_ANSWER".equals(evaluationStatus);
        if (unanswered && mc.screen == null && !key.equals(autoOpenKey)) {
            autoOpenKey = key;
            openInput();
        }
    }

    /** Opens the rap composer after the mob's last line has completed its two-beat bar. */
    public static void clientTick() {
        if (!active || !"RAP_BATTLE".equals(mode) || rapInputOpened) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.screen != null) return;
        if (isPvp() || isMobRapPerformanceComplete()) openInput();
    }

    private static long elapsedRapTicks() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return 0L;
        return Math.max(0L, mc.level.getGameTime() - rapStartedAtGameTime);
    }

    private static List<String> rapLines() {
        if (task == null || task.isBlank()) return List.of();
        String[] parts = task.replace("\r", "").split("\n", -1);
        List<String> result = new ArrayList<>(parts.length);
        for (String part : parts) if (!part.isBlank()) result.add(part.trim());
        return result;
    }

    private static int visibleRapLineCount() {
        return RapRhythm.visibleLineCount(elapsedRapTicks(), rapBpm, rapLines().size());
    }

    private static boolean isMobRapPerformanceComplete() {
        return RapRhythm.isMobPerformanceComplete(elapsedRapTicks(), rapBpm, rapLines().size());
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

    private static String roundLabel() {
        String phaseText = switch (phase) {
            case "MOB_TURN" -> "ХОДИТ МОБ";
            case "PLAYER_TURN" -> "ТВОЙ ХОД";
            case "EVALUATION" -> "ОЦЕНКА";
            case "ROUND_BREAK" -> "ИТОГ РАУНДА";
            case "FINISHED" -> "КОНЕЦ";
            default -> "";
        };
        String roundText = round > 0 ? "РАУНД " + round + "/4" : "";
        return (roundText + (phaseText.isEmpty() ? "" : "  ·  " + phaseText)).strip();
    }

    /** Compact mob-speech panel in the upper-left corner; the scene in the middle stays visible. */
    private static void renderMobLine(GuiGraphics g, Font font, int w) {
        if (mobLine == null || mobLine.isBlank()) return;
        int width = Math.max(120, Math.min(300, w / 3));
        List<net.minecraft.util.FormattedCharSequence> lines = font.split(Component.literal(mobLine), width - 12);
        int shown = Math.min(3, lines.size());
        int height = 8 + shown * 10;
        int left = 8;
        int top = 34;
        g.fill(left, top, left + width, top + height, 0xDD171824);
        g.renderOutline(left, top, width, height, 0xFF8B5FA8);
        for (int i = 0; i < shown; i++) g.drawString(font, lines.get(i), left + 6, top + 5 + i * 10, 0xFFF1D6FF, false);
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

    private static String fitText(Font font, String value, int maxWidth) {
        if (value == null || value.isBlank() || maxWidth <= 0) return "";
        if (font.width(value) <= maxWidth) return value;
        String suffix = "…";
        return font.plainSubstrByWidth(value, Math.max(0, maxWidth - font.width(suffix))) + suffix;
    }

    @SubscribeEvent
    public static void render(RenderGuiOverlayEvent.Post event) {
        if (!active || Minecraft.getInstance().player == null
                || event.getOverlay() != VanillaGuiOverlay.HOTBAR.type()) return;

        Minecraft mc = Minecraft.getInstance();
        Font font = mc.font;
        GuiGraphics g = event.getGuiGraphics();
        int w = event.getWindow().getGuiScaledWidth();
        int h = event.getWindow().getGuiScaledHeight();
        int center = w / 2;

        int headerWidth = Math.max(180, Math.min(540, w - 16));
        int headerLeft = center - headerWidth / 2;
        g.fill(headerLeft, 8, headerLeft + headerWidth, 27, 0xE8171824);
        g.renderOutline(headerLeft, 8, headerWidth, 19, 0xFF59627E);
        String header = ClientNickname.get() + "  VS  " + opponent + "  ·  " + difficulty;
        g.drawCenteredString(font, fitText(font, header, headerWidth - 18), center, 13, 0xFFE9D9FF);
        String timer = String.format(Locale.ROOT, "%02d:%02d", remainingSeconds / 60, remainingSeconds % 60);
        g.drawCenteredString(font, fitText(font, roundLabel() + "  ·  " + timer, headerWidth - 18),
                center, 32, 0xFFB8C6FF);
        renderMobLine(g, font, w);

        boolean compact = w < 420 || h < 220;
        if (compact) renderCompactMeter(g, font, w, 52);
        else renderVerticalMeter(g, font, w, 52);

        if ("RAP_BATTLE".equals(mode)) renderRapPanel(g, font, w, h);
        else renderAnswerPanel(g, font, w, h);
    }

    private static void renderRapPanel(GuiGraphics g, Font font, int w, int h) {
        List<String> verse = rapLines();
        int visible = Math.min(verse.size(), visibleRapLineCount());
        int panelAvailableWidth = (w >= 700 && h >= 300) ? w - 180 : w - 20;
        int panelWidth = Math.max(180, Math.min(620, panelAvailableWidth));
        int left = (w - panelWidth) / 2;
        int availableRows = Math.max(1, (h - 104) / 15);
        int firstVisible = Math.max(0, visible - availableRows);
        int shown = Math.max(1, visible - firstVisible);
        boolean finished = isMobRapPerformanceComplete() || isPvp();
        int panelHeight = 42 + shown * 15 + (evaluationStatus.isBlank() ? 0 : 13);
        int top = Math.max(70, h - panelHeight - 8);
        g.fill(left, top, left + panelWidth, top + panelHeight, 0xEE151824);
        g.renderOutline(left, top, panelWidth, panelHeight, 0xFF646F91);

        g.drawString(font, "4/4  ·  " + rapBpm + " BPM", left + 10, top + 8, 0xFF9CE8F0);
        String progress = finished
                ? Component.translatable("hud.mobbattle.rap_player_turn").getString()
                : Component.translatable("hud.mobbattle.rap_reading", visible, verse.size()).getString();
        g.drawString(font, fitText(font, progress, Math.max(40, panelWidth - 222)),
                left + 112, top + 8, finished ? 0xFFFFD98A : 0xFFE2D5FF);

        int beat = RapRhythm.beatIndex(elapsedRapTicks(), rapBpm);
        int beatStart = left + panelWidth - 94;
        for (int i = 0; i < RapRhythm.BEATS_PER_BAR; i++) {
            int bx = beatStart + i * 21;
            g.fill(bx, top + 7, bx + 15, top + 19, i == beat ? 0xFFFFC45C : 0xFF343A50);
            g.drawCenteredString(font, Integer.toString(i + 1), bx + 7, top + 9,
                    i == beat ? 0xFF171522 : 0xFFDCE4F5);
        }

        for (int i = firstVisible; i < visible; i++) {
            int rowY = top + 28 + (i - firstVisible) * 15;
            boolean current = i == visible - 1 && !finished;
            g.fill(left + 7, rowY - 2, left + panelWidth - 7, rowY + 12,
                    current ? 0xFF293650 : 0xFF202431);
            g.drawString(font, String.format(Locale.ROOT, "%02d", i + 1),
                    left + 12, rowY, current ? 0xFFFFD98A : 0xFF8995B4);
            g.drawString(font, fitText(font, verse.get(i), panelWidth - 56),
                    left + 42, rowY, current ? 0xFFFFFFFF : 0xFFC5CCDE);
            if (current) {
                float progressInBeat = RapRhythm.beatProgress(elapsedRapTicks(), rapBpm);
                int progressWidth = Math.max(1, Math.round((panelWidth - 58) * progressInBeat));
                g.fill(left + 42, rowY + 11, left + 42 + progressWidth, rowY + 12, 0xFFFFC45C);
            }
        }

        if (!evaluationStatus.isBlank()) {
            g.drawString(font, localizeStatus(evaluationStatus), left + 10,
                    top + panelHeight - 13, 0xFF9CE8F0);
        }
    }

    private static void renderAnswerPanel(GuiGraphics g, Font font, int w, int h) {
        int panelAvailableWidth = (w >= 700 && h >= 300) ? w - 180 : w - 20;
        int panelWidth = Math.max(180, Math.min(620, panelAvailableWidth));
        int left = (w - panelWidth) / 2;
        int shownRows = Math.min(4, rows.size());
        boolean hasFeedback = !evaluationFeedback.isBlank();
        boolean hasStatus = !evaluationStatus.isBlank();
        int panelHeight = 36 + shownRows * 20 + (hasStatus ? 13 : 0) + (hasFeedback ? 13 : 0);
        int top = Math.max(70, h - panelHeight - 8);
        g.fill(left, top, left + panelWidth, top + panelHeight, 0xEE151824);
        g.renderOutline(left, top, panelWidth, panelHeight, 0xFF646F91);

        g.drawString(font, fitText(font, task, panelWidth - 20), left + 10, top + 8, 0xFFFFD98A);
        int contentY = top + 25;
        if (hasStatus) {
            g.drawString(font, fitText(font, localizeStatus(evaluationStatus).getString(), panelWidth - 20),
                    left + 10, contentY, 0xFF9CE8F0);
            contentY += 13;
        }
        if (hasFeedback) {
            g.drawString(font, fitText(font, evaluationFeedback, panelWidth - 20),
                    left + 10, contentY, 0xFFD8D8E8);
            contentY += 13;
        }
        for (int i = 0; i < shownRows; i++) {
            String row = rows.get(i);
            int separator = row.indexOf('|');
            String label = separator >= 0 ? row.substring(0, separator) : row;
            String answer = separator >= 0 ? row.substring(separator + 1) : "";
            if ("__WAITING__".equals(answer)) {
                answer = Component.translatable("hud.mobbattle.waiting_opponent_answer").getString();
            }
            int y = contentY + i * 20;
            g.fill(left + 7, y, left + panelWidth - 7, y + 17, 0xFF202431);
            g.drawString(font, fitText(font, label, Math.max(40, panelWidth / 4)),
                    left + 12, y + 4, 0xFFDCEBFF);
            g.drawString(font, fitText(font, answer, Math.max(40, panelWidth * 3 / 4 - 20)),
                    left + panelWidth / 4 + 8, y + 4, 0xFFFFFFFF);
        }
    }

    private static void renderVerticalMeter(GuiGraphics g, Font font, int w, int top) {
        int x = w - 76;
        g.fill(x, top, x + 68, top + 144, 0xE9171824);
        g.renderOutline(x, top, 68, 144, 0xFF626A8A);
        boolean pointsMode = "SPEED_TYPING".equals(mode);
        g.drawCenteredString(font, pointsMode
                ? Component.translatable("hud.mobbattle.points")
                : Component.translatable("hud.mobbattle.cold"), x + 34, top + 8,
                pointsMode ? 0xFFFFD98A : 0xFF83E8FF);
        if (!pointsMode) {
            g.drawCenteredString(font, "ЖАР", x + 34, top + 20, 0xFFFF777F);
        }
        int trackTop = top + 34;
        int trackBottom = top + 112;
        g.fill(x + 27, trackTop, x + 41, trackBottom, 0xFF080B14);
        g.renderOutline(x + 27, trackTop, 14, trackBottom - trackTop, 0xFF9BAAC5);
        int fillHeight = pointsMode ? (int) (cold / 100.0 * 74) : (int) ((cold + 60) / 90.0 * 74);
        g.fill(x + 29, trackBottom - 2 - fillHeight, x + 39, trackBottom - 2,
                pointsMode ? 0xFFFFC45C : (cold >= 0 ? 0xFFFF777F : 0xFF75D9E8));
        String value = pointsMode ? cold + "/100" : (cold > 0 ? "+" : "") + cold + "°";
        g.drawCenteredString(font, value, x + 34, top + 117, 0xFFFFFFFF);
        if (!pointsMode) g.drawCenteredString(font, "ХОЛОД", x + 34, top + 129, 0xFF75D9E8);
    }

    private static void renderCompactMeter(GuiGraphics g, Font font, int w, int top) {
        boolean pointsMode = "SPEED_TYPING".equals(mode);
        String label = pointsMode
                ? Component.translatable("hud.mobbattle.points").getString()
                : Component.translatable("hud.mobbattle.cold").getString();
        String value = pointsMode ? cold + "/100" : (cold > 0 ? "+" : "") + cold + "°";
        g.drawString(font, label + "  " + value, 12, top, pointsMode ? 0xFFFFD98A : 0xFF83E8FF);
        int x = 12;
        int y = top + 12;
        int width = Math.max(40, w - 24);
        g.fill(x, y, x + width, y + 6, 0xFF171B29);
        g.renderOutline(x, y, width, 6, 0xFF68728F);
        float fraction = pointsMode ? cold / 100.0f : (cold + 60) / 90.0f;
        int fillWidth = Math.round((width - 2) * Math.max(0.0f, Math.min(1.0f, fraction)));
        if (fillWidth > 0) {
            g.fill(x + 1, y + 1, x + 1 + fillWidth, y + 5,
                    pointsMode ? 0xFFFFC45C : (cold >= 0 ? 0xFFFF777F : 0xFF75D9E8));
        }
    }
}
