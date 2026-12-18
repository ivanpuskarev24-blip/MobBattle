package ru.mobbattle.battle;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import ru.mobbattle.network.BattleNetwork;
import ru.mobbattle.dialogue.MobDialogueLibrary;
import ru.mobbattle.dialogue.OfflineBattleJudge;

import java.util.UUID;

/** Owns optional AI verse generation and deterministic local sentence/rap scoring. */
public final class BattleChallengeAiService {
    private BattleChallengeAiService() {}

    /** Starts with a local fallback verse; a late AI response is accepted only by the same active session. */
    public static void generateMobRap(MinecraftServer server, BattleSession session) {
        if (server == null || session == null || session.mode() != BattleMode.RAP_BATTLE) return;
        session.setMobRapText(MobDialogueLibrary.rapVerse(session.mobType(), session.difficulty(), session.rapStructure(), session.hostCategory()));
        BattleServerRuntime.aiJudge().generateMobSentence(session.mode(), session.difficulty(), session.hostCategory())
                .whenComplete((verse, error) -> server.execute(() -> {
                    BattleSession current = BattleServerRuntime.coordinator(server)
                            .bySessionId(session.id()).orElse(null);
                    if (current != session || current.state() != BattleSession.State.ACTIVE) return;
                    // A late or malformed AI verse silently keeps the prepared local verse (no chat output).
                    if (current.submittedAnswers().isEmpty() && error == null && verse != null && !verse.isBlank()) {
                        current.setMobRapText(verse);
                    }
                    BattleNetwork.syncBattleHud(current, server);
                }));
    }

    /** Puts the mob's authored personality line into the HUD (never into the chat). */
    public static void announceOpening(MinecraftServer server, BattleSession session) {
        if (server == null || session == null) return;
        session.setMobLine(MobDialogueLibrary.mobName(session.mobType()) + ": "
                + MobDialogueLibrary.opening(session.mobType(), session.difficulty()));
    }

    /** Evaluates mode 1 with the deterministic local judge; no network or AI provider is required. */
    public static void evaluateSentenceAnswer(MinecraftServer server, UUID sessionId, UUID playerId) {
        if (server == null || sessionId == null || playerId == null) return;
        BattleSession session = BattleServerRuntime.coordinator(server).bySessionId(sessionId).orElse(null);
        if (session == null || session.mode() != BattleMode.SENTENCE_COMPLETION) return;
        BattleParticipant participant = session.participants().stream()
                .filter(p -> p.playerId().equals(playerId) && p.acceptedHostCategory()).findFirst().orElse(null);
        if (participant == null || !session.beginSentenceEvaluation(playerId)) return;
        String answer = session.submittedAnswers().get(playerId);
        var task = session.sentenceTask().orElse(null);
        if (task == null || answer == null) {
            session.failSentenceEvaluation(playerId, "Задание недоступно");
            BattleNetwork.syncBattleHud(session, server);
            return;
        }
        var local = OfflineBattleJudge.evaluateSentence(task, answer, session.mobType(), session.difficulty());
        ru.mobbattle.ai.JudgeTier tier = ru.mobbattle.ai.AiRuntimeSettings.effectiveTier();
        AgeCategory category = session.hostCategory();
        ru.mobbattle.ai.SentenceJudging.evaluate(tier, task.template() + "|" + answer, local,
                        () -> BattleServerRuntime.aiJudge().evaluateSentence(task, answer, category))
                .orTimeout(45, java.util.concurrent.TimeUnit.SECONDS)
                .handle((result, error) -> result != null ? result
                        : new ru.mobbattle.ai.SentenceJudging.Result(local, true, 0, false))
                .thenAccept(result -> server.execute(() -> finishSentenceEvaluation(server, sessionId, playerId, result)));
    }

    private static void finishSentenceEvaluation(MinecraftServer server, UUID sessionId, UUID playerId,
                                                 ru.mobbattle.ai.SentenceJudging.Result result) {
        BattleSession session = BattleServerRuntime.coordinator(server).bySessionId(sessionId).orElse(null);
        if (session == null) return;
        var evaluation = result.evaluation();
        if (result.approximate()) {
            evaluation = new ru.mobbattle.game.mode.SentenceEvaluation(evaluation.grammarCorrect(),
                    evaluation.spellingCorrect(), evaluation.meaningPreserved(), evaluation.original(),
                    evaluation.coldness(), evaluation.verdict(), "Приблизительная оценка (ИИ недоступен). " + evaluation.feedback());
        }
        if (session.completeSentenceEvaluation(playerId, evaluation)) {
            session.setMobLine(MobDialogueLibrary.mobName(session.mobType()) + ": "
                    + MobDialogueLibrary.sentenceReaction(session.mobType(), session.difficulty(), evaluation.serverScore()));
            BattleNetwork.syncBattleHud(session, server);
        } else {
            session.failSentenceEvaluation(playerId, "Оценка не завершилась");
            BattleNetwork.syncBattleHud(session, server);
        }
    }

    /** Evaluates a rap answer locally and deterministically; the rap score never calls an AI provider. */
    public static void evaluateRapAnswer(MinecraftServer server, UUID sessionId, UUID playerId) {
        if (server == null || sessionId == null || playerId == null) return;
        BattleSession session = BattleServerRuntime.coordinator(server).bySessionId(sessionId).orElse(null);
        if (session == null || session.mode() != BattleMode.RAP_BATTLE) return;
        BattleParticipant participant = session.participants().stream()
                .filter(p -> p.playerId().equals(playerId) && p.acceptedHostCategory()).findFirst().orElse(null);
        if (participant == null || !session.beginRapEvaluation(playerId)) return;

        String transcript = session.submittedAnswers().get(playerId);
        var evaluation = OfflineBattleJudge.evaluateRap(transcript, session.mobRapText(), session.rapStructure());
        if (session.completeRapEvaluation(playerId, evaluation)) {
            session.setMobLine(MobDialogueLibrary.mobName(session.mobType()) + ": "
                    + MobDialogueLibrary.reaction(session.mobType(), session.difficulty(), evaluation.coldness()));
            BattleNetwork.syncBattleHud(session, server);
        } else {
            session.failRapEvaluation(playerId, "Локальная оценка рэпа не завершилась");
            BattleNetwork.syncBattleHud(session, server);
        }
    }
}
