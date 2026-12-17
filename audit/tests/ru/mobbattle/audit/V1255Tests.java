package ru.mobbattle.audit;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.ForgeConfigSpec;
import org.junit.jupiter.api.Test;
import ru.mobbattle.ai.AiJudge;
import ru.mobbattle.battle.*;
import ru.mobbattle.game.mode.*;
import ru.mobbattle.dialogue.OfflineBattleJudge;
import ru.mobbattle.network.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class V1255Tests {
    static { ForgeConfigSpec.LOADED = true; BattleNetwork.register(); }
    private static ServerPlayer join(MinecraftServer s, String n, String nick) {
        ServerPlayer p = new ServerPlayer(s, UUID.randomUUID(), n);
        if (nick != null) p.getPersistentData().putString("mobbattle_nickname", nick);
        s.getPlayerList().add(p); return p;
    }

    @Test void localJudgeFeedback_throughRealHudSyncAndTick_allMobsAndLevels() {
        int sessions = 0, maxSent = 0;
        for (String mob : new String[]{"minecraft:zombie","minecraft:ender_dragon","minecraft:warden","somemod:very_long_modded_creature_identifier_name_x"})
        for (Difficulty d : Difficulty.values()) {
            BattleNetwork.CHANNEL.sent.clear();
            MinecraftServer server = new MinecraftServer();
            ServerPlayer host = join(server, "Alice", "AAA"), mate = join(server, "Bob", "BBB");
            BattleCoordinator c = BattleServerRuntime.coordinator(server);
            BattleSession s = c.create(UUID.randomUUID(), mob, new BattleParticipant(host.getUUID(), AgeCategory.AGE_12, true, true),
                    BattleMode.SENTENCE_COMPLETION, AgeCategory.AGE_12, d).orElseThrow();
            assertTrue(c.start(s.id(), 0L));
            assertEquals(BattleCoordinator.LateJoinResult.JOINED, c.joinDuringOpening(host.getUUID(),
                    new BattleParticipant(mate.getUUID(), AgeCategory.AGE_12, true, true), 5L));
            server.overworld().addEntity(new net.minecraft.world.entity.Mob(s.mobId(), new net.minecraft.world.entity.EntityType<>(mob)));
            long turn = 5L;
            while (s.roundPhase() == ru.mobbattle.battle.BattleRounds.Phase.MOB_TURN) s.advanceRound(++turn);
            String ans = ru.mobbattle.game.mode.SentenceTaskFactory.fill(s.taskPrompt(), String.join(" ",
                    Arrays.copyOf("кот пёс лес дом ночь море гора".split(" "), s.sentenceTask().orElseThrow().blankCount())));
            assertTrue(c.submitAnswer(s.id(), host.getUUID(), ans, turn));
            BattleServerRuntime.evaluateSentenceAnswer(server, s.id(), host.getUUID()); server.runPendingTasks(); assertTrue(s.sentenceEvaluation(host.getUUID()).isPresent(), "local evaluation must be stored");
            server.overworld().setGameTime(20L);
            BattleServerLifecycleService.onServerTick(server);   // must not throw
            BattleNetwork.syncBattleHud(s, server);              // must not throw
            sessions++;
            var ev = s.sentenceEvaluation(host.getUUID());
            if (ev.isPresent()) maxSent = Math.max(maxSent, (ev.get().verdict() + " · " + ev.get().feedback()).length());
        }
        System.out.println("EVIDENCE local-e2e-hud: sessions=" + sessions + " rawFeedbackMax=" + maxSent + " (sync did not throw)");
        assertTrue(sessions == 20);
    }

    @Test void nickname_offlineOwnerStillReserved_viaRealService() {
        MinecraftServer server = new MinecraftServer();
        ServerPlayer a = join(server, "A", null), b = join(server, "B", null);
        assertEquals(PlayerNicknameService.SaveResult.SAVED, PlayerNicknameService.save(a, "Neo"));
        server.getPlayerList().remove(a.getUUID());       // offline
        assertEquals(PlayerNicknameService.SaveResult.TAKEN, PlayerNicknameService.save(b, "neo"));
        assertEquals(PlayerNicknameService.SaveResult.SAVED, PlayerNicknameService.save(a, "NEO"));  // owner may re-case own name
    }

    @Test void nickname_savedDataRoundTrip_andMalformedEntries() {
        NicknameSavedData d = new NicknameSavedData();
        UUID u1 = UUID.randomUUID(), u2 = UUID.randomUUID();
        assertTrue(d.claim(u1, "Neo")); assertTrue(d.claim(u2, "Max"));
        CompoundTag t = d.save(new CompoundTag());
        t.getCompound("nicknames").putString("not-a-uuid", "Bad");
        t.getCompound("nicknames").putString(UUID.randomUUID().toString(), "NEO");    // conflicting duplicate
        NicknameSavedData l = NicknameSavedData.load(t);
        assertEquals("Neo", l.getNickname(u1)); assertEquals("Max", l.getNickname(u2));
        assertFalse(l.claim(UUID.randomUUID(), "neo"));
    }

    @Test void nickname_legacyMigration_conflictKeepsFirstAndClearsLaterNbt() {
        MinecraftServer server = new MinecraftServer();
        ServerPlayer a = join(server, "A", "Neo"), b = join(server, "B", "NEO");
        assertTrue(PlayerNicknameService.migrateLegacy(a));
        assertFalse(PlayerNicknameService.migrateLegacy(b));
        assertEquals("", b.getPersistentData().getString("mobbattle_nickname"));
        assertEquals("Neo", a.getPersistentData().getString("mobbattle_nickname"));
    }

    @Test void nickname_changeFreesOldName() {
        MinecraftServer server = new MinecraftServer();
        ServerPlayer a = join(server, "A", null), b = join(server, "B", null);
        assertEquals(PlayerNicknameService.SaveResult.SAVED, PlayerNicknameService.save(a, "Neo"));
        assertEquals(PlayerNicknameService.SaveResult.SAVED, PlayerNicknameService.save(a, "Nova"));
        assertEquals(PlayerNicknameService.SaveResult.SAVED, PlayerNicknameService.save(b, "Neo"));
    }

    @Test void exactlyThreeWords_singleWordPaddingGrammar() {
        List<String> bad = new ArrayList<>();
        for (String w : new String[]{"Рифмы", "Слова", "Ритм", "Фраза", "Стих", "Строки"}) {
            String r = AiJudge.exactlyThreeWords(w);
            System.out.println("EVIDENCE pad: " + w + " -> " + r);
        }
        assertEquals("Слова звучат мощно", AiJudge.exactlyThreeWords("Слова"));
    }

    @SuppressWarnings("unchecked")
    private static List<String> tok(String s) {
        try { var m = OfflineBattleJudge.class.getDeclaredMethod("tokens", String.class); m.setAccessible(true); return (List<String>) m.invoke(null, s); }
        catch (Exception e) { throw new RuntimeException(e); }
    }
    @Test void tokenization_hyphenEdgeCases() {
        assertEquals(List.of("по-моему", "кто-то"), tok("по-моему кто-то"));
        List<String> t = tok("-привет привет- а--б — слово");
        System.out.println("EVIDENCE tokens-edge: " + t);
        assertTrue(t.stream().noneMatch(x -> x.startsWith("-") || x.endsWith("-")), "dangling hyphen in token: " + t);
    }
}
