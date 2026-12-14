package ru.mobbattle.network;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.Map;
import java.util.UUID;

/** World-persistent nickname reservations, including players who are currently offline. */
public final class NicknameSavedData extends SavedData {
    private static final String DATA_NAME = "mobbattle_nicknames";
    private final NicknameRegistry registry = new NicknameRegistry();

    public static NicknameSavedData get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage()
                .computeIfAbsent(NicknameSavedData::load, NicknameSavedData::new, DATA_NAME);
    }

    public boolean claim(UUID playerId, String nickname) {
        boolean accepted = registry.claim(playerId, nickname);
        if (accepted) setDirty();
        return accepted;
    }

    public boolean importLegacy(UUID playerId, String nickname) {
        boolean accepted = registry.importLegacy(playerId, nickname);
        if (accepted && nickname != null && !nickname.isBlank()) setDirty();
        return accepted;
    }

    public String getNickname(UUID playerId) { return registry.get(playerId); }

    @Override public CompoundTag save(CompoundTag root) {
        CompoundTag entries = new CompoundTag();
        for (Map.Entry<UUID, String> entry : registry.snapshot().entrySet()) {
            entries.putString(entry.getKey().toString(), entry.getValue());
        }
        root.put("nicknames", entries);
        return root;
    }

    public static NicknameSavedData load(CompoundTag root) {
        NicknameSavedData data = new NicknameSavedData();
        CompoundTag entries = root.getCompound("nicknames");
        for (String key : entries.getAllKeys()) {
            try {
                data.registry.restore(UUID.fromString(key), entries.getString(key));
            } catch (IllegalArgumentException ignored) {
                // Ignore malformed UUIDs in old/corrupt world data.
            }
        }
        return data;
    }
}
