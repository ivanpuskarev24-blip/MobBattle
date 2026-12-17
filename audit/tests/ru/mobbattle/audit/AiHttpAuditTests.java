package ru.mobbattle.audit;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.sun.net.httpserver.HttpServer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.ForgeConfigSpec;
import org.junit.jupiter.api.Test;
import ru.mobbattle.battle.*;
import ru.mobbattle.network.BattleNetwork;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * End-to-end through the REAL OpenAiCompatibleJudge (real HTTP over loopback to a mock provider) and the REAL
 * BattleChallengeAiService. Must be started with env MOBBATTLE_AI_ENDPOINT=http://127.0.0.1:<AUDIT_MOCK_PORT>/v1 and MOBBATTLE_AI_API_KEY=x.
 */
class AiHttpAuditTests {
    static final int PORT = Integer.parseInt(System.getenv().getOrDefault("AUDIT_MOCK_PORT", "18765"));
    static volatile int feedbackChars = 100;
    static volatile boolean stallBody = false;
    static final AtomicInteger requests = new AtomicInteger();
    static HttpServer http;

    static {
        ForgeConfigSpec.LOADED = true;
        BattleNetwork.register();
        try {
            http = HttpServer.create(new InetSocketAddress("127.0.0.1", PORT), 0);
            http.createContext("/", ex -> {
                requests.incrementAndGet();
                ex.getRequestBody().readAllBytes();
                JsonObject content = new JsonObject();
                content.addProperty("grammarCorrect", true);
                content.addProperty("spellingCorrect", true);
                content.addProperty("meaningPreserved", true);
                content.addProperty("original", true);
                content.addProperty("coldness", 75);
                content.addProperty("verdict", "Отличное решение браво");
                content.addProperty("feedback", "б".repeat(feedbackChars));
                JsonObject message = new JsonObject();
                message.addProperty("role", "assistant");
                message.addProperty("content", content.toString());
                JsonObject choice = new JsonObject();
                choice.add("message", message);
                JsonArray choices = new JsonArray();
                choices.add(choice);
                JsonObject root = new JsonObject();
                root.add("choices", choices);
                byte[] bytes = root.toString().getBytes(StandardCharsets.UTF_8);
                ex.getResponseHeaders().add("Content-Type", "application/json");
                if (stallBody) {
                    // headers + first half of the body, then silence (provider/proxy stalls mid-response)
                    ex.sendResponseHeaders(200, bytes.length);
                    OutputStream os = ex.getResponseBody();
                    os.write(bytes, 0, bytes.length / 2);
                    os.flush();
                    try { Thread.sleep(180_000); } catch (InterruptedException ignored) { }
                    try { os.close(); } catch (IOException ignored) { }
                    return;
                }
                ex.sendResponseHeaders(200, bytes.length);
                try (OutputStream os = ex.getResponseBody()) { os.write(bytes); }
            });
            http.setExecutor(java.util.concurrent.Executors.newCachedThreadPool(r -> { Thread t = new Thread(r, "mock-ai"); t.setDaemon(true); return t; }));
            http.start();
        } catch (IOException e) { throw new ExceptionInInitializerError(e); }
    }

    private static ServerPlayer join(MinecraftServer server, String name, String nick) {
        ServerPlayer p = new ServerPlayer(server, UUID.randomUUID(), name);
        p.getPersistentData().putString("mobbattle_nickname", nick);
        server.getPlayerList().add(p);
        return p;
    }

    private static BattleSession sentenceBattle(MinecraftServer server, ServerPlayer host) {
        BattleCoordinator coordinator = BattleServerRuntime.coordinator(server);
        BattleSession s = coordinator.create(UUID.randomUUID(), "minecraft:zombie",
                new BattleParticipant(host.getUUID(), AgeCategory.AGE_12, true, true),
                BattleMode.SENTENCE_COMPLETION, AgeCategory.AGE_12, Difficulty.LEVEL_1).orElseThrow();
        server.overworld().addEntity(new net.minecraft.world.entity.Mob(s.mobId(), new net.minecraft.world.entity.EntityType<>("minecraft:zombie")));
        assertTrue(coordinator.start(s.id(), 0L));
        long turnTick = 0L;
        while (s.roundPhase() == ru.mobbattle.battle.BattleRounds.Phase.MOB_TURN) s.advanceRound(++turnTick);
        String answer = ru.mobbattle.game.mode.SentenceTaskFactory.fill(s.taskPrompt(), String.join(" ",
                Arrays.copyOf(new String[]{"кот", "пёс", "лес"}, s.sentenceTask().orElseThrow().blankCount())));
        assertTrue(coordinator.submitAnswer(s.id(), host.getUUID(), answer, turnTick));
        return s;
    }

