package ru.mobbattle.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import ru.mobbattle.network.BattleNetwork;

public final class NicknameScreen extends Screen {
    private EditBox nickname;
    private Button submit;

    public NicknameScreen() { super(Component.translatable("screen.mobbattle.nickname")); }

    @Override protected void init() {
        int center = width / 2;
        nickname = new EditBox(font, center - 70, height / 2 - 4, 140, 20, Component.translatable("screen.mobbattle.nickname.placeholder"));
        nickname.setMaxLength(5);
        nickname.setFilter(value -> value.matches("[A-Za-z0-9_]*"));
        addRenderableWidget(nickname);
        submit = addRenderableWidget(Button.builder(Component.translatable("button.mobbattle.save"), b -> {
            String value = nickname.getValue().trim();
            if (!value.isEmpty()) BattleNetwork.submitNickname(value);
        }).bounds(center - 50, height / 2 + 25, 100, 20).build());
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        int center = width / 2;
        graphics.fill(center - 110, height / 2 - 75, center + 110, height / 2 + 65, 0xEE171722);
        graphics.renderOutline(center - 110, height / 2 - 75, 220, 140, 0xFF6D789E);
        graphics.drawCenteredString(font, Component.translatable("screen.mobbattle.nickname.heading"), center, height / 2 - 58, 0xFFB88CFF);
        graphics.drawString(font, Component.translatable("screen.mobbattle.nickname.label"), center - 70, height / 2 - 23, 0xFFE7E7F5);
        graphics.drawString(font, "MC", center - 91, height / 2 + 1, 0xFF69DFFF);
        graphics.drawCenteredString(font, Component.translatable("screen.mobbattle.nickname.hint"), center, height / 2 + 52, 0xFF9CA4C4);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override public boolean shouldCloseOnEsc() { return false; }
}
