package ru.mobbattle.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import ru.mobbattle.network.BattleNetwork;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Dedicated rap-battle composer: one word is entered for each rhythm position. */
public final class RapBattleInputScreen extends Screen {
    private final UUID sessionId;
    private final String opponentVerse;
    private final int rhythmSlots;
    private final List<EditBox> slots = new ArrayList<>();
    private String error = "";

    public RapBattleInputScreen(UUID sessionId, String opponentVerse, int rhythmSlots) {
        super(Component.translatable("screen.mobbattle.rap"));
        this.sessionId = sessionId;
        this.opponentVerse = opponentVerse == null ? "" : opponentVerse;
        this.rhythmSlots = Math.max(4, Math.min(8, rhythmSlots));
    }

    @Override
    protected void init() {
        slots.clear();
        int center = width / 2;
        int visibleLines = visibleVerseLines(Math.min(346, width - 44));
        int panelHeight = 30 + visibleLines * 10 + 10 + rhythmSlots * 18 + 68;
        int top = Math.max(4, (height - panelHeight) / 2);
        int inputTop = top + 30 + visibleLines * 10 + 10;
        int rowWidth = Math.min(320, width - 36);
        int labelWidth = 28;
        int fieldWidth = Math.max(90, rowWidth - labelWidth - 8);
        for (int i = 0; i < rhythmSlots; i++) {
            EditBox box = new EditBox(font, center - rowWidth / 2 + labelWidth + 8,
                    inputTop + i * 18, fieldWidth, 16, Component.translatable("screen.mobbattle.rap.word", i + 1));
            box.setMaxLength(48);
            box.setHint(Component.translatable("screen.mobbattle.rap.position", i + 1));
            slots.add(box);
            addRenderableWidget(box);
        }
        addRenderableWidget(Button.builder(Component.translatable("button.mobbattle.submit_rap"), button -> submit())
                .bounds(center - 75, inputTop + rhythmSlots * 18 + 3, 150, 18).build());
        if (!BattleHud.isPvp()) {
            addRenderableWidget(Button.builder(Component.translatable("button.mobbattle.leave"), button -> leaveBattle())
                    .bounds(center - 75, inputTop + rhythmSlots * 18 + 25, 150, 18).build());
        }
        setInitialFocus(slots.get(0));
    }

    private int visibleVerseLines(int textWidth) {
        int total = Math.max(1, font.split(Component.literal(opponentVerse), Math.max(100, textWidth)).size());
        int available = Math.max(2, (height - rhythmSlots * 18 - 68) / 10);
        return Math.min(total, available);
    }

    private void leaveBattle() {
        BattleNetwork.leaveBattle(sessionId);
        onClose();
    }

    private void submit() {
        List<String> words = new ArrayList<>();
        for (int i = 0; i < slots.size(); i++) {
            String word = slots.get(i).getValue().trim();
            if (word.isBlank() || word.matches(".*\\s+.*")) {
                error = Component.translatable("screen.mobbattle.rap.validation.one_word").getString();
                return;
            }
            words.add(word);
        }
        BattleNetwork.submitAnswer(sessionId, String.join(" ", words));
        onClose();
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 256) { onClose(); return true; }
        if (keyCode == 257 || keyCode == 335) { submit(); return true; }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void onClose() { minecraft.setScreen(null); }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        int center = width / 2;
        int visibleLines = visibleVerseLines(Math.min(346, width - 44));
        int panelHeight = 30 + visibleLines * 10 + 10 + rhythmSlots * 18 + 68;
        int top = Math.max(4, (height - panelHeight) / 2);
        int bottom = top + panelHeight;
        int panelWidth = Math.min(370, width - 20);
        graphics.fill(center - panelWidth / 2, top, center + panelWidth / 2, bottom, 0xF0171824);
        graphics.renderOutline(center - panelWidth / 2, top, panelWidth, bottom - top, 0xFF9B6BC5);
        graphics.drawCenteredString(font, Component.translatable("screen.mobbattle.rap.heading"), center, top + 9, 0xFFE0B5FF);
        graphics.drawString(font, Component.translatable("screen.mobbattle.rap.opponent_verse"), center - panelWidth / 2 + 12, top + 26, 0xFFFFD98A);
        List<FormattedCharSequence> verseLines = font.split(Component.literal(opponentVerse), panelWidth - 24);
        for (int i = 0; i < Math.min(visibleLines, verseLines.size()); i++) {
            graphics.drawString(font, verseLines.get(i), center - panelWidth / 2 + 12, top + 39 + i * 10, 0xFFE5E7F5);
        }
        int labelY = top + 30 + visibleLines * 10 + 10;
        graphics.drawString(font, Component.translatable("screen.mobbattle.rap.rhythm_slots"), center - panelWidth / 2 + 12,
                labelY - 10, 0xFF9CE8F0);
        for (int i = 0; i < slots.size(); i++) {
            graphics.drawString(font, String.format("%02d", i + 1), center - panelWidth / 2 + 12,
                    labelY + i * 18 + 4, 0xFFB7A7D8);
        }
        if (!error.isBlank()) graphics.drawCenteredString(font, error, center, bottom - 14, 0xFFFF7777);
        super.render(graphics, mouseX, mouseY, partialTick);
    }
}
