package ru.mobbattle.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import ru.mobbattle.battle.AgeCategory;
import ru.mobbattle.battle.BattleMode;
import ru.mobbattle.network.BattleNetwork;

/** First-run flow after the nickname: age category (6+/12+/16+/18+), then the battle mode, then the AI step. */
public final class OnboardingScreen extends Screen {
    private enum Step { AGE, MODE }

    private Step step = Step.AGE;
    private AgeCategory age;
    private final BattleMode initialMode;

    public OnboardingScreen(String ageName, String modeName) {
        super(Component.literal("Mob Battle"));
        AgeCategory parsed;
        try { parsed = AgeCategory.valueOf(ageName); } catch (RuntimeException e) { parsed = AgeCategory.AGE_12; }
        this.age = parsed;
        BattleMode mode;
        try { mode = BattleMode.valueOf(modeName); } catch (RuntimeException e) { mode = BattleMode.SENTENCE_COMPLETION; }
        this.initialMode = mode;
    }

    @Override
    protected void init() {
        clearWidgets();
        int center = width / 2;
        int top = height / 2 - 70;
        if (step == Step.AGE) {
            AgeCategory[] values = AgeCategory.values();
            for (int i = 0; i < values.length; i++) {
                AgeCategory value = values[i];
                addRenderableWidget(Button.builder(Component.literal(value.label()), b -> {
                    age = value;
                    step = Step.MODE;
                    init();
                }).bounds(center - 100 + (i % 2) * 102, top + 52 + (i / 2) * 26, 98, 22).build());
            }
        } else {
            BattleMode[] modes = BattleMode.values();
            for (int i = 0; i < modes.length; i++) {
                BattleMode mode = modes[i];
                boolean voiceMissing = mode == BattleMode.RAP_BATTLE; // needs Plasmo Voice input, not connected yet
                Button button = Button.builder(Component.literal(modeTitle(mode) + (voiceMissing ? " (голос: скоро)" : "")), b -> choose(mode))
                        .bounds(center - 100, top + 48 + i * 26, 200, 22).build();
                button.active = !voiceMissing;
                addRenderableWidget(button);
            }
            addRenderableWidget(Button.builder(Component.literal("Назад"), b -> { step = Step.AGE; init(); })
                    .bounds(center - 40, top + 48 + modes.length * 26 + 6, 80, 20).build());
        }
    }

    private static String modeTitle(BattleMode mode) {
        return Component.translatable("mode.mobbattle." + mode.name().toLowerCase(java.util.Locale.ROOT)).getString();
    }

    private void choose(BattleMode mode) {
        BattleNetwork.updatePlayerSettings(age.name(), mode.name());
        Minecraft minecraft = Minecraft.getInstance();
        if (ClientAiState.canConfigure && !ClientAiState.configured && !ClientAiState.skipped) {
            minecraft.setScreen(new AiSettingsScreen(true));
        } else {
            minecraft.setScreen(null);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        int center = width / 2;
        int top = height / 2 - 70;
        graphics.fill(center - 125, top, center + 125, top + 160, 0xF0171824);
        graphics.renderOutline(center - 125, top, 250, 160, 0xFF77709C);
        if (step == Step.AGE) {
            graphics.drawCenteredString(font, "Выбери возрастную категорию", center, top + 12, 0xFFE0B5FF);
            graphics.drawCenteredString(font, "Она задаёт стиль текстов и допустимую лексику.", center, top + 28, 0xFFB8C2DE);
        } else {
            graphics.drawCenteredString(font, "Выбери режим батла", center, top + 12, 0xFFE0B5FF);
            graphics.drawCenteredString(font, "Возраст: " + age.label(), center, top + 28, 0xFFB8C2DE);
        }
        graphics.drawCenteredString(font, "Всё можно изменить позже в настройках мода.", center, top + 146, 0xFF9CA4C4);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override public boolean shouldCloseOnEsc() { return false; }
    @Override public boolean isPauseScreen() { return false; }
}
