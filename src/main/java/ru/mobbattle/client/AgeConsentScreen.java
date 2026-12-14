package ru.mobbattle.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import ru.mobbattle.network.BattleNetwork;

import java.util.UUID;

/** A consent-only prompt for a joining player; the battle starter is never asked to approve anyone. */
public final class AgeConsentScreen extends Screen {
    private final UUID sessionId;
    private final String hostCategory;
    private boolean decisionSent;

    public AgeConsentScreen(UUID sessionId, String hostCategory) {
        super(Component.translatable("screen.mobbattle.age_consent"));
        this.sessionId = sessionId;
        this.hostCategory = hostCategory == null ? "" : hostCategory;
    }

    @Override
    protected void init() {
        int center = width / 2;
        int y = height / 2 + 22;
        addRenderableWidget(Button.builder(Component.translatable("button.mobbattle.consent_accept"), button -> {
            decisionSent = true;
            BattleNetwork.submitAgeConsent(sessionId, true);
            onClose();
        }).bounds(center - 105, y, 210, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("button.mobbattle.consent_decline"), button -> {
            decisionSent = true;
            BattleNetwork.submitAgeConsent(sessionId, false);
            onClose();
        }).bounds(center - 105, y + 26, 210, 20).build());
    }

    @Override
    public void onClose() {
        if (!decisionSent) {
            decisionSent = true;
            BattleNetwork.submitAgeConsent(sessionId, false);
        }
        minecraft.setScreen(null);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        int center = width / 2;
        int top = height / 2 - 48;
        graphics.fill(center - 150, top, center + 150, top + 60, 0xF0171824);
        graphics.renderOutline(center - 150, top, 300, 60, 0xFF9B6BC5);
        graphics.drawCenteredString(font, Component.translatable("screen.mobbattle.age_consent.heading"), center, top + 10, 0xFFE0B5FF);
        graphics.drawCenteredString(font, Component.translatable("screen.mobbattle.age_consent.category", hostCategory), center, top + 27, 0xFFFFD98A);
        graphics.drawCenteredString(font, Component.translatable("screen.mobbattle.age_consent.description"), center, top + 42, 0xFFE5E7F5);
        super.render(graphics, mouseX, mouseY, partialTick);
    }
}
