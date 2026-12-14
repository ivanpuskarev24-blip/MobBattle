package ru.mobbattle.progression;

import ru.mobbattle.battle.BattleMode;
import java.util.*;

public final class ProgressionStore {
    public static final int WINS_TO_MASTER = 5;
    private final int winsToMaster;
    private final Map<UUID, Map<String, Integer>> wins = new HashMap<>();
    private final Map<UUID, EnumMap<BattleMode, Integer>> modeMobDefeats = new HashMap<>();
    private final Map<UUID, Integer> pvpWins = new HashMap<>();

    public ProgressionStore() { this(WINS_TO_MASTER); }

    public ProgressionStore(int winsToMaster) {
        this.winsToMaster = Math.max(1, Math.min(100, winsToMaster));
    }

    public int winsToMaster() { return winsToMaster; }

    public synchronized int getWins(UUID playerId, String mobType) {
        return wins.getOrDefault(playerId, Map.of()).getOrDefault(mobType, 0);
    }

    /** Restores a persisted mob-win counter without replaying individual victories. */
    public synchronized void restoreWinCount(UUID playerId, String mobType, int count) {
        Objects.requireNonNull(playerId, "playerId");
        if (mobType == null || mobType.isBlank() || mobType.length() > 256) return;
        int bounded = Math.max(0, Math.min(winsToMaster, count));
        Map<String, Integer> playerWins = wins.computeIfAbsent(playerId, ignored -> new HashMap<>());
        if (bounded == 0) playerWins.remove(mobType);
        else playerWins.put(mobType, bounded);
        if (playerWins.isEmpty()) wins.remove(playerId);
    }

    /** Restores a mode-specific counter in constant time, with the same bound as NBT loading. */
    public synchronized void restoreModeMobDefeats(UUID playerId, BattleMode mode, int count) {
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(mode, "mode");
        int bounded = Math.max(0, Math.min(1_000_000, count));
        EnumMap<BattleMode, Integer> counters = modeMobDefeats.computeIfAbsent(
                playerId, ignored -> new EnumMap<>(BattleMode.class));
        if (bounded == 0) counters.remove(mode);
        else counters.put(mode, bounded);
        if (counters.isEmpty()) modeMobDefeats.remove(playerId);
    }

    /** Restores a PvP counter in constant time, independently of mob progression. */
    public synchronized void restorePvpWins(UUID playerId, int count) {
        Objects.requireNonNull(playerId, "playerId");
        int bounded = Math.max(0, Math.min(1_000_000, count));
        if (bounded == 0) pvpWins.remove(playerId);
        else pvpWins.put(playerId, bounded);
    }

    /** Records one confirmed mob defeat in exactly one mode-specific counter. */
    public synchronized int recordModeMobDefeat(UUID playerId, BattleMode mode) {
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(mode, "mode");
        EnumMap<BattleMode, Integer> counters = modeMobDefeats.computeIfAbsent(
                playerId, ignored -> new EnumMap<>(BattleMode.class));
        int next = counters.getOrDefault(mode, 0) + 1;
        counters.put(mode, next);
        return next;
    }

    public synchronized int getModeMobDefeats(UUID playerId, BattleMode mode) {
        return modeMobDefeats.getOrDefault(playerId, new EnumMap<>(BattleMode.class))
                .getOrDefault(mode, 0);
    }

    public synchronized Map<BattleMode, Integer> snapshotModeMobDefeats(UUID playerId) {
        EnumMap<BattleMode, Integer> copy = new EnumMap<>(BattleMode.class);
        copy.putAll(modeMobDefeats.getOrDefault(playerId, new EnumMap<>(BattleMode.class)));
        return Collections.unmodifiableMap(copy);
    }

    public synchronized Map<UUID, Map<BattleMode, Integer>> snapshotAllModeMobDefeats() {
        Map<UUID, Map<BattleMode, Integer>> copy = new HashMap<>();
        modeMobDefeats.forEach((id, counters) -> copy.put(id, Map.copyOf(counters)));
        return Map.copyOf(copy);
    }

    /** PvP victories are deliberately separate from mob mastery and mode-specific mob counters. */
    public synchronized int recordPvpWin(UUID playerId) {
        Objects.requireNonNull(playerId, "playerId");
        int next = pvpWins.getOrDefault(playerId, 0) + 1;
        pvpWins.put(playerId, next);
        return next;
    }

    public synchronized int getPvpWins(UUID playerId) {
        return pvpWins.getOrDefault(playerId, 0);
    }

    public synchronized Map<UUID, Integer> snapshotAllPvpWins() {
        return Map.copyOf(pvpWins);
    }

    public synchronized boolean isMastered(UUID playerId, String mobType) {
        return getWins(playerId, mobType) >= winsToMaster;
    }

    public synchronized void recordWin(UUID playerId, String mobType, int groupMinimumWins) {
        int current = getWins(playerId, mobType);
        // Only a player whose wins exactly match the group minimum advances.
        if (current == groupMinimumWins && current < winsToMaster) {
            wins.computeIfAbsent(playerId, ignored -> new HashMap<>()).put(mobType, current + 1);
        }
    }

    public synchronized int minimumLevel(Collection<UUID> players, String mobType) {
        return players.stream().mapToInt(id -> getWins(id, mobType)).min().orElse(0);
    }

    /** Awards only winning participants whose progress matched the group's minimum before the battle. */
    public synchronized Set<UUID> recordGroupWin(Collection<UUID> participants, Collection<UUID> winners, String mobType) {
        int minimum = minimumLevel(participants, mobType);
        Set<UUID> participantSet = Set.copyOf(participants);
        Set<UUID> advanced = new HashSet<>();
        for (UUID winner : winners) {
            if (!participantSet.contains(winner) || getWins(winner, mobType) != minimum || minimum >= winsToMaster) continue;
            recordWin(winner, mobType, minimum);
            advanced.add(winner);
        }
        return Set.copyOf(advanced);
    }

    public synchronized Map<String, Integer> snapshot(UUID playerId) {
        return Map.copyOf(wins.getOrDefault(playerId, Map.of()));
    }

    public synchronized Map<UUID, Map<String, Integer>> snapshotAll() {
        Map<UUID, Map<String, Integer>> copy = new HashMap<>();
        wins.forEach((playerId, mobWins) -> copy.put(playerId, Map.copyOf(mobWins)));
        return Map.copyOf(copy);
    }
}
