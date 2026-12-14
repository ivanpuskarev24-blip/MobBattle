package ru.mobbattle.battle;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import ru.mobbattle.network.BattleNetwork;
import ru.mobbattle.dialogue.OfflineBattleJudge;

import java.util.List;
import java.util.UUID;

/** Owns server-side PvP scoring, deterministic local sentence/rap judging and finalization. */
public final class PvpBattleRuntimeService {
    private PvpBattleRuntimeService() {}

    /** Server-owned PvP evaluation. Sentence and rap modes use local judges; typing is deterministic. */
    public static void evaluatePvpAnswer(MinecraftServer server, UUID matchId, UUID playerId) {
        if (server == null || matchId == null || playerId == null) return;
        PvpMatchSession match = BattleServerRuntime.pvpMatches(server).matchById(matchId).orElse(null);
        if (match == null || match.state() != PvpMatchSession.State.ACTIVE || !match.hasAnswered(playerId)) return;

        if (match.mode() == BattleMode.SPEED_TYPING) {
            if (!match.beginEvaluation(playerId)) return;
            ru.mobbattle.game.mode.TypingFeedback feedback = ru.mobbattle.game.mode.TypingFeedback.compare(
                    match.taskPrompt(), match.answer(playerId), match.elapsedMillis(playerId));
            match.submitScore(playerId, feedback.metrics().coldnessScore(match.difficulty(), match.taskPrompt().length()));
            BattleNetwork.syncPvpHud(match, server);
            finishPvpIfReady(server, match);
            return;
        }

        if (match.mode() == BattleMode.SENTENCE_COMPLETION) {
            if (!match.beginEvaluation(playerId)) return;
            ServerPlayer player = server.getPlayerList().getPlayer(playerId);
            var task = match.sentenceTask().orElse(null);
            if (task == null) { match.failEvaluation(playerId, "Задание недоступно"); return; }
            var localEvaluation = OfflineBattleJudge.evaluateSentence(task, match.answer(playerId), "pvp", match.difficulty());
            if (match.submitScore(playerId, localEvaluation.serverScore())) {
                if (player != null) {
                    player.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                            "PvP · локальный судья: " + localEvaluation.serverScore() + "/100 · "
                                    + safeChat(localEvaluation.verdict(), 80)));
                    player.sendSystemMessage(net.minecraft.network.chat.Component.literal(safeChat(localEvaluation.feedback(), 220)));
                }
            } else {
                match.failEvaluation(playerId, "Локальная оценка не завершилась");
            }
            BattleNetwork.syncPvpHud(match, server);
            finishPvpIfReady(server, match);
            return;
        }

        // In PvP rap mode both answers are judged locally against the opponent's text.
        if (!match.bothAnswered()) {
            BattleNetwork.syncPvpHud(match, server);
            return;
        }
        for (UUID competitorId : new UUID[]{match.firstPlayer(), match.secondPlayer()}) {
            if (!match.beginEvaluation(competitorId)) continue;
            UUID opponentId = match.opponentOf(competitorId);
            ServerPlayer competitor = server.getPlayerList().getPlayer(competitorId);
            if (competitor == null) {
                match.failEvaluation(competitorId, "Игрок отключился до локальной оценки");
                continue;
            }
            var evaluation = OfflineBattleJudge.evaluateRap(match.answer(competitorId),
                    match.answer(opponentId), match.rapStructure());
            if (match.submitScore(competitorId, evaluation.coldness())) {
                competitor.sendSystemMessage(net.minecraft.network.chat.Component.literal(
                        "PvP · локальный рэп-судья: " + evaluation.coldness() + "/100 · "
                                + safeChat(evaluation.verdict(), 80)));
                if (!evaluation.strengths().isBlank()) competitor.sendSystemMessage(
                        net.minecraft.network.chat.Component.literal(safeChat(evaluation.strengths(), 180)));
                if (!evaluation.errors().isBlank()) competitor.sendSystemMessage(
                        net.minecraft.network.chat.Component.literal(safeChat(evaluation.errors(), 220)));
            } else {
                match.failEvaluation(competitorId, "Локальная оценка рэпа не завершилась");
            }
        }
        BattleNetwork.syncPvpHud(match, server);
        finishPvpIfReady(server, match);
    }

    public static void finishPvpIfReady(MinecraftServer server, PvpMatchSession match) {
        if (server == null || match == null || match.state() != PvpMatchSession.State.FINISHED) return;
        PvpMatchRules.Outcome outcome = match.outcome().orElse(null);
        if (outcome == null) return;
        // Claim the finished match before recording wins or showing results. Tick and answer
        // callbacks can both observe FINISHED in the same server tick.
        if (!BattleServerRuntime.pvpMatches(server).removeFinished(match)) return;
        BattleNetwork.hidePvpHud(match, server);
        ru.mobbattle.progression.ProgressionSavedData progression =
                ru.mobbattle.progression.ProgressionSavedData.get(server.overworld());
        UUID winnerId = switch (outcome.winner()) {
            case FIRST_PLAYER -> outcome.firstPlayer();
            case SECOND_PLAYER -> outcome.secondPlayer();
            case DRAW, NO_CONTEST -> null;
        };
        if (winnerId != null) progression.recordPvpWin(winnerId);
        String verdict = switch (outcome.winner()) {
            case FIRST_PLAYER, SECOND_PLAYER -> "Победитель PvP: " + pvpNickname(server, winnerId);
            case DRAW -> "PvP завершился ничьей!";
            case NO_CONTEST -> "PvP завершился без результата: оба игрока не отправили ответы.";
        };
        List<String> rows = new java.util.ArrayList<>();
        rows.add(pvpScoreRow(server, match, outcome.firstPlayer(), outcome.firstScore()));
        rows.add(pvpScoreRow(server, match, outcome.secondPlayer(), outcome.secondScore()));
        rows.add("Режим — " + match.mode().displayName());
        rows.add("Сложность — " + match.difficulty().level() + "/5");
        for (UUID id : new UUID[]{outcome.firstPlayer(), outcome.secondPlayer()}) {
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            if (player == null) continue;
            int wins = progression.getPvpWins(id);
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal(verdict
                    + " · твои PvP-победы: " + wins));
            BattleNetwork.showBattleResults(player, verdict, rows);
        }
    }

    private static String pvpScoreRow(MinecraftServer server, PvpMatchSession match, UUID playerId, int score) {
        String shown = match.mode() == BattleMode.SPEED_TYPING ? score + " баллов"
                : BattleScoring.toThermometer(score) + "°";
        return pvpNickname(server, playerId) + " — " + shown;
    }

    private static String pvpNickname(MinecraftServer server, UUID playerId) {
        ServerPlayer player = server.getPlayerList().getPlayer(playerId);
        if (player == null) return "PLAYER";
        String nickname = player.getPersistentData().getString("mobbattle_nickname");
        return nickname == null || nickname.isBlank() ? player.getGameProfile().getName() : "MC" + nickname;
    }

    private static String safeChat(String value, int limit) {
        if (value == null) return "";
        String safe = value.replaceAll("[\\p{Cntrl}]", " ").trim();
        return safe.length() > limit ? safe.substring(0, limit) : safe;
    }
}
