package ru.mobbattle.battle;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.event.TickEvent;
import ru.mobbattle.config.MobBattleConfig;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraft.server.level.ServerLevel;
import ru.mobbattle.network.BattleNetwork;
import ru.mobbattle.network.BattleNotices;
import ru.mobbattle.ai.AiJudge;
import ru.mobbattle.ai.OpenAiCompatibleJudge;

import java.util.Map;
import java.util.List;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.Random;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** Keeps battle state isolated per running Minecraft server instance. */
public final class BattleServerRuntime {
    private static final Map<MinecraftServer, BattleCoordinator> COORDINATORS = new WeakHashMap<>();
    private static final Map<MinecraftServer, PvpMatchRegistry> PVP_MATCH_REGISTRIES = new WeakHashMap<>();
    private static final AiJudge AI_JUDGE = new OpenAiCompatibleJudge();

    public BattleServerRuntime() {}

    static AiJudge aiJudge() { return AI_JUDGE; }

    public static synchronized BattleCoordinator coordinator(MinecraftServer server) {
        return COORDINATORS.computeIfAbsent(server,
                ignored -> new BattleCoordinator(new BattleSessionRegistry()));
    }

    public static synchronized PvpMatchRegistry pvpMatches(MinecraftServer server) {
        return PVP_MATCH_REGISTRIES.computeIfAbsent(server, ignored -> new PvpMatchRegistry());
    }

    /** Shared guard for mob challenges, co-op joins and PvP: players in an active mob battle or direct PvP duel are busy. */
    public static boolean isPlayerBusy(MinecraftServer server, UUID playerId) {
        if (server == null || playerId == null) return false;
        return coordinator(server).byPlayer(playerId).isPresent() || pvpMatches(server).isBusy(playerId);
    }

    /** True when a player is protected from every mob during either kind of active battle. */
    public static boolean shouldSuppressMobAggro(MinecraftServer server, UUID playerId, UUID mobId) {
        if (server == null || playerId == null) return false;
        if (coordinator(server).shouldSuppressMobAggro(playerId, mobId)) return true;
        PvpMatchSession duel = pvpMatches(server).matchForPlayer(playerId).orElse(null);
        return duel != null && duel.state() == PvpMatchSession.State.ACTIVE;
    }

    /** Starts a duel immediately after a player hits another player. */
    public static boolean startPlayerDuel(ServerPlayer attacker, ServerPlayer target) {
        if (attacker == null || target == null || attacker.getServer() == null
                || attacker.getServer() != target.getServer()) return false;
        MinecraftServer server = attacker.getServer();
        if (isPlayerBusy(server, attacker.getUUID()) || isPlayerBusy(server, target.getUUID())) {
            BattleNotices.notify(attacker, "Один из игроков уже участвует в батле.");
            return false;
        }
        PlayerBattleSettings settings = PlayerBattleSettings.load(attacker);
        BattleMode mode = enabledPvpMode(settings.preferredMode());
        if (mode == null) {
            BattleNotices.notify(attacker, "На сервере отключены все режимы батла.");
            return false;
        }
        Difficulty difficulty = PvpMatchRules.rollSharedDifficulty(new Random());
        PvpMatchSession match = pvpMatches(server).startDuel(attacker.getUUID(), target.getUUID(), mode,
                difficulty, server.overworld().getGameTime(),
                (long) MobBattleConfig.BATTLE_TIME_SECONDS.get() * 20L).orElse(null);
        if (match == null) return false;
        String notice = "§c" + attacker.getGameProfile().getName() + " §eвызвал тебя на PvP-батл! §7Режим: §f"
                + mode.displayName() + " §7Сложность: §f" + difficulty.level() + "/5";
        BattleNotices.notify(attacker, notice);
        BattleNotices.notify(target, notice);
        BattleNetwork.syncPvpHud(match, server);
        return true;
    }

    /** PvP cannot be voluntarily abandoned; only a completed result ends the match. */
    public static boolean leavePvp(MinecraftServer server, UUID playerId, UUID expectedMatchId) {
        return false;
    }


    private static BattleMode enabledPvpMode(BattleMode preferred) {
        if (isModeEnabled(preferred)) return preferred;
        for (BattleMode mode : BattleMode.values()) if (isModeEnabled(mode)) return mode;
        return null;
    }

    private static boolean isModeEnabled(BattleMode mode) {
        return switch (mode) {
            case SENTENCE_COMPLETION -> MobBattleConfig.SENTENCE_MODE.get();
            case SPEED_TYPING -> MobBattleConfig.TYPING_MODE.get();
            case RAP_BATTLE -> MobBattleConfig.RAP_MODE.get() && VoiceGateway.isAvailable();
        };
    }

    /** Starts a session using the actual world clock and immediately activates its HUD. */
    public static synchronized boolean startBattle(MinecraftServer server, ServerLevel level, UUID sessionId) {
        if (server == null || level == null || sessionId == null) return false;
        BattleCoordinator coordinator = coordinator(server);
        if (!coordinator.start(sessionId, server.overworld().getGameTime())) return false;
        coordinator.bySessionId(sessionId).ifPresent(session -> {
            BattleChallengeAiService.announceOpening(server, session);
            if (session.mode() == BattleMode.RAP_BATTLE) {
                BattleChallengeAiService.generateMobRap(server, session);
            }
            BattleNetwork.syncBattleHud(session, server);
        });
        return true;
    }


    /** Delegates sentence AI evaluation and local rap scoring to the challenge service. */
    public static void evaluateSentenceAnswer(MinecraftServer server, UUID sessionId, UUID playerId) {
        BattleChallengeAiService.evaluateSentenceAnswer(server, sessionId, playerId);
    }

