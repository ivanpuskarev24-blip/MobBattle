package ru.mobbattle.network;

import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.PacketDistributor;
import ru.mobbattle.battle.BattleMode;
import ru.mobbattle.battle.BattleScoring;
import ru.mobbattle.battle.BattleSession;
import ru.mobbattle.battle.PvpMatchSession;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Server-to-client HUD synchronization, isolated from packet registration and C2S handling. */
public final class BattleHudNetworkSync {
    private BattleHudNetworkSync() {}

    public static void syncBattleHud(BattleSession session, net.minecraft.server.MinecraftServer server) {
        if (session == null || server == null) return;
        List<String> rows = new ArrayList<>();
        for (ru.mobbattle.battle.BattleParticipant participant : session.participants()) {
            if (!participant.acceptedHostCategory()) continue;
            ServerPlayer player = server.getPlayerList().getPlayer(participant.playerId());
            String nick = player == null ? "PLAYER" : player.getPersistentData().getString("mobbattle_nickname");
            if (nick.isBlank()) nick = "PLAYER";
            String answer = session.submittedAnswers().getOrDefault(participant.playerId(), "...");
            if (answer.length() > 105) answer = answer.substring(0, 105) + "…";
            rows.add(("MC" + nick) + "|" + answer);
            if (rows.size() >= 4) break;
        }
        String enemy = session.mobType().contains(":") ? session.mobType().substring(session.mobType().indexOf(':') + 1) : session.mobType();
        if (enemy.length() > 64) enemy = enemy.substring(0, 64);
        String difficulty = session.difficulty().name();
        String turn = "ROUND:" + session.currentRound();
        int remainingSeconds = (int) Math.ceil(session.remainingTicks(server.overworld().getGameTime()) / 20.0);
        String task = session.mode() == BattleMode.RAP_BATTLE ? session.mobRapText() : session.taskPrompt();
        if (task.length() > BattleSession.MAX_MOB_RAP_TEXT_LENGTH) task = task.substring(0, BattleSession.MAX_MOB_RAP_TEXT_LENGTH);
        int rapSlots = session.mode() == BattleMode.RAP_BATTLE ? session.rapStructure().rhythmSlots() : 0;
        for (ru.mobbattle.battle.BattleParticipant participant : session.participants()) {
            if (!participant.acceptedHostCategory()) continue;
            ServerPlayer player = server.getPlayerList().getPlayer(participant.playerId());
            if (player != null) {
                // Personal thermometer uses the authoritative mode-specific server score.
                int sentenceScore = session.sentenceScore(participant.playerId()).orElse(-1);
                String evaluationStatus = "";
                String evaluationFeedback = "";
                if (session.mode() == BattleMode.SENTENCE_COMPLETION) {
                    if (session.sentenceEvaluationPending(participant.playerId())) evaluationStatus = "AI_EVALUATING";
                    else if (sentenceScore >= 0) {
                        evaluationStatus = "AI_SCORE:" + sentenceScore;
                        var evaluation = session.sentenceEvaluation(participant.playerId()).orElse(null);
                        if (evaluation != null) evaluationFeedback = boundedHudText(evaluation.verdict() + " · " + evaluation.feedback(), 240);
                    } else if (!session.sentenceEvaluationError(participant.playerId()).isBlank()) {
                        evaluationStatus = "AI_ERROR";
                        evaluationFeedback = boundedHudText(session.sentenceEvaluationError(participant.playerId()), 240);
                    }
                } else if (session.mode() == BattleMode.RAP_BATTLE) {
                    int rapScore = session.rapScore(participant.playerId()).orElse(-1);
                    if (session.rapEvaluationPending(participant.playerId())) evaluationStatus = "RAP_EVALUATING";
                    else if (rapScore >= 0) {
                        evaluationStatus = "RAP_SCORE:" + rapScore;
                        var evaluation = session.rapEvaluation(participant.playerId()).orElse(null);
                        if (evaluation != null) evaluationFeedback = boundedHudText(evaluation.verdict() + " · " + evaluation.strengths(), 240);
                    } else if (!session.rapEvaluationError(participant.playerId()).isBlank()) {
                        evaluationStatus = "RAP_ERROR";
                        evaluationFeedback = boundedHudText(session.rapEvaluationError(participant.playerId()), 240);
                    }
                }
                BattleS2CPackets.BattleHudStateS2C packet = new BattleS2CPackets.BattleHudStateS2C(true, session.id(), session.mode().name(),
                        enemy, difficulty, turn, session.displayValue(participant.playerId()), task, rows,
                        sentenceScore, evaluationStatus, evaluationFeedback, remainingSeconds, rapSlots,
                        session.currentRound(), session.roundPhase().name(), boundedHudText(session.mobLine(), 240));
                BattleNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
            }
        }
    }

