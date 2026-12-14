package ru.mobbattle.battle;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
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
                    if (current.submittedAnswers().isEmpty() && error == null && verse != null && !verse.isBlank()) {
                        boolean accepted = current.setMobRapText(verse);
                        if (!accepted) {
                            for (BattleParticipant participant : current.participants()) {
                                ServerPlayer player = server.getPlayerList().getPlayer(participant.playerId());
                                if (player != null && participant.acceptedHostCategory()) {
                                    player.sendSystemMessage(Component.literal("AI вернул куплет неверного формата: оставлен подготовленный локальный вариант."));
                                }
                            }
                        }
                    } else if (error != null) {
                        for (BattleParticipant participant : current.participants()) {
                            ServerPlayer player = server.getPlayerList().getPlayer(participant.playerId());
                            if (player != null && participant.acceptedHostCategory()) {
                                player.sendSystemMessage(Component.literal("AI недоступен: моб использует подготовленный локальный куплет."));
                            }
                        }
                    }
                    BattleNetwork.syncBattleHud(current, server);
                }));
    }

    /** Announces the mob's authored personality line to every accepted participant. */
    public static void announceOpening(MinecraftServer server, BattleSession session) {
        if (server == null || session == null) return;
        String line = MobDialogueLibrary.opening(session.mobType(), session.difficulty());
        String name = MobDialogueLibrary.mobName(session.mobType());
        for (BattleParticipant participant : session.participants()) {
            if (!participant.acceptedHostCategory()) continue;
            ServerPlayer player = server.getPlayerList().getPlayer(participant.playerId());
            if (player != null) player.sendSystemMessage(Component.literal("§d" + name + ": §f" + line));
        }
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
        var evaluation = OfflineBattleJudge.evaluateSentence(task, answer, session.mobType(), session.difficulty());
        if (session.completeSentenceEvaluation(playerId, evaluation)) {
            BattleNetwork.syncBattleHud(session, server);
            ServerPlayer player = server.getPlayerList().getPlayer(playerId);
            if (player != null) {
                player.sendSystemMessage(Component.literal("Локальный судья: " + evaluation.serverScore()
                        + "/100 · " + safeChat(evaluation.verdict(), 80)));
                if (!evaluation.feedback().isBlank()) {
                    player.sendSystemMessage(Component.literal(safeChat(evaluation.feedback(), 220)));
                }
                player.sendSystemMessage(Component.literal(MobDialogueLibrary.sentenceReaction(
                        session.mobType(), session.difficulty(), evaluation.serverScore())));
            }
        } else {
            session.failSentenceEvaluation(playerId, "Локальная оценка не завершилась");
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
            BattleNetwork.syncBattleHud(session, server);
            ServerPlayer player = server.getPlayerList().getPlayer(playerId);
            if (player != null) {
                player.sendSystemMessage(Component.literal("Локальный рэп-судья: " + evaluation.coldness()
                        + "/100 · " + safeChat(evaluation.verdict(), 80)));
                if (!evaluation.strengths().isBlank()) {
                    player.sendSystemMessage(Component.literal("Сильные стороны: " + safeChat(evaluation.strengths(), 180)));
                }
                if (!evaluation.errors().isBlank()) {
                    player.sendSystemMessage(Component.literal("Что улучшить: " + safeChat(evaluation.errors(), 220)));
                }
                player.sendSystemMessage(Component.literal(MobDialogueLibrary.reaction(
                        session.mobType(), session.difficulty(), evaluation.coldness())));
            }
        } else {
            session.failRapEvaluation(playerId, "Локальная оценка рэпа не завершилась");
            BattleNetwork.syncBattleHud(session, server);
        }
    }

    private static String safeChat(String value, int limit) {
        if (value == null) return "";
        String safe = value.replaceAll("[\\p{Cntrl}]", " ").trim();
        return safe.length() > limit ? safe.substring(0, limit) : safe;
    }
}
