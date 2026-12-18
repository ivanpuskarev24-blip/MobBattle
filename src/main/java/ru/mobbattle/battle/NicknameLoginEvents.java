package ru.mobbattle.battle;

import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import ru.mobbattle.network.BattleNetwork;
import ru.mobbattle.network.PlayerNicknameService;

public final class NicknameLoginEvents {
    @SubscribeEvent
    public void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            // Reserve old NBT nicknames globally; a collision forces the later player to choose another.
            PlayerNicknameService.migrateLegacy(player);
            BattleNetwork.requestNicknameStatus(player);
            if (!player.getPersistentData().getString("mobbattle_nickname").isBlank()
                    && !PlayerBattleSettings.isOnboarded(player)) BattleNetwork.sendOnboarding(player);
        }
    }
}
