package ru.mobbattle.client;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Client gameplay tick handlers belong to the Forge event bus, not the mod lifecycle bus. */
@Mod.EventBusSubscriber(modid = "mobbattle", value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class BattleInputEvents {
    private BattleInputEvents() { }

    @SubscribeEvent
    public static void clientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        BattleInputKey.clientTick(event);
        BattleHud.clientTick();
    }
}
