package ru.mobbattle.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import ru.mobbattle.network.BattleNetwork;

/** Shown when the player skips AI setup: the local judge is crude, so the points will be rough. */
public final class AiSkipWarningScreen extends Screen {
    private final Screen back;

    public AiSkipWarningScreen(Screen back) {
        super(Component.literal("Внимание"));
        this.back = back;
    }

    @Override
    protected void init() {
        int center = width / 2;
        int top = height / 2 - 55;
        addRenderableWidget(Button.builder(Component.literal("Всё равно пропустить"), b -> {
            BattleNetwork.submitAiSettings("", "", "", "FAST", true);
            Minecraft.getInstance().setScreen(null);
        }).bounds(center - 110, top + 82, 130, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Назад"), b -> Minecraft.getInstance().setScreen(back))
                .bounds(center + 26, top + 82, 84, 20).build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        int center = width / 2;
        int top = height / 2 - 55;
        graphics.fill(center - 125, top, center + 125, top + 115, 0xF0241818);
        graphics.renderOutline(center - 125, top, 250, 115, 0xFFE05A5A);
        graphics.drawCenteredString(font, "Без ИИ очки будут считаться очень криво", center, top + 12, 0xFFFF8F8F);
        graphics.drawCenteredString(font, "Работает только быстрый локальный судья:", center, top + 30, 0xFFE5E7F5);
        graphics.drawCenteredString(font, "он ловит бессмыслицу, но плохо оценивает", center, top + 43, 0xFFE5E7F5);
        graphics.drawCenteredString(font, "остроумие и смысл. Подключить ИИ можно", center, top + 56, 0xFFE5E7F5);
        graphics.drawCenteredString(font, "позже в настройках мода.", center, top + 69, 0xFFE5E7F5);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override public boolean isPauseScreen() { return false; }
}
