package ru.mobbattle.battle;

import ru.mobbattle.network.BattleNotices;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** Allows a nearby player to join an active battle by right-clicking one of its participants. */
public final class BattleJoinEvents {
    @SubscribeEvent
    public void onPlayerRightClickPlayer(PlayerInteractEvent.EntityInteract event) {
        if (event.getHand() != net.minecraft.world.InteractionHand.MAIN_HAND || event.getLevel().isClientSide) return;
        if (!(event.getEntity() instanceof ServerPlayer joiningPlayer)
                || !(event.getTarget() instanceof ServerPlayer targetPlayer)) return;
        if (joiningPlayer.getServer() == null || joiningPlayer.getServer() != targetPlayer.getServer()) return;

        if (BattleServerRuntime.pvpMatches(joiningPlayer.getServer()).isBusy(joiningPlayer.getUUID())) {
            BattleNotices.notify(joiningPlayer, "Ты уже участвуешь в PvP-батле.");
            return;
        }
        BattleCoordinator coordinator = BattleServerRuntime.coordinator(joiningPlayer.getServer());
        PlayerBattleSettings settings = PlayerBattleSettings.load(joiningPlayer);
        BattleParticipant participant = new BattleParticipant(
                joiningPlayer.getUUID(), settings.ageCategory(), false, true);
        BattleCoordinator.LateJoinResult result = coordinator.joinDuringOpening(
                targetPlayer.getUUID(), participant, joiningPlayer.getServer().overworld().getGameTime());

        if (result == BattleCoordinator.LateJoinResult.JOINED) {
            coordinator.byPlayer(joiningPlayer.getUUID()).ifPresent(session -> {
                ru.mobbattle.network.BattleNetwork.syncBattleHud(session, joiningPlayer.getServer());
            });
        } else if (result == BattleCoordinator.LateJoinResult.CONSENT_REQUIRED) {
            coordinator.byPlayer(joiningPlayer.getUUID()).ifPresent(session ->
                    ru.mobbattle.network.BattleNetwork.showAgeConsentPrompt(joiningPlayer, session.id(), session.hostCategory()));
        }
        switch (result) {
            case JOINED -> BattleNotices.notify(joiningPlayer, "Вы присоединились к батлу! Окно присоединения закрывается через 10 секунд после начала.");
            case CONSENT_REQUIRED -> BattleNotices.notify(joiningPlayer, "Подтверди участие: возрастная категория батла выше установленной у тебя.");
            case WINDOW_CLOSED -> BattleNotices.notify(joiningPlayer, "К батлу можно присоединиться только в первые 10 секунд после его начала.");
            case ALREADY_IN_BATTLE -> BattleNotices.notify(joiningPlayer, "Вы уже участвуете в батле.");
            case TARGET_NOT_IN_BATTLE -> { /* Ordinary player interaction: no message. */ }
            case BATTLE_NOT_ACTIVE -> BattleNotices.notify(joiningPlayer, "Этот батл ещё не начался или уже завершён.");
            case JOIN_REJECTED -> BattleNotices.notify(joiningPlayer, "Не удалось присоединиться к батлу.");
        }
    }
}
