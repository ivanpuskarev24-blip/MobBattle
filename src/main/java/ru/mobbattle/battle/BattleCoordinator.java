package ru.mobbattle.battle;

import net.minecraft.server.level.ServerLevel;
import ru.mobbattle.progression.ProgressionSavedData;

import java.util.*;

/** Server-side orchestration boundary for creating, joining and resolving battles. */
public final class BattleCoordinator {
    public record BattleOutcome(UUID sessionId, BattleScoring.Winner winner,
                                int mobScore, int teamScore, Map<UUID, Integer> playerScores,
                                Set<UUID> progressionAdvanced) {}

    private final BattleSessionRegistry sessions;

    public BattleCoordinator(BattleSessionRegistry sessions) {
        this.sessions = Objects.requireNonNull(sessions);
    }

    public Optional<BattleSession> create(UUID mobId, String mobType, BattleParticipant host,
                                          BattleMode mode, AgeCategory hostCategory,
                                          Difficulty difficulty) {
        BattleSession session = new BattleSession(mobId, mobType, mode, hostCategory, difficulty);
        session.setDurationSeconds(ru.mobbattle.config.MobBattleConfig.battleTimeSeconds());
        session.setMobTurnTicks(mode == BattleMode.RAP_BATTLE ? 100 : BattleRounds.DEFAULT_MOB_TURN_TICKS);
        session.setRoundBreakTicks(BattleRounds.DEFAULT_ROUND_BREAK_TICKS);
        if (!sessions.register(session) || !sessions.addHost(session.id(), host)) {
            sessions.remove(session.id());
            return Optional.empty();
        }
        return Optional.of(session);
    }

    public boolean invite(UUID sessionId, BattleParticipant participant) {
        return sessions.addParticipant(sessionId, participant);
    }

    public boolean answerAgeConsent(UUID sessionId, UUID playerId, boolean accepted) {
        return sessions.resolveConsent(sessionId, playerId, accepted);
    }

    public boolean answerAgeConsent(UUID sessionId, UUID playerId, boolean accepted, long currentGameTime) {
        return sessions.resolveConsent(sessionId, playerId, accepted, currentGameTime);
    }

    /** Internal/server lifecycle removal; callers must already have established the reason. */
    public boolean leave(UUID sessionId, UUID playerId) {
        return sessions.removeParticipant(sessionId, playerId);
    }

    /** Client-requested leave is allowed only before the battle becomes ACTIVE. */
    public boolean leaveVoluntarily(UUID sessionId, UUID playerId) {
        BattleSession session = sessions.byId(sessionId).orElse(null);
        if (session == null || (session.state() != BattleSession.State.INVITING
                && session.state() != BattleSession.State.CONSENT)) return false;
        return sessions.removeParticipant(sessionId, playerId);
    }

    public boolean start(UUID sessionId) {
        return sessions.start(sessionId);
    }

    public boolean start(UUID sessionId, long currentGameTime) {
        return sessions.start(sessionId, currentGameTime);
    }

    public LateJoinResult joinDuringOpening(UUID targetPlayerId, BattleParticipant joiningPlayer, long currentGameTime) {
        if (sessions.byPlayer(joiningPlayer.playerId()).isPresent()) return LateJoinResult.ALREADY_IN_BATTLE;
        BattleSession session = sessions.byPlayer(targetPlayerId).orElse(null);
        if (session == null) return LateJoinResult.TARGET_NOT_IN_BATTLE;
        if (session.state() != BattleSession.State.ACTIVE) return LateJoinResult.BATTLE_NOT_ACTIVE;
        if (!session.isWithinLateJoinWindow(currentGameTime)) return LateJoinResult.WINDOW_CLOSED;
        boolean needsConsent = AgeConsentRules.requiresConsent(joiningPlayer.personalCategory(), session.hostCategory());
        if (!sessions.addLateParticipant(session.id(), joiningPlayer, currentGameTime)) return LateJoinResult.JOIN_REJECTED;
        return needsConsent ? LateJoinResult.CONSENT_REQUIRED : LateJoinResult.JOINED;
    }

    public enum LateJoinResult {
        JOINED, CONSENT_REQUIRED, TARGET_NOT_IN_BATTLE, BATTLE_NOT_ACTIVE,
        WINDOW_CLOSED, ALREADY_IN_BATTLE, JOIN_REJECTED
    }

    public boolean submitAnswer(UUID sessionId, UUID playerId, String answer) {
        BattleSession session = sessions.byId(sessionId).orElse(null);
        return session != null && session.submitAnswer(playerId, answer);
    }

