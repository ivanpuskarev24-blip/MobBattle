package ru.mobbattle;

import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.common.MinecraftForge;
import net.minecraft.resources.ResourceLocation;
import ru.mobbattle.battle.CombatProtectionEvents;
import ru.mobbattle.battle.MasteryEvents;
import ru.mobbattle.battle.MobChallengeManager;
import ru.mobbattle.battle.BattleServerRuntime;
import ru.mobbattle.battle.BattleJoinEvents;
import ru.mobbattle.battle.PlayerDuelEvents;
import ru.mobbattle.battle.NicknameLoginEvents;
import ru.mobbattle.battle.BattleMovementLockEvents;
import ru.mobbattle.network.BattleNetwork;
import ru.mobbattle.config.MobBattleConfig;

@Mod(MobBattle.MOD_ID)
public final class MobBattle {
    public static final String MOD_ID = "mobbattle";
    public static ResourceLocation id(String path) { return new ResourceLocation(MOD_ID, path); }

    public MobBattle() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        MobBattleConfig.register();
        MinecraftForge.EVENT_BUS.register(new CombatProtectionEvents());
        MinecraftForge.EVENT_BUS.register(new MasteryEvents());
        MinecraftForge.EVENT_BUS.register(new MobChallengeManager());
        MinecraftForge.EVENT_BUS.register(new BattleServerRuntime());
        MinecraftForge.EVENT_BUS.register(new BattleJoinEvents());
        MinecraftForge.EVENT_BUS.register(new PlayerDuelEvents());
        MinecraftForge.EVENT_BUS.register(new NicknameLoginEvents());
        MinecraftForge.EVENT_BUS.register(new BattleMovementLockEvents());
        BattleNetwork.register();
        ModEntities.ENTITY_TYPES.register(modBus);
        ModItems.ITEMS.register(modBus);
    }
}
