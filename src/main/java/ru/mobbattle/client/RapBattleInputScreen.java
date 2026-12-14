package ru.mobbattle.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import ru.mobbattle.game.mode.RapRhythm;
import ru.mobbattle.network.BattleNetwork;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Rap composer with one word per beat and an animated 4/4 metronome. */
public final class RapBattleInputScreen extends Screen {
    private final UUID sessionId;
    private final String opponentVerse;
    private final int rhythmSlots;
    private final int bpm;
    private final long startedAtGameTime;
    private final List<EditBox> slots = new ArrayList<>();
    private String error = "";

    public RapBattleInputScreen(UUID sessionId, String opponentVerse, int rhythmSlots, int bpm) {
        super(Component.translatable("screen.mobbattle.rap"));
        this.sessionId = sessionId;
        this.opponentVerse = opponentVerse == null ? "" : opponentVerse;
        this.rhythmSlots = Math.max(4, Math.min(8, rhythmSlots));
        this.bpm = Math.max(60, Math.min(160, bpm));
        Minecraft mc = Minecraft.getInstance();
        this.startedAtGameTime = mc.level == null ? 0L : mc.level.getGameTime();
    }

    private int panelWidth() {
        return Math.max(220, Math.min(390, width - 20));
    }

    private int visibleVerseLines(int textWidth) {
        int total = Math.max(1, font.split(Component.literal(opponentVerse), Math.max(100, textWidth)).size());
        int reserved = 34 + 30 + rhythmSlots * 18 + 44 + 8;
        int heightLimit = Math.max(1, (height - reserved) / 10);
        return Math.min(total, heightLimit);
    }

    private int panelHeight(int visibleLines) {
        return 34 + visibleLines * 10 + 30 + rhythmSlots * 18 + 44;
    }

    private int panelTop(int visibleLines) {
        return Math.max(4, (height - panelHeight(visibleLines)) / 2);
    }

    private int inputTop(int top, int visibleLines) {
        return top + 34 + visibleLines * 10 + 30;
    }

    private long elapsedTicks() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return 0L;
        return Math.max(0L, mc.level.getGameTime() - startedAtGameTime);
    }

    @Override
    protected void init() {
        slots.clear();
        int center = width / 2;
        int panelWidth = panelWidth();
        int visibleLines = visibleVerseLines(panelWidth - 24);
        int top = panelTop(visibleLines);
        int inputTop = inputTop(top, visibleLines);
        int rowWidth = Math.max(190, Math.min(340, panelWidth - 28));
        int labelWidth = 34;
        int fieldWidth = Math.max(100, rowWidth - labelWidth - 8);
        int rowHeight = 18;

        for (int i = 0; i < rhythmSlots; i++) {
            EditBox box = new EditBox(font, center - rowWidth / 2 + labelWidth + 8,
                    inputTop + i * rowHeight, fieldWidth, 16,
                    Component.translatable("screen.mobbattle.rap.word", i + 1));
            box.setMaxLength(48);
            box.setHint(Component.translatable("screen.mobbattle.rap.position", i + 1));
            slots.add(box);
            addRenderableWidget(box);
        }

        addRenderableWidget(Button.builder(Component.translatable("button.mobbattle.submit_rap"), button -> submit())
                .bounds(center - 75, inputTop + rhythmSlots * rowHeight + 4, 150, 18).build());
        setInitialFocus(slots.get(0));
    }

    private void submit() {
        List<String> words = new ArrayList<>();
        for (EditBox box : slots) {
            String word = box.getValue().trim();
            if (word.isBlank() || word.matches(".*\\s+.*")) {
                error = Component.translatable("screen.mobbattle.rap.validation.one_word").getString();
                return;
            }
            words.add(word);
        }
        BattleNetwork.submitAnswer(sessionId, String.join(" ", words));
        minecraft.setScreen(null);
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 256) return true;
        if (keyCode == 257 || keyCode == 335) {
            submit();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        int center = width / 2;
        int panelWidth = panelWidth();
        int left = center - panelWidth / 2;
        int visibleLines = visibleVerseLines(panelWidth - 24);
        int top = panelTop(visibleLines);
        int bottom = top + panelHeight(visibleLines);
        int inputTop = inputTop(top, visibleLines);
        int rowHeight = 18;

        graphics.fill(left, top, left + panelWidth, bottom, 0xF0171824);
        graphics.renderOutline(left, top, panelWidth, bottom - top, 0xFF9B6BC5);
        graphics.drawCenteredString(font, Component.translatable("screen.mobbattle.rap.heading"),
                center, top + 8, 0xFFE0B5FF);
        graphics.drawString(font, Component.translatable("screen.mobbattle.rap.opponent_verse"),
                left + 12, top + 25, 0xFFFFD98A);

        List<FormattedCharSequence> verseLines = font.split(Component.literal(opponentVerse), panelWidth - 24);
        for (int i = 0; i < Math.min(visibleLines, verseLines.size()); i++) {
            graphics.drawString(font, verseLines.get(i), left + 12, top + 36 + i * 10, 0xFFE5E7F5);
        }

        int rhythmY = top + 34 + visibleLines * 10 + 2;
        graphics.drawString(font, Component.translatable("screen.mobbattle.rap.tempo", bpm),
                left + 12, rhythmY, 0xFF9CE8F0);
        int activeBeat = RapRhythm.beatIndex(elapsedTicks(), bpm);
        int beatX = left + panelWidth - 108;
        for (int i = 0; i < RapRhythm.BEATS_PER_BAR; i++) {
            int x = beatX + i * 23;
            graphics.fill(x, rhythmY - 2, x + 18, rhythmY + 10,
                    i == activeBeat ? 0xFFFFC45C : 0xFF343A50);
            graphics.drawCenteredString(font, Integer.toString(i + 1), x + 9, rhythmY,
                    i == activeBeat ? 0xFF171522 : 0xFFDCE4F5);
        }

        graphics.drawString(font, Component.translatable("screen.mobbattle.rap.rhythm_slots"),
                left + 12, inputTop - 13, 0xFFFFD98A);
        for (int i = 0; i < slots.size(); i++) {
            int beat = (i % RapRhythm.BEATS_PER_BAR) + 1;
            graphics.drawString(font, String.format("%02d · %d", i + 1, beat),
                    center - Math.min(340, panelWidth - 28) / 2, inputTop + i * rowHeight + 4, 0xFFB7A7D8);
        }

        if (!error.isBlank()) {
            graphics.drawCenteredString(font, error, center, bottom - 13, 0xFFFF7777);
        }
        super.render(graphics, mouseX, mouseY, partialTick);
    }
}
