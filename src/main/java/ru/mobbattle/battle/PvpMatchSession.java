package ru.mobbattle.battle;

import ru.mobbattle.game.mode.RapStructure;
import ru.mobbattle.game.mode.RapStructureFactory;
import ru.mobbattle.game.mode.SentenceTask;
import ru.mobbattle.game.mode.SentenceTaskFactory;
import ru.mobbattle.game.mode.TypingTask;
import ru.mobbattle.game.mode.TypingTaskFactory;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** A two-player PvP round. The task and difficulty are created once and shared by both players. */
public final class PvpMatchSession {
    public enum State { ACTIVE, FINISHED, CANCELLED }

    private final UUID id = UUID.randomUUID();
    private final UUID firstPlayer;
    private final UUID secondPlayer;
    private final BattleMode mode;
    private final Difficulty difficulty;
    private final String taskPrompt;
    private final SentenceTask sentenceTask;
    private final TypingTask typingTask;
    private final RapStructure rapStructure;
    private final long startedAtGameTime;
    private final long durationTicks;
    private final Map<UUID, String> answers = new LinkedHashMap<>();
    private final Map<UUID, Long> answerTicks = new LinkedHashMap<>();
    // Monotonic server-side acceptance order breaks equal-score ties even when both
    // submissions arrive during the same game tick.
    private final Map<UUID, Long> submissionOrder = new LinkedHashMap<>();
    private long nextSubmissionOrder;
    private final Map<UUID, Integer> scores = new LinkedHashMap<>();
    private final Map<UUID, String> evaluationErrors = new LinkedHashMap<>();
    private final Set<UUID> evaluationPending = new LinkedHashSet<>();
    private State state = State.ACTIVE;
    private PvpMatchRules.Outcome outcome;

    public PvpMatchSession(UUID firstPlayer, UUID secondPlayer, BattleMode mode, Difficulty difficulty) {
        this(firstPlayer, secondPlayer, mode, difficulty, 0L, 90L * 20L);
    }

    public PvpMatchSession(UUID firstPlayer, UUID secondPlayer, BattleMode mode, Difficulty difficulty,
                           long startedAtGameTime, long durationTicks) {
        this.firstPlayer = Objects.requireNonNull(firstPlayer, "firstPlayer");
        this.secondPlayer = Objects.requireNonNull(secondPlayer, "secondPlayer");
        if (firstPlayer.equals(secondPlayer)) throw new IllegalArgumentException("PvP requires two different players");
        this.mode = Objects.requireNonNull(mode, "mode");
        this.difficulty = Objects.requireNonNull(difficulty, "difficulty");
        this.startedAtGameTime = Math.max(0L, startedAtGameTime);
        this.durationTicks = Math.max(20L, Math.min(600L * 20L, durationTicks));
        this.sentenceTask = mode == BattleMode.SENTENCE_COMPLETION
                ? SentenceTaskFactory.create(difficulty) : null;
        this.typingTask = mode == BattleMode.SPEED_TYPING
                ? TypingTaskFactory.create(difficulty, (int) Math.max(15L, Math.min(600L, this.durationTicks / 20L))) : null;
        this.rapStructure = mode == BattleMode.RAP_BATTLE
                ? RapStructureFactory.forDifficulty(difficulty, "сила") : null;
        this.taskPrompt = switch (mode) {
            case SENTENCE_COMPLETION -> sentenceTask.template();
            case SPEED_TYPING -> typingTask.text();
            case RAP_BATTLE -> "ТЕМА: " + rapStructure.rhymeTarget() + " · "
                    + rapStructure.lineCount() + " строк · " + rapStructure.rhythmSlots()
                    + " ритм-позиций · рифма на: " + rapStructure.rhymeTarget();
        };
    }

