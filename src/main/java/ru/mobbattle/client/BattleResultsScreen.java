package ru.mobbattle.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.util.List;

/** Server-authored end-of-battle summary. */
public final class BattleResultsScreen extends Screen {
    private final Component title;
    private final List<String> rows;
    public BattleResultsScreen(String title, List<String> rows) {
        super((title == null ? Component.translatable("screen.mobbattle.results") : Component.literal(title)));
        this.title = title == null ? Component.translatable("screen.mobbattle.results") : Component.literal(title);
        this.rows = rows == null ? List.of() : List.copyOf(rows);
    }
    @Override public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g);
        int left = width / 2 - 150, top = height / 2 - 90;
        g.fill(left, top, left + 300, top + 180, 0xF0181927);
        g.renderOutline(left, top, 300, 180, 0xFF777FA0);
        g.drawCenteredString(font, title, width / 2, top + 14, 0xFFFFD98A);
        for (int i = 0; i < Math.min(8, rows.size()); i++) {
            g.drawString(font, rows.get(i), left + 14, top + 42 + i * 14, 0xFFE5E8F5);
        }
        g.drawCenteredString(font, Component.translatable("screen.mobbattle.results.close"), width / 2, top + 160, 0xFF9CAEFF);
        super.render(g, mouseX, mouseY, partialTick);
    }
    @Override public boolean isPauseScreen() { return false; }
}
