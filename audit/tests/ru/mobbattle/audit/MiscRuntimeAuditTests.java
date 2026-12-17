package ru.mobbattle.audit;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.ForgeConfigSpec;
import org.junit.jupiter.api.Test;
import ru.mobbattle.battle.*;
import ru.mobbattle.network.BattleNetwork;
import ru.mobbattle.network.PlayerNicknameService;
import ru.mobbattle.progression.ProgressionSavedData;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class MiscRuntimeAuditTests {
    static { ForgeConfigSpec.LOADED = true; BattleNetwork.register(); }

    private static ServerPlayer join(MinecraftServer server, String name) {
        ServerPlayer p = new ServerPlayer(server, UUID.randomUUID(), name);
        server.getPlayerList().add(p);
        return p;
    }

    // ------------------------------------------------------------------ nickname validation (control)
    @Test
    void nickname_validAndInvalidFormats_control() {
        MinecraftServer server = new MinecraftServer();
        ServerPlayer a = join(server, "Alice");
        assertEquals(PlayerNicknameService.SaveResult.SAVED, PlayerNicknameService.save(a, " Ab_1 "));
        assertEquals("Ab_1", a.getPersistentData().getString("mobbattle_nickname"));
        assertEquals(PlayerNicknameService.SaveResult.INVALID, PlayerNicknameService.save(a, ""));
        assertEquals(PlayerNicknameService.SaveResult.INVALID, PlayerNicknameService.save(a, "toolong"));
        assertEquals(PlayerNicknameService.SaveResult.INVALID, PlayerNicknameService.save(a, "Ёж"));
        assertEquals(PlayerNicknameService.SaveResult.INVALID, PlayerNicknameService.save(a, "a b"));
        assertEquals(PlayerNicknameService.SaveResult.INVALID, PlayerNicknameService.save(a, null));
    }

    @Test
    void nickname_onlinePlayerNicknameIsReportedTaken_control() {
        MinecraftServer server = new MinecraftServer();
        ServerPlayer a = join(server, "Alice"), b = join(server, "Bob");
        assertEquals(PlayerNicknameService.SaveResult.SAVED, PlayerNicknameService.save(a, "Neo"));
        assertEquals(PlayerNicknameService.SaveResult.TAKEN, PlayerNicknameService.save(b, "NEO"));
    }

    // ------------------------------------------------------------------ H5
    @Test
    void nickname_ofOfflinePlayerCannotBeTakenByAnotherPlayer() {
        MinecraftServer server = new MinecraftServer();
        ServerPlayer a = join(server, "Alice");
        assertEquals(PlayerNicknameService.SaveResult.SAVED, PlayerNicknameService.save(a, "Neo"));
        server.getPlayerList().remove(a.getUUID());                  // Alice logs out; her nickname stays in her saved player data
        ServerPlayer b = join(server, "Bob");
        PlayerNicknameService.SaveResult r = PlayerNicknameService.save(b, "neo");
        System.out.println("EVIDENCE nickname-offline: second player's save(\"neo\") -> " + r);
        assertEquals(PlayerNicknameService.SaveResult.TAKEN, r, "uniqueness is checked only against ONLINE players");
    }

    // ------------------------------------------------------------------ progression persistence round trip
    @Test
    void progression_saveLoadRoundTripKeepsAllCounters() {
        ProgressionSavedData data = new ProgressionSavedData();
        UUID p1 = UUID.randomUUID(), p2 = UUID.randomUUID();
        data.recordGroupWin(List.of(p1, p2), List.of(p1, p2), "minecraft:zombie");
        data.recordGroupWin(List.of(p1), List.of(p1), "minecraft:zombie");
        data.recordModeMobDefeat(p1, BattleMode.RAP_BATTLE);
        data.recordPvpWin(p2);
        data.recordPvpWin(p2);
        ProgressionSavedData copy = ProgressionSavedData.load(data.save(new net.minecraft.nbt.CompoundTag()));
        assertEquals(data.getWins(p1, "minecraft:zombie"), copy.getWins(p1, "minecraft:zombie"));
        assertEquals(data.getWins(p2, "minecraft:zombie"), copy.getWins(p2, "minecraft:zombie"));
        assertEquals(1, copy.getModeMobDefeats(p1, BattleMode.RAP_BATTLE));
        assertEquals(2, copy.getPvpWins(p2));
        assertTrue(data.isDirty());
    }

    // ------------------------------------------------------------------ misc lifecycle checks
    @Test
    void lifecycle_sessionIsCancelledWhenMobDies_andPlayerBecomesFree() {
        MinecraftServer server = new MinecraftServer();
        ServerPlayer a = join(server, "Alice");
        BattleCoordinator coordinator = BattleServerRuntime.coordinator(server);
        BattleSession s = coordinator.create(UUID.randomUUID(), "minecraft:zombie",
                new BattleParticipant(a.getUUID(), AgeCategory.AGE_12, true, true),
                BattleMode.SPEED_TYPING, AgeCategory.AGE_12, Difficulty.LEVEL_1).orElseThrow();
        net.minecraft.world.entity.Mob mob = new net.minecraft.world.entity.Mob(s.mobId(), new net.minecraft.world.entity.EntityType<>("minecraft:zombie"));
        server.overworld().addEntity(mob);
        coordinator.start(s.id(), 0L);
        mob.setAlive(false);
        BattleServerLifecycleService.onServerTick(server);
        assertTrue(coordinator.byPlayer(a.getUUID()).isEmpty());
    }

    @Test
    void lifecycle_coopTimeoutGivesZeroToIdlePlayerAndFinishes() {
        MinecraftServer server = new MinecraftServer();
        ServerPlayer a = join(server, "Alice"), b = join(server, "Bob");
        BattleCoordinator coordinator = BattleServerRuntime.coordinator(server);
        BattleSession s = coordinator.create(UUID.randomUUID(), "minecraft:zombie",
                new BattleParticipant(a.getUUID(), AgeCategory.AGE_12, true, true),
                BattleMode.SPEED_TYPING, AgeCategory.AGE_12, Difficulty.LEVEL_1).orElseThrow();
        server.overworld().addEntity(new net.minecraft.world.entity.Mob(s.mobId(), new net.minecraft.world.entity.EntityType<>("minecraft:zombie")));
        coordinator.start(s.id(), 0L);
        assertEquals(BattleCoordinator.LateJoinResult.JOINED, coordinator.joinDuringOpening(a.getUUID(),
                new BattleParticipant(b.getUUID(), AgeCategory.AGE_12, true, true), 5L));
        // Four rounds, tick by tick; Alice answers every round, Bob stays idle and times out every round.
        long t = 0L;
        for (int i = 0; i < 40_000 && coordinator.bySessionId(s.id()).isPresent(); i++) {
            server.overworld().setGameTime(++t);
            if (s.roundPhase() == ru.mobbattle.battle.BattleRounds.Phase.PLAYER_TURN && !s.submittedAnswers().containsKey(a.getUUID()))
                coordinator.submitAnswer(s.id(), a.getUUID(), s.taskPrompt(), t);
            BattleServerLifecycleService.onServerTick(server);
        }
        assertTrue(coordinator.bySessionId(s.id()).isEmpty(), "session should be finished after four rounds");
        assertTrue(ru.mobbattle.network.BattleNetwork.CHANNEL.sent.stream().anyMatch(x -> x.player().equals(a.getUUID())
                && x.message() instanceof ru.mobbattle.network.BattleS2CPackets.BattleResultsS2C), "results screen missing");
        assertTrue(a.chat.isEmpty(), "battle output must not reach regular chat: " + a.chat);
    }
}
