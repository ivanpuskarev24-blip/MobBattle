package ru.mobbattle.battle;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;

/** Per-player settings stored in player NBT and therefore preserved across reconnects. */
public record PlayerBattleSettings(AgeCategory ageCategory, BattleMode preferredMode) {
    private static final String ROOT_KEY = "mobbattle_settings";

    public PlayerBattleSettings {
        if (ageCategory == null) ageCategory = AgeCategory.AGE_12;
        if (preferredMode == null) preferredMode = BattleMode.SENTENCE_COMPLETION;
    }

    public static PlayerBattleSettings load(Player player) {
        CompoundTag root = player.getPersistentData().getCompound(ROOT_KEY);
        AgeCategory age = parseAge(root.getString("ageCategory"));
        BattleMode mode = parseMode(root.getString("preferredMode"));
        return new PlayerBattleSettings(age, mode);
    }

    public void save(Player player) {
        CompoundTag root = new CompoundTag();
        root.putString("ageCategory", ageCategory.name());
        root.putString("preferredMode", preferredMode.name());
        player.getPersistentData().put(ROOT_KEY, root);
    }

    private static AgeCategory parseAge(String value) {
        try { return value.isBlank() ? AgeCategory.AGE_12 : AgeCategory.valueOf(value); }
        catch (IllegalArgumentException ignored) { return AgeCategory.AGE_12; }
    }

    private static BattleMode parseMode(String value) {
        try { return value.isBlank() ? BattleMode.SENTENCE_COMPLETION : BattleMode.valueOf(value); }
        catch (IllegalArgumentException ignored) { return BattleMode.SENTENCE_COMPLETION; }
    }
}
