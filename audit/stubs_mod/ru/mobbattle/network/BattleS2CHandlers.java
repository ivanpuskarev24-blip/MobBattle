package ru.mobbattle.network;

import java.util.function.Supplier;
import net.minecraftforge.network.NetworkEvent;

/** AUDIT REPLACEMENT of the client-side handlers (they reference Minecraft client GUI classes); no-ops on the server path. */
public final class BattleS2CHandlers {
    public static void handleNicknameStatus(BattleS2CPackets.NicknameStatusS2C m, Supplier<NetworkEvent.Context> c) {}
    public static void handleAgeConsentPrompt(BattleS2CPackets.AgeConsentPromptS2C m, Supplier<NetworkEvent.Context> c) {}
    public static void handleBattleResults(BattleS2CPackets.BattleResultsS2C m, Supplier<NetworkEvent.Context> c) {}
    public static void handleBattleHudState(BattleS2CPackets.BattleHudStateS2C m, Supplier<NetworkEvent.Context> c) {}
    public static void handlePlayerSettings(BattleS2CPackets.PlayerSettingsS2C m, Supplier<NetworkEvent.Context> c) {}
}