    public UUID id() { return id; }
    public UUID firstPlayer() { return firstPlayer; }
    public UUID secondPlayer() { return secondPlayer; }
    public BattleMode mode() { return mode; }
    public Difficulty difficulty() { return difficulty; }
    /** Identical immutable prompt for both competitors. */
    public String taskPrompt() { return taskPrompt; }
    public Optional<SentenceTask> sentenceTask() { return Optional.ofNullable(sentenceTask); }
    public Optional<TypingTask> typingTask() { return Optional.ofNullable(typingTask); }
    public RapStructure rapStructure() { return rapStructure; }
    public long startedAtGameTime() { return startedAtGameTime; }
    public long durationTicks() { return durationTicks; }
    public long remainingTicks(long currentGameTime) {
        return Math.max(0L, durationTicks - Math.max(0L, currentGameTime - startedAtGameTime));
    }
    public boolean isTimeExpired(long currentGameTime) { return state == State.ACTIVE && remainingTicks(currentGameTime) == 0L; }
    public State state() { return state; }
    public Map<UUID, String> answers() { return Map.copyOf(answers); }
    public Map<UUID, Integer> scores() { return Map.copyOf(scores); }
    public Map<UUID, String> evaluationErrors() { return Map.copyOf(evaluationErrors); }
    public boolean contains(UUID playerId) { return firstPlayer.equals(playerId) || secondPlayer.equals(playerId); }
    public UUID opponentOf(UUID playerId) {
        if (firstPlayer.equals(playerId)) return secondPlayer;
        if (secondPlayer.equals(playerId)) return firstPlayer;
        return null;
    }
    public boolean hasAnswered(UUID playerId) { return answers.containsKey(playerId); }
    public boolean hasScore(UUID playerId) { return scores.containsKey(playerId); }
    public boolean isEvaluationPending(UUID playerId) { return evaluationPending.contains(playerId); }
    public boolean bothAnswered() { return answers.size() == 2; }
    public boolean isComplete() { return state == State.FINISHED; }
    public Optional<Integer> score(UUID playerId) { return Optional.ofNullable(scores.get(playerId)); }
    public String answer(UUID playerId) { return answers.getOrDefault(playerId, ""); }
    public long elapsedMillis(UUID playerId) {
        Long submitted = answerTicks.get(playerId);
        if (submitted == null) return 0L;
        return Math.max(50L, (submitted - startedAtGameTime) * 50L);
    }

    /** Each player submits independently; a response cannot be overwritten. */
    public boolean submitAnswer(UUID playerId, String answer) {
        return submitAnswer(playerId, answer, startedAtGameTime + 1L);
    }

    public boolean submitAnswer(UUID playerId, String answer, long currentGameTime) {
        if (state != State.ACTIVE || !contains(playerId) || answer == null || answer.isBlank()
                || answer.length() > 512 || answer.codePoints().anyMatch(Character::isISOControl)
                || answers.containsKey(playerId) || isTimeExpired(currentGameTime)) return false;
        String normalized = answer.strip();
        if (mode == BattleMode.SENTENCE_COMPLETION) {
            normalized = SentenceTaskFactory.fill(taskPrompt, normalized);
            if (normalized == null) return false;
        } else if (mode == BattleMode.RAP_BATTLE) {
            normalized = ru.mobbattle.game.mode.RapAnswerValidator.normalize(normalized, rapStructure).orElse(null);
            if (normalized == null) return false;
        }
        answers.put(playerId, normalized);
        answerTicks.put(playerId, Math.max(startedAtGameTime + 1L, currentGameTime));
        submissionOrder.put(playerId, nextSubmissionOrder++);
        return true;
    }

    public boolean beginEvaluation(UUID playerId) {
        if (state != State.ACTIVE || !contains(playerId) || !answers.containsKey(playerId)
                || scores.containsKey(playerId) || !evaluationPending.add(playerId)) return false;
        evaluationErrors.remove(playerId);
        return true;
    }

