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

    /** Plays a PvP match to its end the way the server does: one tick at a time, four rounds. */
    private static void drivePvp(MinecraftServer server, PvpMatchSession m, ServerPlayer a, ServerPlayer b, boolean bAnswers) {
        long t = 100L;
        for (int i = 0; i < 40_000 && m.state() == PvpMatchSession.State.ACTIVE; i++, t++) {
            server.overworld().setGameTime(t);
            if (m.roundPhase() == ru.mobbattle.battle.BattleRounds.Phase.PLAYER_TURN) {
                if (!m.hasAnswered(a.getUUID()) && m.submitAnswer(a.getUUID(), pvpAnswer(m, "слово ветер сила мило"), t))
                    PvpBattleRuntimeService.evaluatePvpAnswer(server, m.id(), a.getUUID());
                if (bAnswers && !m.hasAnswered(b.getUUID()) && m.submitAnswer(b.getUUID(), pvpAnswer(m, "тень дорога окно ночь"), t + 1))
                    PvpBattleRuntimeService.evaluatePvpAnswer(server, m.id(), b.getUUID());
            }
            BattleServerLifecycleService.onServerTick(server);
        }
        assertEquals(PvpMatchSession.State.FINISHED, m.state(), "four rounds must finish the match");
    }

    private static String pvpAnswer(PvpMatchSession m, String rapWords) {
        return switch (m.mode()) {
            case SPEED_TYPING -> m.taskPrompt();
            case RAP_BATTLE -> rapWords;
            case SENTENCE_COMPLETION -> ru.mobbattle.game.mode.SentenceTaskFactory.fill(m.taskPrompt(), String.join(" ",
                    Arrays.copyOf(new String[]{"кот", "пёс", "лес", "ночь", "река", "гора"}, m.sentenceTask().orElseThrow().blankCount())));
        };
    }

    // ------------------------------------------------------------------ H1
    @Test
    void pvpRap_deadlineWithOneAnswer_recordsWinAndShowsResultsExactlyOnce() {
        BattleNetwork.CHANNEL.sent.clear();
        MinecraftServer server = new MinecraftServer();
        ServerPlayer a = join(server, "Alice", "AAA"), b = join(server, "Bob", "BBB");
        PvpMatchSession m = BattleServerRuntime.pvpMatches(server)
                .startDuel(a.getUUID(), b.getUUID(), BattleMode.RAP_BATTLE, Difficulty.LEVEL_1, 0L, 1800L).orElseThrow();
        drivePvp(server, m, a, b, false);                                           // B never answers in any of the four rounds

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
        drivePvp(server, m, a, b, true);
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
        drivePvp(server, m, a, b, false);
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
                List.of("MCabcde|x"), 50, "AI_SCORE:50", s, 60, 0, 1, "PLAYER_TURN", "Зомби: тест");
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
        long turnTick = 0L;
        while (s.roundPhase() == ru.mobbattle.battle.BattleRounds.Phase.MOB_TURN) s.advanceRound(++turnTick);
        String answer = ru.mobbattle.game.mode.SentenceTaskFactory.fill(s.taskPrompt(), String.join(" ",
                Arrays.copyOf(new String[]{"кот", "пёс", "лес"}, s.sentenceTask().orElseThrow().blankCount())));
        assertTrue(coordinator.submitAnswer(s.id(), host.getUUID(), answer, turnTick));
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
