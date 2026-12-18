package ru.mobbattle.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import ru.mobbattle.battle.AgeCategory;
import ru.mobbattle.battle.BattleMode;
import ru.mobbattle.network.BattleNetwork;

/** Personal battle preferences; values are loaded from and saved by the server. */
public final class PlayerSettingsScreen extends Screen {
    private AgeCategory ageCategory;
    private BattleMode preferredMode;
    private Button ageButton;
    private Button modeButton;

    public PlayerSettingsScreen(String ageName, String modeName) {
        super(Component.translatable("screen.mobbattle.settings"));
        this.ageCategory = parseAge(ageName);
        this.preferredMode = parseMode(modeName);
    }

    private static AgeCategory parseAge(String value) {
        try { return AgeCategory.valueOf(value); }
        catch (RuntimeException ignored) { return AgeCategory.AGE_12; }
    }

    private static BattleMode parseMode(String value) {
        try { return BattleMode.valueOf(value); }
        catch (RuntimeException ignored) { return BattleMode.SENTENCE_COMPLETION; }
    }

    @Override
    protected void init() {
        int center = width / 2;
        int top = height / 2 - 85;
        ageButton = addRenderableWidget(Button.builder(ageLabel(), button -> {
            AgeCategory[] values = AgeCategory.values();
            ageCategory = values[(ageCategory.ordinal() + 1) % values.length];
            button.setMessage(ageLabel());
        }).bounds(center - 115, top + 58, 230, 22).build());
        modeButton = addRenderableWidget(Button.builder(modeLabel(), button -> {
            BattleMode[] values = BattleMode.values();
            preferredMode = values[(preferredMode.ordinal() + 1) % values.length];
            button.setMessage(modeLabel());
        }).bounds(center - 115, top + 104, 230, 22).build());
        if (ClientAiState.canConfigure) {
            addRenderableWidget(Button.builder(Component.literal("ИИ-судья"),
                    button -> net.minecraft.client.Minecraft.getInstance().setScreen(new AiSettingsScreen(false)))
                    .bounds(center - 115, top + 127, 230, 20).build());
        }
        addRenderableWidget(Button.builder(Component.translatable("button.mobbattle.save"), button -> {
            BattleNetwork.updatePlayerSettings(ageCategory.name(), preferredMode.name());
            onClose();
        }).bounds(center - 110, top + 150, 105, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("button.mobbattle.cancel"), button -> onClose())
                .bounds(center + 5, top + 150, 105, 20).build());
    }

    private Component ageLabel() { return Component.translatable("screen.mobbattle.settings.age", ageCategory.label()); }
    private Component modeLabel() { return Component.translatable("screen.mobbattle.settings.mode", Component.translatable("mode.mobbattle." + preferredMode.name().toLowerCase(java.util.Locale.ROOT)).getString()); }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        int center = width / 2;
        int top = height / 2 - 85;
        graphics.fill(center - 145, top, center + 145, top + 235, 0xF0171824);
        graphics.renderOutline(center - 145, top, 290, 235, 0xFF77709C);
        graphics.drawCenteredString(font, Component.translatable("screen.mobbattle.settings.heading"), center, top + 12, 0xFFE0B5FF);
        graphics.drawCenteredString(font, Component.translatable("screen.mobbattle.settings.description"), center, top + 28, 0xFFE5E7F5);
        graphics.drawCenteredString(font, Component.translatable("screen.mobbattle.settings.age_help"), center, top + 47, 0xFFB8C2DE);
        graphics.drawCenteredString(font, Component.translatable("screen.mobbattle.settings.mode_help"), center, top + 93, 0xFFB8C2DE);
        graphics.drawCenteredString(font, Component.translatable("screen.mobbattle.settings.key_hint"), center, top + 195, 0xFF9CA4C4);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
