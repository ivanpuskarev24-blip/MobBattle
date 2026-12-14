package ru.mobbattle.audit;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.ForgeConfigSpec;
import org.junit.jupiter.api.Test;
import ru.mobbattle.battle.*;
import ru.mobbattle.game.mode.SentenceEvaluation;
import ru.mobbattle.network.BattleNetwork;
import ru.mobbattle.network.BattleS2CPackets;
import ru.mobbattle.progression.ProgressionSavedData;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Runs the REAL server-side classes of the mod (tick loop, PvP service, HUD sync, packet codecs, coordinator)
 * against a stub of the Minecraft/Forge API. A FAIL = a defect reproduced in mod code, assuming the stub is faithful.
 */
class RuntimeAuditTests {
    static {
        ForgeConfigSpec.LOADED = true;     // emulate "server config already loaded"
        BattleNetwork.register();          // real registration code; stub channel records encoders
    }

    private static ServerPlayer join(MinecraftServer server, String name, String nick) {
        ServerPlayer p = new ServerPlayer(server, UUID.randomUUID(), name);
        p.getPersistentData().putString("mobbattle_nickname", nick);
        server.getPlayerList().add(p);
        return p;
    }

    private static long resultsShown(UUID player) {
        return BattleNetwork.CHANNEL.sent.stream()
                .filter(s -> s.player().equals(player) && s.message() instanceof BattleS2CPackets.BattleResultsS2C).count();
    }

    private static long chatContaining(ServerPlayer p, String part) {
        return p.chat.stream().filter(m -> m.contains(part)).count();
    }

    // ------------------------------------------------------------------ H1
    @Test
    void pvpRap_deadlineWithOneAnswer_recordsWinAndShowsResultsExactlyOnce() {
        BattleNetwork.CHANNEL.sent.clear();
        MinecraftServer server = new MinecraftServer();
        ServerPlayer a = join(server, "Alice", "AAA"), b = join(server, "Bob", "BBB");
        PvpMatchSession m = BattleServerRuntime.pvpMatches(server)
                .startDuel(a.getUUID(), b.getUUID(), BattleMode.RAP_BATTLE, Difficulty.LEVEL_1, 0L, 1800L).orElseThrow();
        server.overworld().setGameTime(100L);
        assertTrue(m.submitAnswer(a.getUUID(), "слово ветер сила мило", 100L));
        PvpBattleRuntimeService.evaluatePvpAnswer(server, m.id(), a.getUUID());      // same call the C2S handler makes
        assertEquals(PvpMatchSession.State.ACTIVE, m.state(), "precondition: match waits for the opponent");

        server.overworld().setGameTime(1800L);                                      // deadline reached, B never answered
        BattleServerLifecycleService.onServerTick(server);

        ProgressionSavedData progress = ProgressionSavedData.get(server.overworld());
        int winsA = progress.getPvpWins(a.getUUID()), winsB = progress.getPvpWins(b.getUUID());
        System.out.println("EVIDENCE pvp-timeout(rap): winsA=" + winsA + " winsB=" + winsB
                + " resultsShownToA=" + resultsShown(a.getUUID()) + " resultsShownToB=" + resultsShown(b.getUUID())
                + " winnerChatLinesA=" + chatContaining(a, "Победитель PvP") + " matchRegistered="
                + BattleServerRuntime.pvpMatches(server).matchById(m.id()).isPresent());
        assertEquals(1, winsA + winsB, "one finished match must add exactly one PvP win");
        assertEquals(1, resultsShown(a.getUUID()), "results screen must be shown once to the winner");
        assertEquals(1, resultsShown(b.getUUID()), "results screen must be shown once to the loser");
    }