    public boolean submitAnswer(UUID sessionId, UUID playerId, String answer, long currentGameTime) {
        BattleSession session = sessions.byId(sessionId).orElse(null);
        return session != null && session.submitAnswer(playerId, answer, currentGameTime);
    }

    /**
     * Resolves each participant against the mob score. A player is a winner only when
     * their score is strictly higher. ProgressionSavedData then applies the shared
     * minimum-progress rule, so advanced players cannot farm wins for lower-level allies.
     */
    /** Finalizes using server-owned per-mode scores; no client score payload is accepted. */
    public Optional<BattleOutcome> finishFromAuthoritativeScores(ServerLevel level, UUID sessionId, int mobScore) {
        BattleSession session = sessions.byId(sessionId).orElse(null);
        if (session == null || session.state() != BattleSession.State.ACTIVE
                || !session.allParticipantsCompleted()) return Optional.empty();
        return finish(level, sessionId, session.authoritativePlayerScores(), mobScore);
    }

    public Optional<BattleOutcome> finish(ServerLevel level, UUID sessionId,
                                          Map<UUID, Integer> submittedScores, int mobScore) {
        BattleSession session = sessions.byId(sessionId).orElse(null);
        if (session == null || session.state() != BattleSession.State.ACTIVE
                || !session.allParticipantsCompleted()) return Optional.empty();

        int safeMobScore = BattleScoring.clamp(mobScore);
        Map<UUID, Integer> scores = new LinkedHashMap<>();
        Set<UUID> participants = new LinkedHashSet<>();
        Set<UUID> winners = new LinkedHashSet<>();
        Set<UUID> teamVictors = new LinkedHashSet<>();
        for (BattleParticipant participant : session.participants()) {
            if (!participant.acceptedHostCategory()) continue;
            UUID playerId = participant.playerId();
            participants.add(playerId);
            int score = BattleScoring.clamp(submittedScores.getOrDefault(playerId, 0));
            scores.put(playerId, score);
        }

        // The current multiplayer flow is cooperative against one mob: every row/player
        // has equal weight, and the team's mean is compared with the mob's score.
        int teamScore = BattleScoring.averageScore(scores.values());
        BattleScoring.Winner overall = teamScore > safeMobScore ? BattleScoring.Winner.PLAYER
                : teamScore == safeMobScore ? BattleScoring.Winner.DRAW : BattleScoring.Winner.MOB;
        if (overall == BattleScoring.Winner.PLAYER) {
            for (BattleParticipant participant : session.participants()) {
                if (!participant.acceptedHostCategory()) continue;
                teamVictors.add(participant.playerId());
                if (participant.eligibleForProgression()) winners.add(participant.playerId());
            }
        }

        if (!sessions.finish(sessionId)) return Optional.empty();
        Set<UUID> advanced = Set.of();
        if (!teamVictors.isEmpty()) {
            ProgressionSavedData progress = ProgressionSavedData.get(level);
            if (!winners.isEmpty()) advanced = progress.recordGroupWin(participants, winners, session.mobType());
            // Mode counters belong to every participant in the confirmed team victory,
            // even if an individual is ineligible for mastery progression.
            for (UUID winner : teamVictors) progress.recordModeMobDefeat(winner, session.mode());
        }
        BattleOutcome outcome = new BattleOutcome(sessionId, overall, safeMobScore, teamScore,
                Collections.unmodifiableMap(scores), Collections.unmodifiableSet(advanced));
        sessions.remove(sessionId);
        return Optional.of(outcome);
    }

    public boolean cancel(UUID sessionId) {
        boolean cancelled = sessions.cancel(sessionId);
        if (cancelled) sessions.remove(sessionId);
        return cancelled;
    }

    public List<BattleSession> activeSessions() { return sessions.activeSessions(); }
    public Optional<BattleSession> bySessionId(UUID sessionId) { return sessions.byId(sessionId); }
    public Optional<BattleSession> byMob(UUID mobId) { return sessions.byMob(mobId); }
    public Optional<BattleSession> byPlayer(UUID playerId) { return sessions.byPlayer(playerId); }
    public Optional<BattleSession> activeBattleByPlayer(UUID playerId) { return sessions.activeBattleByPlayer(playerId); }
    public boolean shouldSuppressMobAggro(UUID playerId, UUID mobId) {
        return sessions.shouldSuppressMobAggro(playerId, mobId);
    }
}
