package ru.mobbattle.battle;

import ru.mobbattle.network.BattleNotices;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** A direct player hit is the only way to initiate PvP; there is no matchmaking UI or queue. */
public final class PlayerDuelEvents {
    @SubscribeEvent
    public void onPlayerAttack(AttackEntityEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer attacker)
                || !(event.getTarget() instanceof ServerPlayer target)) return;
        if (attacker.getServer() == null || attacker.getServer() != target.getServer()) return;

        boolean attackerBusy = BattleServerRuntime.isPlayerBusy(attacker.getServer(), attacker.getUUID());
        boolean targetBusy = BattleServerRuntime.isPlayerBusy(attacker.getServer(), target.getUUID());
        if (attackerBusy || targetBusy) {
            // Do not let a player hit interrupt an existing co-op battle or PvP duel.
            if (BattleCombatRules.shouldCancelPlayerHit(attackerBusy, targetBusy, false)) {
                event.setCanceled(true);
                BattleNotices.notify(attacker, "Один из игроков уже участвует в батле.");
            }
            return;
        }

        boolean duelStarted = BattleServerRuntime.startPlayerDuel(attacker, target);
        if (BattleCombatRules.shouldCancelPlayerHit(false, false, duelStarted)) {
            // Vanilla damage is replaced only after the server successfully creates the duel.
            event.setCanceled(true);
        }
    }
}
