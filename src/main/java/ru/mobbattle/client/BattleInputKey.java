package ru.mobbattle.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.api.distmarker.Dist;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = "mobbattle", value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class BattleInputKey {
    private static final KeyMapping OPEN_INPUT = new KeyMapping(
            "key.mobbattle.answer", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_ENTER, "key.categories.mobbattle");
    private static final KeyMapping LEAVE_BATTLE = new KeyMapping(
            "key.mobbattle.leave", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, "key.categories.mobbattle");
    private static final KeyMapping OPEN_SETTINGS = new KeyMapping(
            "key.mobbattle.settings", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_O, "key.categories.mobbattle");

    private BattleInputKey() {}

    @SubscribeEvent
    public static void register(RegisterKeyMappingsEvent event) {
        event.register(OPEN_INPUT);
        event.register(LEAVE_BATTLE);
        event.register(OPEN_SETTINGS);
    }

    public static void clientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen != null) return;
        if (OPEN_SETTINGS.consumeClick()) {
            ru.mobbattle.network.BattleNetwork.requestPlayerSettings();
            return;
        }
        if (LEAVE_BATTLE.consumeClick() && BattleHud.isActive() && !BattleHud.isPvp()) {
            BattleHud.leaveBattle();
            return;
        }
        if (OPEN_INPUT.consumeClick() && BattleHud.isActive()) BattleHud.openInput();
    }
}
