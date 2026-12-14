package ru.mobbattle.client;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Clears transient client-only battle state when leaving a server or single-player world. */
@Mod.EventBusSubscriber(modid = "mobbattle", value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ClientWorldEvents {
    private ClientWorldEvents() {}

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        BattleHud.resetForDisconnect();
        ClientNickname.set("");
    }
}
