package ru.mobbattle.battle;

import ru.mobbattle.network.BattleNotices;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.ForgeRegistries;
import ru.mobbattle.config.MobBattleConfig;
import ru.mobbattle.progression.ProgressionSavedData;

/** Starts a server-authoritative battle when a free player approaches a hostile ordinary mob. */
public final class MobChallengeManager {
    static final String NEXT_CHALLENGE_TICK = "mobbattle_next_challenge_tick";
    private static final long TICKS_PER_SECOND = 20L;

    @SubscribeEvent
    public void onMobTick(LivingEvent.LivingTickEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || !(mob instanceof Enemy)) return;
        if (mob.level().isClientSide || mob.isDeadOrDying()) return;
        if (!(mob.level() instanceof ServerLevel level)) return;

        // Clear targets that were acquired before a battle started. This is done every
        // server tick, not every 10-tick challenge scan, so nearby mobs cannot keep
        // chasing an active participant. The mob that owns the battle is exempt.
        if (mob.getTarget() instanceof ServerPlayer targetedPlayer
                && BattleServerRuntime.shouldSuppressMobAggro(level.getServer(),
                        targetedPlayer.getUUID(), mob.getUUID())) {
            mob.setTarget(null);
        }

        holdBattleMob(level, mob);

        // Boss-like mobs are not ordinary challenge opponents, but they must still lose
        // stale targets on duelists so they cannot interrupt an active PvP/mob battle.
        if (BossMobRules.isBossLike(mob)) return;
        if (mob.tickCount % 10 != 0) return;
        if (mob.getPersistentData().getLong(NEXT_CHALLENGE_TICK) > level.getGameTime()) return;

        String mobType = mobTypeId(mob);
        if (BattleServerRuntime.coordinator(level.getServer()).byMob(mob.getUUID()).isPresent()) return;

        double radius = MobBattleConfig.CHALLENGE_RADIUS.get();
        ProgressionSavedData progression = ProgressionSavedData.get(level);
        ServerPlayer host = level.getEntitiesOfClass(ServerPlayer.class, mob.getBoundingBox().inflate(radius),
                        player -> player.isAlive() && !player.isSpectator()
                                && !BattleServerRuntime.isPlayerBusy(level.getServer(), player.getUUID())
                                && !progression.isMastered(player.getUUID(), mobType)
                                && player.distanceToSqr(mob) <= radius * radius
                                && mob.getSensing().hasLineOfSight(player))
                .stream().min((a, b) -> Double.compare(a.distanceToSqr(mob), b.distanceToSqr(mob)))
                .orElse(null);
        if (host == null) return;

