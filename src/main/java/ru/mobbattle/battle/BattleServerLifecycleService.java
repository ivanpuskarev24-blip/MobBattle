package ru.mobbattle.battle;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import ru.mobbattle.config.MobBattleConfig;
import ru.mobbattle.network.BattleNetwork;

import java.util.HashSet;
import java.util.Map;
import java.util.UUID;

/** Owns server tick deadlines, stale mob-session cleanup, and disconnect lifecycle handling. */
public final class BattleServerLifecycleService {
    private BattleServerLifecycleService() {}

    /**
     * Runs only from END phase on the Minecraft server thread. Snapshot registry APIs
     * make cancellation/removal during iteration safe.
     */
    public static void onServerTick(MinecraftServer server) {
        if (server == null) return;

        // Mob-bound sessions cannot outlive a dead, despawned, or unloaded challenged mob.
        BattleCoordinator activeCoordinator = BattleServerRuntime.coordinator(server);
        for (BattleSession active : activeCoordinator.activeSessions()) {
            net.minecraft.world.entity.Entity mob = null;
            for (ServerLevel level : server.getAllLevels()) {
                mob = level.getEntity(active.mobId());
                if (mob != null) break;
            }
            if (mob == null || !mob.isAlive()) BattleServerRuntime.cancelBattle(server, active.id());
        }

        long now = server.overworld().getGameTime();
        for (PvpMatchSession match : BattleServerRuntime.pvpMatches(server).activeMatches()) {
            boolean roundOpened = match.advanceRound(now);
            boolean timedOut = match.expireUnanswered(now);
            if (timedOut && match.mode() == BattleMode.RAP_BATTLE && match.bothAnswered()) {
                PvpBattleRuntimeService.evaluatePvpAnswer(server, match.id(), match.firstPlayer());
                PvpBattleRuntimeService.evaluatePvpAnswer(server, match.id(), match.secondPlayer());
            }
            if (match.state() == PvpMatchSession.State.FINISHED) {
                PvpBattleRuntimeService.finishPvpIfReady(server, match);
            } else if (timedOut || roundOpened || now % 20L == 0L) {
                BattleNetwork.syncPvpHud(match, server);
            }
        }

        HashSet<UUID> visited = new HashSet<>();
        for (ServerPlayer online : server.getPlayerList().getPlayers()) {
            BattleSession session = activeCoordinator.byPlayer(online.getUUID()).orElse(null);
            if (session == null || !visited.add(session.id()) || session.state() != BattleSession.State.ACTIVE) continue;
            BattleSession.RoundEvent event = session.advanceRound(now);
            if (event == BattleSession.RoundEvent.NEXT_ROUND_STARTED) {
                session.setMobLine(ru.mobbattle.dialogue.MobDialogueLibrary.mobName(session.mobType()) + ": "
                        + ru.mobbattle.dialogue.MobDialogueLibrary.opening(session.mobType(), session.difficulty()));
            }
            if (event == BattleSession.RoundEvent.PLAYER_TURN_OPENED
                    || event == BattleSession.RoundEvent.NEXT_ROUND_STARTED
                    || event == BattleSession.RoundEvent.ROUND_COMPLETED) {
                BattleNetwork.syncBattleHud(session, server);
            }
            if (session.allParticipantsCompleted()) {
                int mobScore = session.mode() == BattleMode.SENTENCE_COMPLETION
                        ? ru.mobbattle.dialogue.OfflineBattleJudge.mobSentenceTargetScore(session.mobType(), session.difficulty())
                        : MobBattleConfig.MOB_BASE_SCORE.get();
                BattleServerRuntime.finishBattle(server, server.overworld(), session.id(), Map.of(), mobScore);
            } else if (event == BattleSession.RoundEvent.NONE && now % 20L == 0L) {
                BattleNetwork.syncBattleHud(session, server);
            }
        }
    }

    /**
     * A co-op participant simply leaves their mob battle. A PvP disconnect is a
     * technical forfeit; forfeit changes the match to FINISHED before any queued AI
     * callback can be accepted by its ACTIVE-state/registry-identity guard.
     */
    public static void onPlayerLoggedOut(ServerPlayer player) {
        if (player == null || player.getServer() == null) return;
        MinecraftServer server = player.getServer();
        UUID playerId = player.getUUID();

        BattleCoordinator coordinator = BattleServerRuntime.coordinator(server);
        coordinator.byPlayer(playerId).ifPresent(session -> {
            coordinator.leave(session.id(), playerId);
            if (!session.participants().isEmpty()) BattleNetwork.syncBattleHud(session, server);
        });

        PvpMatchSession activePvp = BattleServerRuntime.pvpMatches(server)
                .matchForPlayer(playerId).orElse(null);
        if (activePvp != null && activePvp.forfeit(playerId)) {
            PvpBattleRuntimeService.finishPvpIfReady(server, activePvp);
        }
    }
}
