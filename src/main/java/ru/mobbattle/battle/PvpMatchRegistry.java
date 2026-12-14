package ru.mobbattle.battle;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Server-local registry for active direct-hit PvP duels; no queue or matchmaking. */
public final class PvpMatchRegistry {
    private final Map<UUID, PvpMatchSession> matchesByPlayer = new LinkedHashMap<>();
    private final Map<UUID, PvpMatchSession> matchesById = new LinkedHashMap<>();

    /** Creates a duel directly from a player-hit event; there is no queue or opponent search. */
    public synchronized Optional<PvpMatchSession> startDuel(UUID attackerId, UUID targetId,
            BattleMode mode, Difficulty difficulty, long currentGameTime, long durationTicks) {
        Objects.requireNonNull(attackerId, "attackerId");
        Objects.requireNonNull(targetId, "targetId");
        if (attackerId.equals(targetId) || mode == null || difficulty == null
                || matchesByPlayer.containsKey(attackerId) || matchesByPlayer.containsKey(targetId)) {
            return Optional.empty();
        }
        PvpMatchSession match = new PvpMatchSession(attackerId, targetId, mode, difficulty,
                currentGameTime, durationTicks);
        matchesById.put(match.id(), match);
        matchesByPlayer.put(attackerId, match);
        matchesByPlayer.put(targetId, match);
        return Optional.of(match);
    }

    public synchronized boolean isMatched(UUID playerId) { return matchesByPlayer.containsKey(playerId); }
    public synchronized boolean isBusy(UUID playerId) { return isMatched(playerId); }
    public synchronized Optional<PvpMatchSession> matchForPlayer(UUID playerId) {
        return Optional.ofNullable(matchesByPlayer.get(playerId));
    }
    public synchronized Optional<PvpMatchSession> matchById(UUID matchId) {
        return Optional.ofNullable(matchesById.get(matchId));
    }
    public synchronized List<PvpMatchSession> activeMatches() { return List.copyOf(matchesById.values()); }

    /** A disconnect is a technical forfeit, not a neutral cancellation. */
    public synchronized Optional<UUID> cancelForPlayer(UUID playerId) {
        PvpMatchSession match = matchesByPlayer.get(playerId);
        if (match == null) return Optional.empty();
        UUID opponent = match.opponentOf(playerId);
        if (match.state() == PvpMatchSession.State.ACTIVE) match.forfeit(playerId);
        if (match.state() == PvpMatchSession.State.FINISHED
                || match.state() == PvpMatchSession.State.CANCELLED) removeMatch(match);
        return Optional.ofNullable(opponent);
    }

    /** Finished matches are retained until the result has been sent to both players. */
    public synchronized boolean removeFinished(PvpMatchSession match) {
        if (match == null || match.state() != PvpMatchSession.State.FINISHED) return false;
        if (matchesById.get(match.id()) != match) return false;
        removeMatch(match);
        return true;
    }

    private void removeMatch(PvpMatchSession match) {
        matchesById.remove(match.id(), match);
        matchesByPlayer.remove(match.firstPlayer(), match);
        matchesByPlayer.remove(match.secondPlayer(), match);
    }

}
