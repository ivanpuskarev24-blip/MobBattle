package ru.mobbattle.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.TextColor;
import net.minecraft.util.FormattedCharSequence;
import ru.mobbattle.game.mode.TypingFeedback;
import ru.mobbattle.network.BattleNetwork;

import java.util.List;
import java.util.UUID;

/** Small text-entry screen for the two text-based battle modes. */
public final class BattleInputScreen extends Screen {
    private final UUID sessionId;
    private final String mode;
    private final String prompt;
    private EditBox answer;
    private long openedAtMillis;

    public BattleInputScreen(UUID sessionId, String mode, String prompt) {
        super(Component.translatable("screen.mobbattle.answer"));
        this.sessionId = sessionId;
        this.mode = mode;
        this.prompt = prompt == null ? "" : prompt;
    }

    @Override
    protected void init() {
        openedAtMillis = System.currentTimeMillis();
        int center = width / 2;
        int top = height / 2 - 100;
        answer = new EditBox(font, center - 155, top + 132, 310, 22, Component.translatable("screen.mobbattle.answer.placeholder"));
        answer.setMaxLength(512);
        answer.setValue("");
        addRenderableWidget(answer);
        addRenderableWidget(Button.builder(Component.translatable("button.mobbattle.submit"), button -> submit())
                .bounds(center - 65, top + 163, 130, 20).build());
        if (!BattleHud.isPvp()) {
            addRenderableWidget(Button.builder(Component.translatable("button.mobbattle.leave"), button -> leaveBattle())
                    .bounds(center - 75, top + 188, 150, 20).build());
        }
        setInitialFocus(answer);
    }

    private void leaveBattle() {
        BattleNetwork.leaveBattle(sessionId);
        onClose();
    }

    private void submit() {
        String value = answer.getValue();
        if ("SENTENCE_COMPLETION".equals(mode)) value = value.strip();
        if (value.isBlank()) return;
        BattleNetwork.submitAnswer(sessionId, value);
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
        int top = height / 2 - 100;
        graphics.fill(center - 175, top, center + 175, top + 230, 0xF0171824);
        graphics.renderOutline(center - 175, top, 350, 230, 0xFF77709C);
        graphics.drawCenteredString(font, Component.translatable("screen.mobbattle.answer.heading"), center, top + 10, 0xFFE0B5FF);
        String heading = "SENTENCE_COMPLETION".equals(mode)
                ? Component.translatable("screen.mobbattle.answer.sentence_instruction").getString()
                : Component.translatable("screen.mobbattle.answer.typing_instruction").getString();
        graphics.drawCenteredString(font, heading, center, top + 28, 0xFFE5E7F5);

        Component promptComponent = "SPEED_TYPING".equals(mode) ? coloredTypingPrompt() : Component.literal(prompt);
        List<FormattedCharSequence> promptLines = font.split(promptComponent, 314);
        int promptY = top + 48;
        int visibleLines = Math.min(5, promptLines.size());
        for (int i = 0; i < visibleLines; i++) {
            graphics.drawString(font, promptLines.get(i), center - 157, promptY + i * 10,
                    "SPEED_TYPING".equals(mode) ? 0xFFFFFFFF : 0xFFFFD98A, false);
        }

        if ("SPEED_TYPING".equals(mode)) {
            long elapsed = Math.max(1L, System.currentTimeMillis() - openedAtMillis);
            TypingFeedback feedback = TypingFeedback.compare(prompt, answer == null ? "" : answer.getValue(), elapsed);
            double accuracy = feedback.metrics().accuracyPercent(prompt.length());
            String stats = Component.translatable("screen.mobbattle.answer.typing_stats", Math.round(accuracy),
                    Math.round(feedback.metrics().wordsPerMinute())).getString();
            graphics.drawCenteredString(font, stats, center, top + 108, 0xFF9CE8F0);
        } else {
            graphics.drawCenteredString(font, Component.translatable("screen.mobbattle.answer.own_words"), center,
                    top + 108, 0xFF9CAEFF);
        }
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private MutableComponent coloredTypingPrompt() {
        String typed = answer == null ? "" : answer.getValue();
        MutableComponent result = Component.empty();
        for (int i = 0; i < prompt.length(); i++) {
            int color = i >= typed.length() ? 0xFF777777
                    : typed.charAt(i) == prompt.charAt(i) ? 0xFFF0F0F0 : 0xFFFF6262;
            result.append(Component.literal(String.valueOf(prompt.charAt(i)))
                    .withStyle(style -> style.withColor(TextColor.fromRgb(color & 0xFFFFFF))));
        }
        for (int i = prompt.length(); i < typed.length(); i++) {
            result.append(Component.literal(String.valueOf(typed.charAt(i)))
                    .withStyle(style -> style.withColor(TextColor.fromRgb(0xFF6262))));
        }
        return result;
    }
}
