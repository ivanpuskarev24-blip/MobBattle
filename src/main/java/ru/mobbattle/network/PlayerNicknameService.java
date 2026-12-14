package ru.mobbattle.network;

import net.minecraft.server.level.ServerPlayer;

/** Validates and persists player-selected Mob Battle nicknames on the logical server thread. */
public final class PlayerNicknameService {
    public enum SaveResult { SAVED, INVALID, TAKEN }

    private static final String NBT_KEY = "mobbattle_nickname";

    private PlayerNicknameService() {}

    public static SaveResult save(ServerPlayer player, String rawNickname) {
        if (player == null || player.getServer() == null) return SaveResult.INVALID;
        String nickname = rawNickname == null ? "" : rawNickname.trim();
        if (!nickname.matches("[A-Za-z0-9_]{1,5}")) return SaveResult.INVALID;

        NicknameSavedData names = NicknameSavedData.get(player.serverLevel());
        if (!names.claim(player.getUUID(), nickname)) return SaveResult.TAKEN;
        player.getPersistentData().putString(NBT_KEY, nickname);
        return SaveResult.SAVED;
    }

    /** Migrates a nickname saved in the player's entity data before global reservations existed. */
    public static boolean migrateLegacy(ServerPlayer player) {
        if (player == null || player.getServer() == null) return false;
        String nickname = player.getPersistentData().getString(NBT_KEY);
        if (nickname == null || nickname.isBlank()) return true;
        boolean accepted = NicknameSavedData.get(player.serverLevel()).importLegacy(player.getUUID(), nickname);
        if (!accepted) player.getPersistentData().remove(NBT_KEY);
        return accepted;
    }
}