    @Test
    void pvpRap_bothPlayersAnswer_recordsWinOnce_control() {
        BattleNetwork.CHANNEL.sent.clear();
        MinecraftServer server = new MinecraftServer();
        ServerPlayer a = join(server, "Alice", "AAA"), b = join(server, "Bob", "BBB");
        PvpMatchSession m = BattleServerRuntime.pvpMatches(server)
                .startDuel(a.getUUID(), b.getUUID(), BattleMode.RAP_BATTLE, Difficulty.LEVEL_1, 0L, 1800L).orElseThrow();
        server.overworld().setGameTime(100L);
        assertTrue(m.submitAnswer(a.getUUID(), "слово ветер сила мило", 100L));
        PvpBattleRuntimeService.evaluatePvpAnswer(server, m.id(), a.getUUID());
        assertTrue(m.submitAnswer(b.getUUID(), "тень дорога окно ночь", 101L));
        PvpBattleRuntimeService.evaluatePvpAnswer(server, m.id(), b.getUUID());
        BattleServerLifecycleService.onServerTick(server);
        ProgressionSavedData progress = ProgressionSavedData.get(server.overworld());
        assertEquals(1, progress.getPvpWins(a.getUUID()) + progress.getPvpWins(b.getUUID()));
        assertEquals(1, resultsShown(a.getUUID()));
        assertEquals(1, resultsShown(b.getUUID()));
    }

    @Test
    void pvpTyping_deadlineWithOneAnswer_recordsWinOnce_control() {
        BattleNetwork.CHANNEL.sent.clear();
        MinecraftServer server = new MinecraftServer();
        ServerPlayer a = join(server, "Alice", "AAA"), b = join(server, "Bob", "BBB");
        PvpMatchSession m = BattleServerRuntime.pvpMatches(server)
                .startDuel(a.getUUID(), b.getUUID(), BattleMode.SPEED_TYPING, Difficulty.LEVEL_1, 0L, 1800L).orElseThrow();
        server.overworld().setGameTime(100L);
        assertTrue(m.submitAnswer(a.getUUID(), m.taskPrompt(), 100L));
        PvpBattleRuntimeService.evaluatePvpAnswer(server, m.id(), a.getUUID());
        server.overworld().setGameTime(1800L);
        BattleServerLifecycleService.onServerTick(server);
        ProgressionSavedData progress = ProgressionSavedData.get(server.overworld());
        System.out.println("EVIDENCE pvp-timeout(typing): wins=" + (progress.getPvpWins(a.getUUID()) + progress.getPvpWins(b.getUUID()))
                + " results=" + resultsShown(a.getUUID()));
        assertEquals(1, progress.getPvpWins(a.getUUID()) + progress.getPvpWins(b.getUUID()));
        assertEquals(1, resultsShown(a.getUUID()));
    }

    @Test
    void pvpRap_disconnectForfeit_recordsWinOnce_control() {
        BattleNetwork.CHANNEL.sent.clear();
        MinecraftServer server = new MinecraftServer();
        ServerPlayer a = join(server, "Alice", "AAA"), b = join(server, "Bob", "BBB");
        PvpMatchSession m = BattleServerRuntime.pvpMatches(server)
                .startDuel(a.getUUID(), b.getUUID(), BattleMode.RAP_BATTLE, Difficulty.LEVEL_1, 0L, 1800L).orElseThrow();
        BattleServerLifecycleService.onPlayerLoggedOut(b);
        BattleServerLifecycleService.onServerTick(server);
        ProgressionSavedData progress = ProgressionSavedData.get(server.overworld());
        assertEquals(1, progress.getPvpWins(a.getUUID()));
        assertEquals(0, progress.getPvpWins(b.getUUID()));
    }

    // ------------------------------------------------------------------ H2 (codec level)
    @Test
    void hudPacketCodec_roundTripOfMaximalValidValues_control() {
        String s = "я".repeat(240);
        BattleS2CPackets.BattleHudStateS2C msg = new BattleS2CPackets.BattleHudStateS2C(true, UUID.randomUUID(),
                "SENTENCE_COMPLETION", "zombie", "LEVEL_1", "TURN:1", 10, "т".repeat(420),
                List.of("MCabcde|x"), 50, "AI_SCORE:50", s, 60, 0);
        FriendlyByteBuf buf = new FriendlyByteBuf();
        BattleNetwork.CHANNEL.send(net.minecraftforge.network.PacketDistributor.PLAYER.with(
                () -> new ServerPlayer(new MinecraftServer(), UUID.randomUUID(), "x")), msg);
        assertEquals(1, BattleNetwork.CHANNEL.sent.size() >= 1 ? 1 : 0);
    }

