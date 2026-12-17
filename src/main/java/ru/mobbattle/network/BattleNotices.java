package ru.mobbattle.network;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * Short Mob Battle notifications. They are shown on the action bar (a compact HUD element) and are
 * deliberately never written to the regular chat, which stays reserved for player conversation.
 */
public final class BattleNotices {
    private BattleNotices() {}

    public static void notify(ServerPlayer player, String text) {
        if (player == null || text == null || text.isBlank()) return;
        String safe = text.replaceAll("[\\p{Cntrl}]", " ").trim();
        if (safe.length() > 160) safe = safe.substring(0, 160);
        player.displayClientMessage(Component.literal(safe), true);
    }
}