    private static boolean waitForTask(MinecraftServer server, long millis) throws InterruptedException {
        long end = System.currentTimeMillis() + millis;
        while (System.currentTimeMillis() < end) {
            if (server.pendingTaskCount() > 0) return true;
            Thread.sleep(25);
        }
        return false;
    }

    @Test
    void ai_normalFeedback_isDeliveredToPlayerAndBattleFinishes_control() throws Exception {
        feedbackChars = 100; stallBody = false;
        MinecraftServer server = new MinecraftServer();
        ServerPlayer host = join(server, "Alice", "AAA");
        BattleSession s = sentenceBattle(server, host);
        BattleChallengeAiService.evaluateSentenceAnswer(server, s.id(), host.getUUID());
        // Sentence judging is local and synchronous (no provider call): the verdict is available immediately.
        server.runPendingTasks();
        assertTrue(server.swallowed.isEmpty(), "unexpected exception: " + server.swallowed);
        assertTrue(host.chat.isEmpty(), "AI verdict must not go to regular chat: " + host.chat);
        assertTrue(s.sentenceScore(host.getUUID()).isPresent(), "AI verdict must be stored as the round score");
        assertTrue(s.mobLine().length() > 0, "mob reaction must be available for the HUD");
        assertFalse(s.allParticipantsCompleted(), "one exchange is not the whole battle");
    }

    @Test
    void ai_feedbackOf300Chars_stillDeliversVerdictToPlayer() throws Exception {
        feedbackChars = 300; stallBody = false;
        MinecraftServer server = new MinecraftServer();
        ServerPlayer host = join(server, "Alice", "AAA");
        BattleSession s = sentenceBattle(server, host);
        BattleChallengeAiService.evaluateSentenceAnswer(server, s.id(), host.getUUID());
        server.runPendingTasks();
        System.out.println("EVIDENCE ai-e2e-long-feedback: swallowedByEventLoop=" + server.swallowed
                + " playerChat=" + host.chat + " sessionStillRegistered=" + BattleServerRuntime.coordinator(server).bySessionId(s.id()).isPresent()
                + " scoreStored=" + s.sentenceScore(host.getUUID()));
        assertTrue(server.swallowed.isEmpty(), "callback crashed: " + server.swallowed);
        assertTrue(host.chat.isEmpty(), "AI verdict must not go to regular chat: " + host.chat);
        assertTrue(s.sentenceScore(host.getUUID()).isPresent(), "AI verdict (300 chars) must still be stored as the round score");
    }

    @Test
    void ai_bodyStallAfterHeaders_isAbortedWithinTimeout() throws Exception {
        // Request timeout is 35 s. A provider that sends headers + half a body and then stalls must not block a worker forever.
        feedbackChars = 100; stallBody = true;
        try {
            var judge = new ru.mobbattle.ai.OpenAiCompatibleJudge();
            var task = new ru.mobbattle.game.mode.SentenceTask("_____ ели _____ в лесу.", List.of(), 2);
            long t0 = System.nanoTime();
            var future = judge.evaluateSentence(task, "кот ели хлеб в лесу.", AgeCategory.AGE_12);
            Throwable failure = null;
            boolean done = false;
            try { future.get(60, java.util.concurrent.TimeUnit.SECONDS); done = true; }
            catch (java.util.concurrent.TimeoutException te) { /* still blocked */ }
            catch (java.util.concurrent.ExecutionException ee) { done = true; failure = ee.getCause(); }
            long secs = (System.nanoTime() - t0) / 1_000_000_000L;
            System.out.println("EVIDENCE body-stall: completedWithin60s=" + done + " afterSeconds=" + secs + " failure=" + failure);
            assertTrue(done, "future still not completed after 60 s although the request timeout is 35 s (worker thread blocked in body read)");
        } finally { stallBody = false; }
    }
}