    /** Delegates rap battle scoring to the deterministic local judge service. */
    public static void evaluateRapAnswer(MinecraftServer server, UUID sessionId, UUID playerId) {
        BattleChallengeAiService.evaluateRapAnswer(server, sessionId, playerId);
    }

    /** After a defeat or draw the mob can be called again almost at once, without limit. */
    private static final long RETRY_DELAY_TICKS = 40L;

    private static void allowQuickRetry(ServerLevel level, UUID mobId) {
        if (level == null || mobId == null) return;
        net.minecraft.world.entity.Entity entity = level.getEntity(mobId);
        if (entity instanceof net.minecraft.world.entity.Mob mob)
            mob.getPersistentData().putLong("mobbattle_next_challenge_tick", level.getGameTime() + RETRY_DELAY_TICKS);
    }

    /** Finishes a battle and clears the HUD for every participant before the session is removed. */
    public static synchronized java.util.Optional<BattleCoordinator.BattleOutcome> finishBattle(
            MinecraftServer server, ServerLevel level, UUID sessionId,
            Map<UUID, Integer> scores, int mobScore) {
        if (server == null || level == null || sessionId == null) return java.util.Optional.empty();
        BattleCoordinator coordinator = coordinator(server);
        BattleSession session = coordinator.bySessionId(sessionId).orElse(null);
        if (session == null) return java.util.Optional.empty();
        if (!session.allParticipantsCompleted()) return java.util.Optional.empty();
        BattleNetwork.hideBattleHud(session, server);
        // Scores passed by callers are intentionally ignored. The coordinator reads
        // only values produced by server-side evaluators for the selected game mode.
        java.util.Optional<BattleCoordinator.BattleOutcome> outcome =
                coordinator.finishFromAuthoritativeScores(level, sessionId, mobScore);
        outcome.ifPresent(result -> {
            if (result.winner() != ru.mobbattle.battle.BattleScoring.Winner.PLAYER)
                allowQuickRetry(level, session.mobId());
            List<String> leaderboard = new java.util.ArrayList<>();
            for (ru.mobbattle.battle.BattleParticipant participant : session.participants()) {
                if (!participant.acceptedHostCategory()) continue;
                ServerPlayer participantPlayer = server.getPlayerList().getPlayer(participant.playerId());
                String nick = participantPlayer == null ? "PLAYER" : participantPlayer.getPersistentData().getString("mobbattle_nickname");
                if (nick == null || nick.isBlank()) nick = "PLAYER";
                int rawScore = result.playerScores().getOrDefault(participant.playerId(), 0);
                leaderboard.add("MC" + nick + " — " + shownScore(session.mode(), rawScore));
            }
            String verdict = switch (result.winner()) {
                case PLAYER -> "Команда победила!";
                case MOB -> "Моб победил.";
                case DRAW -> "Ничья!";
            };
            List<String> resultRows = new java.util.ArrayList<>(leaderboard);
            resultRows.add("МОБ — " + shownScore(session.mode(), result.mobScore()));
            resultRows.add("КОМАНДА — " + shownScore(session.mode(), result.teamScore()));
            resultRows.add("Раунды — " + roundsSummary(session));
            resultRows.add(truncate(ru.mobbattle.dialogue.MobDialogueLibrary.mobName(session.mobType()) + ": "
                    + ru.mobbattle.dialogue.MobDialogueLibrary.closing(session.mobType(), session.difficulty(),
                    result.winner() == BattleScoring.Winner.PLAYER), 100));
            for (ru.mobbattle.battle.BattleParticipant participant : session.participants()) {
                ServerPlayer player = server.getPlayerList().getPlayer(participant.playerId());
                if (player == null || !participant.acceptedHostCategory()) continue;
                String title = verdict + (result.progressionAdvanced().contains(participant.playerId())
                        ? " · прогресс против моба повышен" : "");
                BattleNetwork.showBattleResults(player, truncate(title, 80), resultRows);
            }
        });
        return outcome;
    }

    /** Cancels a session and clears all participant HUDs. */
    public static synchronized boolean cancelBattle(MinecraftServer server, UUID sessionId) {
        if (server == null || sessionId == null) return false;
        BattleCoordinator coordinator = coordinator(server);
        BattleSession session = coordinator.bySessionId(sessionId).orElse(null);
        if (session == null) return false;
        BattleNetwork.hideBattleHud(session, server);
        return coordinator.cancel(sessionId);
    }

    /** Server lifecycle event adapters; the detailed tick/logout logic lives in its own service. */
    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) BattleServerLifecycleService.onServerTick(event.getServer());
    }

    @SubscribeEvent
    public void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            BattleServerLifecycleService.onPlayerLoggedOut(player);
        }
    }

    @SubscribeEvent
    public void onServerStopped(ServerStoppedEvent event) {
        clearServerState(event.getServer());
    }

    static String shownScore(BattleMode mode, int rawScore) {
        return mode == BattleMode.SPEED_TYPING ? rawScore + " баллов" : BattleScoring.toThermometer(rawScore) + "°";
    }

    /** Team mean per round, e.g. "62 · 71 · 55 · 80" (raw 0..100 scores). */
    static String roundsSummary(BattleSession session) {
        List<String> parts = new java.util.ArrayList<>();
        for (Map<UUID, Integer> round : session.archivedRoundScores()) {
            parts.add(Integer.toString(BattleScoring.averageScore(round.values())));
        }
        return String.join(" · ", parts);
    }

    private static String truncate(String value, int max) {
        if (value == null) return "";
        return value.length() <= max ? value : value.substring(0, max);
    }

    static synchronized void clearServerState(MinecraftServer server) {
        BattleMovementLockEvents.clearServer(server);
        COORDINATORS.remove(server);
        PVP_MATCH_REGISTRIES.remove(server);
    }

}
