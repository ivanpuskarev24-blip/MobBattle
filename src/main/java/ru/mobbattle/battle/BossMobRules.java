package ru.mobbattle.battle;

import net.minecraft.world.entity.Mob;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Set;

/**
 * Vanilla boss-like encounters are deliberately excluded from ordinary mob
 * challenge and mastery auto-defeat flows. Warden is included even though
 * vanilla does not expose a boss bar for it: its encounter role in this mod is
 * special and must not be treated as a farmable ordinary hostile mob.
 */
public final class BossMobRules {
    private static final Set<String> VANILLA_BOSS_IDS = Set.of(
            "minecraft:ender_dragon",
            "minecraft:wither",
            "minecraft:warden"
    );

    private BossMobRules() { }

    public static boolean isBossLike(Mob mob) {
        if (mob == null) return false;
        var key = ForgeRegistries.ENTITY_TYPES.getKey(mob.getType());
        return key != null && isBossTypeId(key.toString());
    }

    /** Pure ID-based predicate, also usable by tests and progression tooling. */
    public static boolean isBossTypeId(String entityTypeId) {
        return entityTypeId != null && VANILLA_BOSS_IDS.contains(entityTypeId);
    }
}