    public static void syncPvpHud(PvpMatchSession match, net.minecraft.server.MinecraftServer server) {
        if (match == null || server == null || match.state() != PvpMatchSession.State.ACTIVE) return;
        List<String> rows = new ArrayList<>();
        for (UUID playerId : new UUID[]{match.firstPlayer(), match.secondPlayer()}) {
            ServerPlayer player = server.getPlayerList().getPlayer(playerId);
            String nick = player == null ? "PLAYER" : player.getPersistentData().getString("mobbattle_nickname");
            if (nick == null || nick.isBlank()) nick = player == null ? "PLAYER" : player.getGameProfile().getName();
            String answer = match.hasAnswered(playerId) ? match.answer(playerId) : "__WAITING__";
            if (answer.length() > 105) answer = answer.substring(0, 105) + "…";
            rows.add("MC" + nick + "|" + answer);
        }
        String task = match.taskPrompt();
        if (task.length() > BattleSession.MAX_MOB_RAP_TEXT_LENGTH) task = task.substring(0, BattleSession.MAX_MOB_RAP_TEXT_LENGTH);
        int remaining = (int) Math.ceil(match.remainingTicks(server.overworld().getGameTime()) / 20.0);
        int rapSlots = match.mode() == BattleMode.RAP_BATTLE ? match.rapStructure().rhythmSlots() : 0;
        for (UUID playerId : new UUID[]{match.firstPlayer(), match.secondPlayer()}) {
            ServerPlayer player = server.getPlayerList().getPlayer(playerId);
            if (player == null) continue;
            int rawScore = match.score(playerId).orElse(-1);
            int display = rawScore < 0 ? 0 : match.mode() == BattleMode.SPEED_TYPING
                    ? rawScore : BattleScoring.toThermometer(rawScore);
            String status;
            if (match.isEvaluationPending(playerId)) status = "AI_EVALUATING";
            else if (rawScore >= 0) status = "SCORE:" + rawScore;
            else if (match.hasAnswered(playerId)) status = "WAITING_SCORE";
            else status = "WAITING_ANSWER";
            String feedback = match.evaluationErrors().getOrDefault(playerId, "");
            feedback = boundedHudText(feedback, 240);
            String opponent = match.opponentOf(playerId).equals(match.firstPlayer())
                    ? rows.get(0).substring(0, rows.get(0).indexOf('|'))
                    : rows.get(1).substring(0, rows.get(1).indexOf('|'));
            BattleNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new BattleS2CPackets.BattleHudStateS2C(true,
                    match.id(), match.mode().name(), opponent, match.difficulty().name(),
                    (match.bothAnswered() ? "PVP_EVALUATION" : "PVP_ONE_ON_ONE"), display, task, rows,
                    rawScore, status, feedback, remaining, rapSlots,
                    match.currentRound(), match.roundPhase().name(), ""));
        }
    }

    /** Keeps user-facing strings within FriendlyByteBuf.writeUtf's declared character limit. */
    static String boundedHudText(String value, int maxChars) {
        if (value == null || maxChars <= 0) return "";
        String safe = value.replaceAll("[\\p{Cntrl}]", " ").trim();
        if (safe.length() <= maxChars) return safe;
        int end = maxChars;
        if (end > 0 && Character.isHighSurrogate(safe.charAt(end - 1))) end--;
        return safe.substring(0, end);
    }

    public static void hidePvpHud(PvpMatchSession match, net.minecraft.server.MinecraftServer server) {
        if (match == null || server == null) return;
        for (UUID playerId : new UUID[]{match.firstPlayer(), match.secondPlayer()}) {
            ServerPlayer player = server.getPlayerList().getPlayer(playerId);
            if (player != null) sendHudHide(player);
        }
    }

    public static void sendPvpHudHide(ServerPlayer player) {
        if (player != null) sendHudHide(player);
    }

    public static void hideBattleHud(BattleSession session, net.minecraft.server.MinecraftServer server) {
        if (session == null || server == null) return;
        for (ru.mobbattle.battle.BattleParticipant participant : session.participants()) {
            ServerPlayer player = server.getPlayerList().getPlayer(participant.playerId());
            if (player != null) sendHudHide(player);
        }
    }

    static void sendHudHide(ServerPlayer player) {
        BattleNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new BattleS2CPackets.BattleHudStateS2C(false, new UUID(0L, 0L), "", "", "", "", 0, "", List.of(), -1, "", "", 0, 0, 0, "", ""));
    }
}
