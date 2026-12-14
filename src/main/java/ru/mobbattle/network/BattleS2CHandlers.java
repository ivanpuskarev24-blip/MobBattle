package ru.mobbattle.network;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Common-side packet dispatch. Client implementation is isolated in a Dist.CLIENT-only class. */
public final class BattleS2CHandlers {
    private BattleS2CHandlers() {}

    public static void handleNicknameStatus(BattleS2CPackets.NicknameStatusS2C msg,
                                            Supplier<NetworkEvent.Context> contextSupplier) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ru.mobbattle.client.BattleS2CClientHandlers.handleNicknameStatus(msg));
        contextSupplier.get().setPacketHandled(true);
    }

    public static void handleAgeConsentPrompt(BattleS2CPackets.AgeConsentPromptS2C msg,
                                              Supplier<NetworkEvent.Context> contextSupplier) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ru.mobbattle.client.BattleS2CClientHandlers.handleAgeConsentPrompt(msg));
        contextSupplier.get().setPacketHandled(true);
    }

    public static void handleBattleResults(BattleS2CPackets.BattleResultsS2C msg,
                                           Supplier<NetworkEvent.Context> contextSupplier) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ru.mobbattle.client.BattleS2CClientHandlers.handleBattleResults(msg));
        contextSupplier.get().setPacketHandled(true);
    }

    public static void handleBattleHudState(BattleS2CPackets.BattleHudStateS2C msg,
                                            Supplier<NetworkEvent.Context> contextSupplier) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ru.mobbattle.client.BattleS2CClientHandlers.handleBattleHudState(msg));
        contextSupplier.get().setPacketHandled(true);
    }

    public static void handlePlayerSettings(BattleS2CPackets.PlayerSettingsS2C msg,
                                            Supplier<NetworkEvent.Context> contextSupplier) {
        if (msg.openScreen()) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                    () -> () -> ru.mobbattle.client.BattleS2CClientHandlers.handlePlayerSettings(msg));
        }
        contextSupplier.get().setPacketHandled(true);
    }
}