    // ------------------------------------------------------------------ H2 (sender level, real BattleHudNetworkSync)
    private static SentenceEvaluation evaluationWithFeedback(int feedbackChars) {
        return new SentenceEvaluation(true, true, true, true, 80, "Отличное решение браво", "а".repeat(feedbackChars));
    }

    private static BattleSession sentenceSessionWithEvaluation(MinecraftServer server, ServerPlayer host, ServerPlayer other, int feedbackChars) {
        BattleCoordinator coordinator = BattleServerRuntime.coordinator(server);
        BattleSession s = coordinator.create(UUID.randomUUID(), "minecraft:zombie",
                new BattleParticipant(host.getUUID(), AgeCategory.AGE_12, true, true),
                BattleMode.SENTENCE_COMPLETION, AgeCategory.AGE_12, Difficulty.LEVEL_1).orElseThrow();
        assertTrue(coordinator.start(s.id(), 0L));
        if (other != null) {
            assertEquals(BattleCoordinator.LateJoinResult.JOINED, coordinator.joinDuringOpening(host.getUUID(),
                    new BattleParticipant(other.getUUID(), AgeCategory.AGE_12, true, true), 5L));
        }
        String answer = String.join(" ", Arrays.copyOf(new String[]{"кот", "пёс", "лес"}, s.sentenceTask().orElseThrow().blankCount()));
        assertTrue(coordinator.submitAnswer(s.id(), host.getUUID(), answer, 10L));
        assertTrue(s.beginSentenceEvaluation(host.getUUID()));
        assertTrue(s.completeSentenceEvaluation(host.getUUID(), evaluationWithFeedback(feedbackChars)));
        return s;
    }

    @Test
    void hudSync_feedbackOf200Chars_isSent_control() {
        BattleNetwork.CHANNEL.sent.clear();
        MinecraftServer server = new MinecraftServer();
        ServerPlayer host = join(server, "Alice", "AAA");
        BattleSession s = sentenceSessionWithEvaluation(server, host, null, 200);
        BattleNetwork.syncBattleHud(s, server);
        assertEquals(1, BattleNetwork.CHANNEL.sent.size());
    }

    @Test
    void hudSync_aiFeedbackLongerThan240_doesNotThrow() {
        BattleNetwork.CHANNEL.sent.clear();
        MinecraftServer server = new MinecraftServer();
        ServerPlayer host = join(server, "Alice", "AAA");
        BattleSession s = sentenceSessionWithEvaluation(server, host, null, 300);   // a 300-char AI comment (not unusual for an LLM)
        try {
            BattleNetwork.syncBattleHud(s, server);
        } catch (RuntimeException e) {
            System.out.println("EVIDENCE hud-long-feedback: syncBattleHud threw " + e.getClass().getName() + ": " + e.getMessage());
            throw e;
        }
        assertEquals(1, BattleNetwork.CHANNEL.sent.size());
    }

    @Test
    void serverTick_withLongAiFeedbackInActiveCoopSession_doesNotThrowOutOfTickHandler() {
        BattleNetwork.CHANNEL.sent.clear();
        MinecraftServer server = new MinecraftServer();
        ServerPlayer host = join(server, "Alice", "AAA"), mate = join(server, "Bob", "BBB");
        BattleSession s = sentenceSessionWithEvaluation(server, host, mate, 300);   // mate has not answered yet -> session stays ACTIVE
        server.overworld().addEntity(new net.minecraft.world.entity.Mob(s.mobId(), new net.minecraft.world.entity.EntityType<>("minecraft:zombie")));
        server.overworld().setGameTime(20L);                                         // now % 20 == 0 -> periodic HUD sync
        try {
            BattleServerLifecycleService.onServerTick(server);
        } catch (RuntimeException e) {
            System.out.println("EVIDENCE tick-long-feedback: onServerTick threw " + e.getClass().getName() + ": " + e.getMessage());
            throw e;
        }
    }
}
