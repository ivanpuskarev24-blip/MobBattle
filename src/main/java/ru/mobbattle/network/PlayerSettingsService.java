package ru.mobbattle.network;

import net.minecraft.server.level.ServerPlayer;
import ru.mobbattle.battle.AgeCategory;
import ru.mobbattle.battle.BattleMode;
import ru.mobbattle.battle.BattleServerRuntime;
import ru.mobbattle.battle.PlayerBattleSettings;

/** Server-side validation and persistence for per-player Mob Battle settings. */
public final class PlayerSettingsService {
    public enum SaveResult { SAVED, BUSY, INVALID }

    private PlayerSettingsService() {}

    public static boolean isBusy(ServerPlayer player) {
        return player == null || player.getServer() == null
                || BattleServerRuntime.isPlayerBusy(player.getServer(), player.getUUID());
    }

    public static SaveResult save(ServerPlayer player, String ageCategory, String preferredMode) {
        if (player == null || player.getServer() == null) return SaveResult.INVALID;
        if (isBusy(player)) return SaveResult.BUSY;
        try {
            AgeCategory age = AgeCategory.valueOf(ageCategory);
            BattleMode mode = BattleMode.valueOf(preferredMode);
            new PlayerBattleSettings(age, mode).save(player);
            return SaveResult.SAVED;
        } catch (IllegalArgumentException | NullPointerException ignored) {
            return SaveResult.INVALID;
        }
    }
}
