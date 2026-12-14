package ru.mobbattle.progression;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import ru.mobbattle.config.MobBattleConfig;
import ru.mobbattle.battle.BattleMode;

import java.util.Collection;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** World-persistent per-player, per-mob mastery. Stored on the overworld so dimensions share progress. */
public final class ProgressionSavedData extends SavedData {
    private static final String DATA_NAME = "mobbattle_progress";
    private final ProgressionStore store = new ProgressionStore(MobBattleConfig.WINS_TO_MASTER.get());

    public static ProgressionSavedData get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(ProgressionSavedData::load, ProgressionSavedData::new, DATA_NAME);
    }

    public int getWins(UUID playerId, String mobType) {
        return store.getWins(playerId, mobType);
    }

    public int minimumWins(Collection<UUID> playerIds, String mobType) {
        return store.minimumLevel(playerIds, mobType);
    }

    public Set<UUID> recordGroupWin(Collection<UUID> participants, Collection<UUID> winners, String mobType) {
        Set<UUID> advanced = store.recordGroupWin(participants, winners, mobType);
        if (!advanced.isEmpty()) setDirty();
        return advanced;
    }

    public int recordModeMobDefeat(UUID playerId, BattleMode mode) {
        int value = store.recordModeMobDefeat(playerId, mode);
        setDirty();
        return value;
    }

    public int getModeMobDefeats(UUID playerId, BattleMode mode) {
        return store.getModeMobDefeats(playerId, mode);
    }

    public int recordPvpWin(UUID playerId) {
        int value = store.recordPvpWin(playerId);
        setDirty();
        return value;
    }

    public int getPvpWins(UUID playerId) {
        return store.getPvpWins(playerId);
    }

    public boolean isMastered(UUID playerId, String mobType) {
        return store.isMastered(playerId, mobType);
    }

    public void recordWin(UUID playerId, String mobType, int groupMinimumWins) {
        int before = store.getWins(playerId, mobType);
        store.recordWin(playerId, mobType, groupMinimumWins);
        if (store.getWins(playerId, mobType) != before) setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag root) {
        CompoundTag players = new CompoundTag();
        for (Map.Entry<UUID, Map<String, Integer>> player : store.snapshotAll().entrySet()) {
            CompoundTag mobWins = new CompoundTag();
            for (Map.Entry<String, Integer> entry : player.getValue().entrySet()) {
                mobWins.putInt(entry.getKey(), entry.getValue());
            }
            players.put(player.getKey().toString(), mobWins);
        }
        root.put("players", players);
        CompoundTag modeWins = new CompoundTag();
        for (Map.Entry<UUID, Map<BattleMode, Integer>> player : store.snapshotAllModeMobDefeats().entrySet()) {
            CompoundTag counters = new CompoundTag();
            for (Map.Entry<BattleMode, Integer> entry : player.getValue().entrySet()) {
                counters.putInt(entry.getKey().name(), entry.getValue());
            }
            modeWins.put(player.getKey().toString(), counters);
        }
        root.put("mode_mob_defeats", modeWins);
        CompoundTag pvp = new CompoundTag();
        for (Map.Entry<UUID, Integer> entry : store.snapshotAllPvpWins().entrySet()) {
            pvp.putInt(entry.getKey().toString(), entry.getValue());
        }
        root.put("pvp_wins", pvp);
        return root;
    }

    public static ProgressionSavedData load(CompoundTag root) {
        ProgressionSavedData data = new ProgressionSavedData();
        CompoundTag players = root.getCompound("players");
        for (String playerKey : players.getAllKeys()) {
            UUID playerId;
            try { playerId = UUID.fromString(playerKey); }
            catch (IllegalArgumentException ignored) { continue; }
            CompoundTag mobWins = players.getCompound(playerKey);
            for (String mobType : mobWins.getAllKeys()) {
                data.store.restoreWinCount(playerId, mobType, mobWins.getInt(mobType));
            }
        }
        CompoundTag modeWins = root.getCompound("mode_mob_defeats");
        for (String playerKey : modeWins.getAllKeys()) {
            UUID playerId;
            try { playerId = UUID.fromString(playerKey); }
            catch (IllegalArgumentException ignored) { continue; }
            CompoundTag counters = modeWins.getCompound(playerKey);
            for (String modeKey : counters.getAllKeys()) {
                try {
                    BattleMode mode = BattleMode.valueOf(modeKey);
                    data.store.restoreModeMobDefeats(playerId, mode, counters.getInt(modeKey));
                } catch (IllegalArgumentException ignored) {
                    // Unknown future/legacy mode keys are safely ignored.
                }
            }
        }
        CompoundTag pvp = root.getCompound("pvp_wins");
        for (String playerKey : pvp.getAllKeys()) {
            UUID playerId;
            try { playerId = UUID.fromString(playerKey); }
            catch (IllegalArgumentException ignored) { continue; }
            data.store.restorePvpWins(playerId, pvp.getInt(playerKey));
        }
        return data;
    }
}