    /** Called only after local scoring/AI judging has completed for this player's answer. */
    public boolean submitScore(UUID playerId, int normalizedScore) {
        if (state != State.ACTIVE || !contains(playerId) || !answers.containsKey(playerId)
                || scores.containsKey(playerId)) return false;
        evaluationPending.remove(playerId);
        evaluationErrors.remove(playerId);
        scores.put(playerId, BattleScoring.clamp(normalizedScore));
        finishIfReady();
        return true;
    }

    /** Evaluation failure is explicit and deterministic: the participant receives zero, not a fabricated verdict. */
    public boolean failEvaluation(UUID playerId, String reason) {
        if (state != State.ACTIVE || !contains(playerId) || !answers.containsKey(playerId)
                || scores.containsKey(playerId)) return false;
        evaluationPending.remove(playerId);
        String safe = reason == null ? "Ошибка AI-судьи" : reason.replaceAll("[\\p{Cntrl}]", " ").trim();
        evaluationErrors.put(playerId, safe.length() > 120 ? safe.substring(0, 120) : safe);
        scores.put(playerId, 0);
        finishIfReady();
        return true;
    }

    private void finishIfReady() {
        if (scores.size() == 2 && evaluationPending.isEmpty()) {
            long firstOrder = submissionOrder.getOrDefault(firstPlayer, Long.MAX_VALUE);
            long secondOrder = submissionOrder.getOrDefault(secondPlayer, Long.MAX_VALUE);
            if (firstOrder == Long.MAX_VALUE && secondOrder == Long.MAX_VALUE) {
                // No player submitted anything. There is no legitimate submission-order
                // tie-break, so use a technical no-contest result (not a draw or a PvP win).
                outcome = PvpMatchRules.noContest(firstPlayer, secondPlayer);
            } else {
                UUID tieBreakWinner = firstOrder <= secondOrder ? firstPlayer : secondPlayer;
                outcome = PvpMatchRules.resolveWithTieBreak(firstPlayer, scores.get(firstPlayer),
                        secondPlayer, scores.get(secondPlayer), tieBreakWinner);
            }
            state = State.FINISHED;
        }
    }

    public Optional<PvpMatchRules.Outcome> outcome() { return Optional.ofNullable(outcome); }

    /** Unanswered players receive zero when the shared round deadline expires. Pending AI is allowed to finish. */
    public boolean expireUnanswered(long currentGameTime) {
        if (state != State.ACTIVE || !isTimeExpired(currentGameTime)) return false;
        boolean changed = false;
        for (UUID playerId : new UUID[]{firstPlayer, secondPlayer}) {
            if (!answers.containsKey(playerId)) {
                answers.put(playerId, "");
                answerTicks.put(playerId, startedAtGameTime + durationTicks);
                submissionOrder.put(playerId, Long.MAX_VALUE);
                scores.put(playerId, 0);
                evaluationErrors.put(playerId, "Время ответа истекло");
                changed = true;
            }
        }
        finishIfReady();
        return changed;
    }

    /** A disconnected competitor forfeits: the online opponent wins the match. */
    public boolean forfeit(UUID playerId) {
        if (state != State.ACTIVE || !contains(playerId)) return false;
        UUID opponent = opponentOf(playerId);
        answers.putIfAbsent(playerId, "");
        answers.putIfAbsent(opponent, "");
        evaluationPending.clear();
        scores.put(playerId, 0);
        scores.put(opponent, 100);
        evaluationErrors.put(playerId, "Поражение: игрок покинул сервер во время PvP");
        outcome = PvpMatchRules.resolve(firstPlayer, scores.get(firstPlayer), secondPlayer, scores.get(secondPlayer));
        state = State.FINISHED;
        return true;
    }

    /** Internal cancellation is reserved for server shutdown/invalid sessions, never a player action. */
    public boolean cancel() {
        if (state != State.ACTIVE) return false;
        state = State.CANCELLED;
        answers.clear();
        answerTicks.clear();
        submissionOrder.clear();
        scores.clear();
        evaluationErrors.clear();
        evaluationPending.clear();
        outcome = null;
        return true;
    }
}
