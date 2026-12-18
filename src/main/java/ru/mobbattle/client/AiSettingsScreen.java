package ru.mobbattle.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import ru.mobbattle.ai.JudgeTier;
import ru.mobbattle.network.BattleNetwork;

/** AI judge setup: API key of a cloud model or the address of a local one; can be skipped with a warning. */
public final class AiSettingsScreen extends Screen {
    private final boolean onboarding;
    private EditBox endpoint;
    private EditBox model;
    private EditBox key;
    private JudgeTier tier;
    private Button tierButton;

    public AiSettingsScreen(boolean onboarding) {
        super(Component.literal("ИИ-судья"));
        this.onboarding = onboarding;
        this.tier = JudgeTier.parse(ClientAiState.tier);
        if (tier == JudgeTier.FAST) tier = JudgeTier.ACCURATE; // the point of configuring an AI is to use it
    }

    @Override
    protected void init() {
        int center = width / 2;
        int top = height / 2 - 100;
        endpoint = new EditBox(font, center - 120, top + 42, 240, 18, Component.literal("Адрес"));
        endpoint.setMaxLength(300);
        endpoint.setHint(Component.literal("Адрес ИИ (пусто = OpenAI; локальная: http://127.0.0.1:11434/v1)"));
        addRenderableWidget(endpoint);
        model = new EditBox(font, center - 120, top + 72, 240, 18, Component.literal("Модель"));
        model.setMaxLength(100);
        model.setHint(Component.literal("Модель (например gpt-4o-mini)"));
        addRenderableWidget(model);
        key = new EditBox(font, center - 120, top + 102, 240, 18, Component.literal("Ключ"));
        key.setMaxLength(300);
        key.setHint(Component.literal("API-ключ (для локальной ИИ можно пусто)"));
        key.setFormatter((value, offset) -> FormattedCharSequence.forward("*".repeat(value.length()), Style.EMPTY));
        addRenderableWidget(key);
        tierButton = addRenderableWidget(Button.builder(tierLabel(), b -> {
            tier = tier == JudgeTier.ACCURATE ? JudgeTier.SUPER : JudgeTier.ACCURATE;
            b.setMessage(tierLabel());
        }).bounds(center - 120, top + 128, 240, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Сохранить"), b -> save())
                .bounds(center - 120, top + 156, 78, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Пропустить"), b ->
                Minecraft.getInstance().setScreen(new AiSkipWarningScreen(this))).bounds(center - 39, top + 156, 78, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Закрыть"), b -> onClose())
                .bounds(center + 42, top + 156, 78, 20).build());
    }

    private Component tierLabel() { return Component.literal("Судья: " + tier.title() + " — " + tier.description()); }

    private void save() {
        if (key.getValue().isBlank() && endpoint.getValue().isBlank()) return; // nothing to save: use "Пропустить"
        BattleNetwork.submitAiSettings(endpoint.getValue(), model.getValue(), key.getValue(), tier.name(), false);
        onClose();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        int center = width / 2;
        int top = height / 2 - 100;
        graphics.fill(center - 135, top, center + 135, top + 190, 0xF0171824);
        graphics.renderOutline(center - 135, top, 270, 190, 0xFF77709C);
        graphics.drawCenteredString(font, "ИИ для точной оценки ответов", center, top + 10, 0xFFE0B5FF);
        graphics.drawCenteredString(font, "Нужен ключ облачной ИИ или адрес локальной.", center, top + 24, 0xFFB8C2DE);
        graphics.drawCenteredString(font, "Ключ хранится в конфиге сервера и не отправляется игрокам.", center, top + 177, 0xFF9CA4C4);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override public boolean isPauseScreen() { return false; }
}
