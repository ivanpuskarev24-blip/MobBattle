package ru.mobbattle.battle;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Server-side index preventing a mob or player from joining two simultaneous battles. */
public final class BattleSessionRegistry {
    private final Map<UUID, BattleSession> sessions = new HashMap<>();
    private final Map<UUID, UUID> sessionByMob = new HashMap<>();
    private final Map<UUID, UUID> sessionByPlayer = new HashMap<>();

    public synchronized boolean register(BattleSession session) {
        if (sessions.containsKey(session.id()) || sessionByMob.containsKey(session.mobId())) return false;
        sessions.put(session.id(), session);
        sessionByMob.put(session.mobId(), session.id());
        return true;
    }

    public synchronized boolean addHost(UUID sessionId, BattleParticipant host) {
        BattleSession session = sessions.get(sessionId);
        if (session == null || sessionByPlayer.containsKey(host.playerId())) return false;
        try {
            session.addHost(host);
            sessionByPlayer.put(host.playerId(), sessionId);
            return true;
        } catch (IllegalStateException exception) {
            return false;
        }
    }

    public synchronized boolean addParticipant(UUID sessionId, BattleParticipant participant) {
        BattleSession session = sessions.get(sessionId);
        if (session == null || sessionByPlayer.containsKey(participant.playerId())) return false;
        try {
            session.addParticipant(participant);
            sessionByPlayer.put(participant.playerId(), sessionId);
            return true;
        } catch (IllegalStateException exception) {
            return false;
        }
    }

    public synchronized boolean start(UUID sessionId) {
        return start(sessionId, 0L);
    }

    public synchronized boolean start(UUID sessionId, long currentGameTime) {
        BattleSession session = sessions.get(sessionId);
        if (session == null || !session.canStart()) return false;
        session.start(currentGameTime);
        return true;
    }

    public synchronized boolean addLateParticipant(UUID sessionId, BattleParticipant participant, long currentGameTime) {
        BattleSession session = sessions.get(sessionId);
        if (session == null || sessionByPlayer.containsKey(participant.playerId())) return false;
        if (!session.addLateParticipant(participant, currentGameTime)) return false;
        sessionByPlayer.put(participant.playerId(), sessionId);
        return true;
    }

    public synchronized boolean finish(UUID sessionId) {
        BattleSession session = sessions.get(sessionId);
        if (session == null || session.state() != BattleSession.State.ACTIVE) return false;
        session.finish();
        return true;
    }

    public synchronized boolean cancel(UUID sessionId) {
        BattleSession session = sessions.get(sessionId);
        if (session == null || session.state() == BattleSession.State.FINISHED) return false;
        session.cancel();
        return true;
    }

    public synchronized boolean resolveConsent(UUID sessionId, UUID playerId, boolean accepted) {
        BattleSession session = sessions.get(sessionId);
        if (session == null) return false;
        boolean result = session.resolveConsent(playerId, accepted);
        if (!accepted) sessionByPlayer.remove(playerId, sessionId);
        if (session.participants().isEmpty() || session.state() == BattleSession.State.CANCELLED) remove(sessionId);
        return result;
    }

    public synchronized boolean resolveConsent(UUID sessionId, UUID playerId, boolean accepted, long currentGameTime) {
        BattleSession session = sessions.get(sessionId);
        if (session == null) return false;
        boolean result = session.resolveConsent(playerId, accepted, currentGameTime);
        if (!accepted) sessionByPlayer.remove(playerId, sessionId);
        if (session.participants().isEmpty() || session.state() == BattleSession.State.CANCELLED) remove(sessionId);
        return result;
    }

    public synchronized boolean removeParticipant(UUID sessionId, UUID playerId) {
        BattleSession session = sessions.get(sessionId);
        if (session == null || !session.removeParticipant(playerId)) return false;
        sessionByPlayer.remove(playerId, sessionId);
        if (session.participants().isEmpty() || session.state() == BattleSession.State.CANCELLED) remove(sessionId);
        return true;
    }

    public synchronized Optional<BattleSession> byId(UUID sessionId) {
        return Optional.ofNullable(sessions.get(sessionId));
    }

    public synchronized Optional<BattleSession> byMob(UUID mobId) {
        UUID sessionId = sessionByMob.get(mobId);
        return Optional.ofNullable(sessionId == null ? null : sessions.get(sessionId));
    }

    public synchronized Optional<BattleSession> byPlayer(UUID playerId) {
        UUID sessionId = sessionByPlayer.get(playerId);
        return Optional.ofNullable(sessionId == null ? null : sessions.get(sessionId));
    }

    /**
     * Returns the active mob battle only when this player has accepted the host age category.
     * Players with a pending age-consent prompt are not active participants yet.
     */
    public synchronized Optional<BattleSession> activeBattleByPlayer(UUID playerId) {
        BattleSession session = byPlayer(playerId).orElse(null);
        if (session == null || session.state() != BattleSession.State.ACTIVE) return Optional.empty();
        boolean acceptedParticipant = session.participants().stream()
                .anyMatch(participant -> participant.playerId().equals(playerId)
                        && participant.acceptedHostCategory());
        return acceptedParticipant ? Optional.of(session) : Optional.empty();
    }

    /** True when a mob other than this player's current battle opponent tries to target them. */
    public synchronized boolean shouldSuppressMobAggro(UUID playerId, UUID mobId) {
        return activeBattleByPlayer(playerId)
                .map(session -> !session.mobId().equals(mobId))
                .orElse(false);
    }

    public synchronized boolean remove(UUID sessionId) {
        BattleSession removed = sessions.remove(sessionId);
        if (removed == null) return false;
        sessionByMob.remove(removed.mobId(), sessionId);
        for (BattleParticipant participant : removed.participants()) {
            sessionByPlayer.remove(participant.playerId(), sessionId);
        }
        return true;
    }

    /** Immutable snapshot used by the server lifecycle watcher; callers never mutate registry state. */
    public synchronized java.util.List<BattleSession> activeSessions() {
        return sessions.values().stream()
                .filter(session -> session.state() == BattleSession.State.ACTIVE)
                .toList();
    }

    public synchronized int size() { return sessions.size(); }
}