        startChallenge(level, mob, host, progression, mobType);
    }

    /** Hitting a peaceful mob is its explicit challenge interaction. */
    @SubscribeEvent
    public void onPeacefulMobHit(AttackEntityEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)
                || !(event.getTarget() instanceof Mob mob) || mob instanceof Enemy
                || mob.level().isClientSide || mob.isDeadOrDying()
                || !(mob.level() instanceof ServerLevel level)) return;
        if (!player.isAlive() || player.isSpectator()
                || BattleServerRuntime.isPlayerBusy(level.getServer(), player.getUUID())) return;
        String mobType = mobTypeId(mob);
        ProgressionSavedData progression = ProgressionSavedData.get(level);
        if (progression.isMastered(player.getUUID(), mobType)
                || enabledMode(PlayerBattleSettings.load(player).preferredMode()) == null
                || mob.getPersistentData().getLong(NEXT_CHALLENGE_TICK) > level.getGameTime()
                || BattleServerRuntime.coordinator(level.getServer()).byMob(mob.getUUID()).isPresent()) return;
        event.setCanceled(true); // The hit is a challenge gesture, not a damage attack.
        startChallenge(level, mob, player, progression, mobType);
    }

    /** A mob that owns a running battle stands still and keeps looking at its opponent. */
    private static void holdBattleMob(ServerLevel level, Mob mob) {
        BattleSession session = BattleServerRuntime.coordinator(level.getServer()).byMob(mob.getUUID()).orElse(null);
        if (session == null || session.state() != BattleSession.State.ACTIVE) return;
        ServerPlayer target = null;
        for (BattleParticipant participant : session.participants()) {
            ServerPlayer candidate = level.getServer().getPlayerList().getPlayer(participant.playerId());
            if (candidate == null || !candidate.isAlive() || candidate.level() != level) continue;
            if (target == null || candidate.distanceToSqr(mob) < target.distanceToSqr(mob)) target = candidate;
        }
        mob.setTarget(null);
        mob.getNavigation().stop();
        mob.setDeltaMovement(0.0D, Math.min(0.0D, mob.getDeltaMovement().y), 0.0D);
        if (target != null) {
            mob.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, target.getEyePosition());
            mob.setYHeadRot(mob.getYRot());
        }
    }

    private static void startChallenge(ServerLevel level, Mob mob, ServerPlayer host,
                                        ProgressionSavedData progression, String mobType) {
        if (host == null || BattleServerRuntime.isPlayerBusy(level.getServer(), host.getUUID())
                || BattleServerRuntime.coordinator(level.getServer()).byMob(mob.getUUID()).isPresent()) return;
        int wins = progression.getWins(host.getUUID(), mobType);
        PlayerBattleSettings settings = PlayerBattleSettings.load(host);
        BattleMode mode = enabledMode(settings.preferredMode());
        if (mode == null) return;
        Difficulty difficulty = Difficulty.forEncounter(false, wins);
        BattleParticipant participant = new BattleParticipant(host.getUUID(), settings.ageCategory(), true, true);
        BattleCoordinator coordinator = BattleServerRuntime.coordinator(level.getServer());
        BattleSession session = coordinator.create(mob.getUUID(), mobType, participant,
                mode, settings.ageCategory(), difficulty).orElse(null);
        if (session == null) return;

        // Prevent repeated challenge creation even if the session is cancelled immediately.
        long cooldown = challengeCooldownTicks();
        mob.getPersistentData().putLong(NEXT_CHALLENGE_TICK, level.getGameTime() + cooldown);
        if (!BattleServerRuntime.startBattle(level.getServer(), level, session.id())) {
            coordinator.cancel(session.id());
            return;
        }
        BattleNotices.notify(host, "§6" + mob.getDisplayName().getString()
                + " §eвызывает тебя на батл! §7Режим: §f" + mode.displayName()
                + " §7Сложность: §f" + difficulty.level() + "/5"
                + " §7(ПКМ по участнику в течение 10 секунд — присоединиться).");
    }

    private static String mobTypeId(Mob mob) {
        var key = ForgeRegistries.ENTITY_TYPES.getKey(mob.getType());
        return key == null ? "minecraft:unknown" : key.toString();
    }

    private static BattleMode enabledMode(BattleMode preferred) {
        if (isEnabled(preferred)) return preferred;
        if (MobBattleConfig.SENTENCE_MODE.get()) return BattleMode.SENTENCE_COMPLETION;
        if (MobBattleConfig.TYPING_MODE.get()) return BattleMode.SPEED_TYPING;
        if (MobBattleConfig.RAP_MODE.get() && VoiceGateway.isAvailable()) return BattleMode.RAP_BATTLE;
        return null;
    }

    private static boolean isEnabled(BattleMode mode) {
        return switch (mode) {
            case SENTENCE_COMPLETION -> MobBattleConfig.SENTENCE_MODE.get();
            case SPEED_TYPING -> MobBattleConfig.TYPING_MODE.get();
            case RAP_BATTLE -> MobBattleConfig.RAP_MODE.get() && VoiceGateway.isAvailable();
        };
    }

    private static long challengeCooldownTicks() {
        return (long) MobBattleConfig.CHALLENGE_COOLDOWN_SECONDS.get() * TICKS_PER_SECOND;
    }

    @SubscribeEvent
    public void onMobDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || mob.level().isClientSide) return;
        if (!(mob.level() instanceof ServerLevel level)) return;
        BattleServerRuntime.coordinator(level.getServer()).byMob(mob.getUUID()).ifPresent(session ->
                BattleServerRuntime.cancelBattle(level.getServer(), session.id()));
    }
}
