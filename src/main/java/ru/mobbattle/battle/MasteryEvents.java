package ru.mobbattle.battle;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.ForgeRegistries;
import ru.mobbattle.config.MobBattleConfig;
import ru.mobbattle.progression.ProgressionSavedData;

import java.util.ArrayList;
import java.util.List;

/** Mastered ordinary hostile mobs no longer challenge the player and yield double loot. */
public final class MasteryEvents {
    @SubscribeEvent
    public void onMobTick(LivingEvent.LivingTickEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || !(mob instanceof Enemy)) return;
        if (mob.level().isClientSide || mob.tickCount % 10 != 0 || mob.isDeadOrDying()) return;
        if (BossMobRules.isBossLike(mob)) return;
        if (!(mob.level() instanceof ServerLevel level)) return;

        String mobType = mobTypeId(mob);
        if (mobType == null) return;
        List<ServerPlayer> nearby = level.getEntitiesOfClass(ServerPlayer.class,
                mob.getBoundingBox().inflate(MobBattleConfig.AUTO_DEFEAT_RADIUS.get()), player -> player.isAlive() && !player.isSpectator());
        if (nearby.isEmpty()) return;
        ProgressionSavedData progress = ProgressionSavedData.get(level);
        boolean everyoneMastered = nearby.stream().allMatch(player -> progress.isMastered(player.getUUID(), mobType));
        if (everyoneMastered) {
            ServerPlayer creditedPlayer = nearby.get(0);
            mob.hurt(level.damageSources().playerAttack(creditedPlayer), mob.getHealth() + 1.0F);
        }
    }

    @SubscribeEvent
    public void onMasteredMobDrops(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || !(mob instanceof Enemy)) return;
        if (BossMobRules.isBossLike(mob)) return;
        if (!(event.getEntity().level() instanceof ServerLevel level)) return;
        if (event.getSource().getEntity() instanceof ServerPlayer player) {
            String mobType = mobTypeId(mob);
            if (mobType == null) return;
            if (!ProgressionSavedData.get(level).isMastered(player.getUUID(), mobType)) return;
            List<ServerPlayer> nearby = level.getEntitiesOfClass(ServerPlayer.class,
                    mob.getBoundingBox().inflate(MobBattleConfig.AUTO_DEFEAT_RADIUS.get()),
                    candidate -> candidate.isAlive() && !candidate.isSpectator());
            ProgressionSavedData progress = ProgressionSavedData.get(level);
            if (nearby.isEmpty() || nearby.stream().anyMatch(candidate -> !progress.isMastered(candidate.getUUID(), mobType))) return;
            List<ItemEntity> duplicates = new ArrayList<>();
            for (ItemEntity drop : event.getDrops()) {
                duplicates.add(new ItemEntity(level, drop.getX(), drop.getY(), drop.getZ(), drop.getItem().copy()));
            }
            event.getDrops().addAll(duplicates);
        }
    }
    private static String mobTypeId(Mob mob) {
        var key = ForgeRegistries.ENTITY_TYPES.getKey(mob.getType());
        return key == null ? null : key.toString();
    }
}
