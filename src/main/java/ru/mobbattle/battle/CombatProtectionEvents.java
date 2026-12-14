package ru.mobbattle.battle;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** Prevents third-party hostile mobs from interrupting an active battle. */
public final class CombatProtectionEvents {
    @SubscribeEvent
    public void onTargetPlayer(LivingChangeTargetEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || !(event.getNewTarget() instanceof Player target)) return;
        if (!(target instanceof ServerPlayer serverPlayer) || serverPlayer.getServer() == null) return;

        // The challenged mob may keep approaching its battle participants. Every other
        // hostile mob is prevented from acquiring an active participant as a target.
        if (BattleServerRuntime.shouldSuppressMobAggro(serverPlayer.getServer(),
                serverPlayer.getUUID(), mob.getUUID())) {
            event.setNewTarget(null);
        }
    }

    @SubscribeEvent
    public void onLivingAttack(LivingAttackEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.getServer() == null) return;
        boolean mobSource = event.getSource().getEntity() instanceof Mob
                || event.getSource().getDirectEntity() instanceof Mob;
        if (!mobSource) return;

        // This is a core Mob Battle rule, not merely an active-session shield:
        // mobs challenge players through the mod instead of dealing ordinary damage.
        if (BattleCombatRules.shouldCancelMobDamage(mobSource)) event.setCanceled(true);
    }
}
