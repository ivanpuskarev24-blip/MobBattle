package ru.mobbattle.battle;

import java.util.*;

public final class BattleSession {
    public enum State { INVITING, CONSENT, ACTIVE, FINISHED, CANCELLED }

    private final UUID id = UUID.randomUUID();
    private final UUID mobId;
    private final String mobType;
    private final BattleMode mode;
    private final AgeCategory hostCategory;
    private final Difficulty difficulty;
    private final Map<UUID, BattleParticipant> participants = new LinkedHashMap<>();
    private final Map<UUID, String> submittedAnswers = new LinkedHashMap<>();
    private final Set<UUID> timedOutParticipants = new HashSet<>();
    private final Map<UUID, Long> participantStartedAt = new HashMap<>();
    private final Map<UUID, ru.mobbattle.game.mode.TypingMetrics> typingMetrics = new HashMap<>();
    private final Map<UUID, Integer> typingColdness = new HashMap<>();
    private final Map<UUID, ru.mobbattle.game.mode.SentenceEvaluation> sentenceEvaluations = new HashMap<>();
    private final Map<UUID, Integer> sentenceScores = new HashMap<>();
    private final Map<UUID, ru.mobbattle.ai.AiJudge.RapEvaluation> rapEvaluations = new HashMap<>();
    private final Map<UUID, Integer> rapScores = new HashMap<>();
    private final Set<UUID> rapEvaluationPending = new HashSet<>();
    private final Map<UUID, String> rapEvaluationErrors = new HashMap<>();
    private final ru.mobbattle.game.mode.RapStructure rapStructure;
    private String mobRapText = "";
    private final Set<UUID> sentenceEvaluationPending = new HashSet<>();
    private final Map<UUID, String> sentenceEvaluationErrors = new HashMap<>();
    private final ru.mobbattle.game.mode.SentenceTask sentenceTask;
    private final String taskPrompt;
    private State state = State.INVITING;
    private long startedAtGameTime = -1L;
    public static final int MAX_MOB_RAP_TEXT_LENGTH = 3000;
    public static final long LATE_JOIN_WINDOW_TICKS = 200L; // 10 seconds at 20 TPS
    public static final long DEFAULT_DURATION_TICKS = 90L * 20L;
    private long durationTicks = DEFAULT_DURATION_TICKS;

    public BattleSession(UUID mobId, String mobType, BattleMode mode,
                         AgeCategory hostCategory, Difficulty difficulty) {
        this.mobId = Objects.requireNonNull(mobId);
        this.mobType = Objects.requireNonNull(mobType);
        this.mode = Objects.requireNonNull(mode);
        this.hostCategory = Objects.requireNonNull(hostCategory);
        this.difficulty = Objects.requireNonNull(difficulty);
        this.sentenceTask = mode == BattleMode.SENTENCE_COMPLETION
                ? ru.mobbattle.game.mode.SentenceTaskFactory.create(difficulty, mobType) : null;
        this.rapStructure = mode == BattleMode.RAP_BATTLE
                ? ru.mobbattle.game.mode.RapStructureFactory.forDifficulty(difficulty, "сила") : null;
        this.taskPrompt = switch (mode) {
            case SENTENCE_COMPLETION -> sentenceTask.template();
            case SPEED_TYPING -> {
                var task = ru.mobbattle.game.mode.TypingTaskFactory.create(difficulty, 90, mobType);
                yield task.text();
            }
            case RAP_BATTLE -> "РЭП-БАТЛ · " + rapStructure.lineCount() + " строк · " + rapStructure.rhythmSlots()
                    + " ритм-позиций · рифма на: " + rapStructure.rhymeTarget();
        };
    }

    public UUID id() { return id; }
    public UUID mobId() { return mobId; }
    public String mobType() { return mobType; }
    public BattleMode mode() { return mode; }
    public AgeCategory hostCategory() { return hostCategory; }
    public Difficulty difficulty() { return difficulty; }
    public String taskPrompt() { return taskPrompt; }
    public ru.mobbattle.game.mode.RapStructure rapStructure() { return rapStructure; }
    public String mobRapText() { return mobRapText; }
    public boolean setMobRapText(String value) {
        if (mode != BattleMode.RAP_BATTLE || state == State.FINISHED || state == State.CANCELLED) return false;
        String safe = value == null ? "" : value.replace("\r", "").replace("\t", " ")
                .replaceAll("[\\p{Cntrl}&&[^\n]]", " ").trim();
        if (safe.isBlank() || safe.length() > MAX_MOB_RAP_TEXT_LENGTH) return false;
        String[] lines = safe.split("\\n", -1);
        if (lines.length != rapStructure.lineCount()) return false;
        java.util.List<String> normalizedLines = new java.util.ArrayList<>(lines.length);
        for (String line : lines) {
            String normalizedLine = line.trim().replaceAll("\\s+", " ");
            if (normalizedLine.isBlank() || normalizedLine.length() > 110
                    || normalizedLine.split("\\s+").length < 3) return false;
            normalizedLines.add(normalizedLine);
        }
        mobRapText = String.join("\n", normalizedLines);
        return true;
    }
    public Optional<ru.mobbattle.ai.AiJudge.RapEvaluation> rapEvaluation(UUID playerId) {
        return Optional.ofNullable(rapEvaluations.get(playerId));
    }
    public OptionalInt rapScore(UUID playerId) {
        Integer score = rapScores.get(playerId);
        return score == null ? OptionalInt.empty() : OptionalInt.of(score);
    }
    public boolean rapEvaluationPending(UUID playerId) { return rapEvaluationPending.contains(playerId); }
    public String rapEvaluationError(UUID playerId) { return rapEvaluationErrors.getOrDefault(playerId, ""); }
    public boolean beginRapEvaluation(UUID playerId) {
        if (mode != BattleMode.RAP_BATTLE || state != State.ACTIVE || !submittedAnswers.containsKey(playerId)
                || rapEvaluations.containsKey(playerId) || rapEvaluationPending.contains(playerId)) return false;
        rapEvaluationPending.add(playerId);
        rapEvaluationErrors.remove(playerId);
        return true;
    }
    public boolean completeRapEvaluation(UUID playerId, ru.mobbattle.ai.AiJudge.RapEvaluation evaluation) {
        if (state != State.ACTIVE || !rapEvaluationPending.remove(playerId)
                || !submittedAnswers.containsKey(playerId) || evaluation == null) return false;
        rapEvaluations.put(playerId, evaluation);
        rapScores.put(playerId, BattleScoring.clamp(evaluation.coldness()));
        return true;
    }
    public boolean failRapEvaluation(UUID playerId, String reason) {
        if (!rapEvaluationPending.remove(playerId)) return false;
        String safe = reason == null ? "" : reason.replaceAll("[\\p{Cntrl}]", " ").trim();
        rapEvaluationErrors.put(playerId, safe.length() > 120 ? safe.substring(0, 120) : safe);
        return true;
    }
    public boolean hasPendingRapEvaluations() {
        return mode == BattleMode.RAP_BATTLE && !rapEvaluationPending.isEmpty();
    }

    /** True only when every active participant submitted and all local/AI evaluations are settled. */
    public boolean allParticipantsCompleted() {
        if (state != State.ACTIVE) return false;
        boolean hasParticipant = false;
        for (BattleParticipant participant : participants.values()) {
            if (!participant.acceptedHostCategory()) continue;
            hasParticipant = true;
            if (!submittedAnswers.containsKey(participant.playerId())
                    && !timedOutParticipants.contains(participant.playerId())) return false;
        }
        return hasParticipant && !hasPendingSentenceEvaluations() && !hasPendingRapEvaluations();
    }
    public Optional<ru.mobbattle.game.mode.SentenceTask> sentenceTask() { return Optional.ofNullable(sentenceTask); }
    public Optional<ru.mobbattle.game.mode.SentenceEvaluation> sentenceEvaluation(UUID playerId) {
        return Optional.ofNullable(sentenceEvaluations.get(playerId));
    }
    public OptionalInt sentenceScore(UUID playerId) {
        Integer score = sentenceScores.get(playerId);
        return score == null ? OptionalInt.empty() : OptionalInt.of(score);
    }
    public Map<UUID, Integer> sentenceScores() { return Collections.unmodifiableMap(sentenceScores); }

    /**
     * Returns only scores calculated and stored by the authoritative server.
     * Missing or failed evaluations deliberately resolve to zero; client supplied
     * score values are never consulted here.
     */
    public Map<UUID, Integer> authoritativePlayerScores() {
        Map<UUID, Integer> scores = new LinkedHashMap<>();
        for (BattleParticipant participant : participants.values()) {
            if (!participant.acceptedHostCategory()) continue;
            UUID playerId = participant.playerId();
            int score = switch (mode) {
                case SENTENCE_COMPLETION -> sentenceScores.getOrDefault(playerId, 0);
                case SPEED_TYPING -> typingColdness.getOrDefault(playerId, 0);
                case RAP_BATTLE -> rapScores.getOrDefault(playerId, 0);
            };
            scores.put(playerId, BattleScoring.clamp(score));
        }
        return Collections.unmodifiableMap(scores);
    }

    /** A sentence battle cannot be finalized while any submitted answer is still being judged. */
    public boolean hasPendingSentenceEvaluations() {
        return mode == BattleMode.SENTENCE_COMPLETION && !sentenceEvaluationPending.isEmpty();
    }
    public boolean sentenceEvaluationPending(UUID playerId) { return sentenceEvaluationPending.contains(playerId); }
    public String sentenceEvaluationError(UUID playerId) { return sentenceEvaluationErrors.getOrDefault(playerId, ""); }
    public int sentenceThermometerValue(UUID playerId) {
        Integer score = sentenceScores.get(playerId);
        // Before the AI judge returns a score, the thermometer starts at its
        // minimum mark rather than incorrectly displaying neutral (0).
        return score == null ? -60 : BattleScoring.toThermometer(score);
    }

    /** Marks a validated mode-1 answer as awaiting its server-side verdict. */
    public boolean beginSentenceEvaluation(UUID playerId) {
        if (mode != BattleMode.SENTENCE_COMPLETION || state != State.ACTIVE
                || !submittedAnswers.containsKey(playerId) || sentenceEvaluations.containsKey(playerId)
                || sentenceEvaluationPending.contains(playerId)) return false;
        sentenceEvaluationPending.add(playerId);
        sentenceEvaluationErrors.remove(playerId);
        return true;
    }

    public boolean completeSentenceEvaluation(UUID playerId, ru.mobbattle.game.mode.SentenceEvaluation evaluation) {
        if (state != State.ACTIVE || !sentenceEvaluationPending.remove(playerId)
                || !submittedAnswers.containsKey(playerId) || evaluation == null) return false;
        sentenceEvaluations.put(playerId, evaluation);
        sentenceScores.put(playerId, evaluation.serverScore());
        return true;
    }

    public boolean failSentenceEvaluation(UUID playerId, String reason) {
        if (!sentenceEvaluationPending.remove(playerId)) return false;
        String safe = reason == null ? "" : reason.replaceAll("[\\p{Cntrl}]", " ").trim();
        sentenceEvaluationErrors.put(playerId, safe.length() > 120 ? safe.substring(0, 120) : safe);
        return true;
    }

    /** Mode-specific personal thermometer; score is always computed on the server. */
    /** Value shown in the right-side HUD: mode 2 uses points, other modes use degrees. */
    public int displayValue(UUID playerId) {
        if (mode == BattleMode.SPEED_TYPING) return typingColdness.getOrDefault(playerId, 0);
        return thermometerValue(playerId);
    }

    public int thermometerValue(UUID playerId) {
        if (mode == BattleMode.SENTENCE_COMPLETION) return sentenceThermometerValue(playerId);
        if (mode == BattleMode.RAP_BATTLE) {
            Integer rap = rapScores.get(playerId);
            return rap == null ? 0 : BattleScoring.toThermometer(rap);
        }
        Integer score = typingColdness.get(playerId);
        return score == null ? 0 : BattleScoring.toThermometer(score);
    }
    public State state() { return state; }
    public long durationTicks() { return durationTicks; }
    public void setDurationSeconds(int seconds) {
        if (state != State.INVITING && state != State.CONSENT) throw new IllegalStateException("Duration is locked after start");
        durationTicks = Math.max(15L, Math.min(600L, seconds)) * 20L;
    }
    public long remainingTicks(long currentGameTime) {
        if (state != State.ACTIVE || startedAtGameTime < 0L) return durationTicks;
        return Math.max(0L, durationTicks - Math.max(0L, currentGameTime - startedAtGameTime));
    }
    public boolean isTimeExpired(long currentGameTime) {
        return state == State.ACTIVE && remainingTicks(currentGameTime) <= 0L;
    }

    /** Marks accepted participants who did not answer by the deadline; their authoritative score remains zero. */
    public boolean expireUnanswered(long currentGameTime) {
        if (!isTimeExpired(currentGameTime)) return false;
        boolean changed = false;
        for (BattleParticipant participant : participants.values()) {
            UUID playerId = participant.playerId();
            if (participant.acceptedHostCategory() && !submittedAnswers.containsKey(playerId)
                    && timedOutParticipants.add(playerId)) changed = true;
        }
        return changed;
    }

    public boolean timedOut(UUID playerId) { return timedOutParticipants.contains(playerId); }
    public Collection<BattleParticipant> participants() { return Collections.unmodifiableCollection(participants.values()); }
    public Map<UUID, String> submittedAnswers() { return Collections.unmodifiableMap(submittedAnswers); }
    public Optional<ru.mobbattle.game.mode.TypingMetrics> typingMetrics(UUID playerId) {
        return Optional.ofNullable(typingMetrics.get(playerId));
    }
    public OptionalInt typingColdness(UUID playerId) {
        Integer score = typingColdness.get(playerId);
        return score == null ? OptionalInt.empty() : OptionalInt.of(score);
    }
    /** Accepts one bounded text response per active participant. */
    public boolean submitAnswer(UUID playerId, String answer) {
        long fallbackTime = startedAtGameTime < 0L ? 0L : startedAtGameTime + 1L;
        return submitAnswer(playerId, answer, fallbackTime);
    }

    /** Server-time overload used by the network handler for authoritative typing metrics. */
    public boolean submitAnswer(UUID playerId, String answer, long currentGameTime) {
        BattleParticipant participant = participants.get(playerId);
        if (state != State.ACTIVE || participant == null || !participant.acceptedHostCategory() || answer == null
                || isTimeExpired(currentGameTime) || timedOutParticipants.contains(playerId)) return false;
        if (answer.length() > 512 || answer.codePoints().anyMatch(Character::isISOControl) || answer.isBlank()) return false;
        if (submittedAnswers.containsKey(playerId)) return false;

        String normalized = answer.strip();
        if (mode == BattleMode.RAP_BATTLE) {
            normalized = ru.mobbattle.game.mode.RapAnswerValidator.normalize(normalized, rapStructure).orElse(null);
            if (normalized == null) return false;
        }
        if (mode == BattleMode.SENTENCE_COMPLETION) {
            normalized = ru.mobbattle.game.mode.SentenceTaskFactory.fill(taskPrompt, normalized);
            if (normalized == null) return false;
        } else if (mode == BattleMode.SPEED_TYPING) {
            long started = participantStartedAt.getOrDefault(playerId, startedAtGameTime);
            long elapsedTicks = Math.max(1L, currentGameTime - started);
            long elapsedMillis = Math.max(50L, elapsedTicks * 50L);
            ru.mobbattle.game.mode.TypingFeedback feedback =
                    ru.mobbattle.game.mode.TypingFeedback.compare(taskPrompt, normalized, elapsedMillis);
            typingMetrics.put(playerId, feedback.metrics());
            typingColdness.put(playerId, feedback.metrics().coldnessScore(difficulty, taskPrompt.length()));
        }
        submittedAnswers.put(playerId, normalized);
        return true;
    }

    public void addParticipant(BattleParticipant participant) {
        if (state != State.INVITING && state != State.CONSENT) throw new IllegalStateException("Battle already started");
        BattleParticipant normalized = participant;
        normalized = participant.withConsent(!AgeConsentRules.requiresConsent(participant.personalCategory(), hostCategory));
        participants.put(normalized.playerId(), normalized);
        state = State.CONSENT;
    }

    /** The host explicitly chose this category in their settings, so their own consent is implicit. */
    public void addHost(BattleParticipant host) {
        if (state != State.INVITING && state != State.CONSENT) throw new IllegalStateException("Battle already started");
        participants.put(host.playerId(), host.withConsent(true));
        state = State.CONSENT;
    }

    public boolean resolveConsent(UUID playerId, boolean accepted) {
        return resolveConsent(playerId, accepted, startedAtGameTime < 0L ? 0L : startedAtGameTime);
    }

    /** Resolves a late-join age override; accepted players start their mode timer now. */
    public boolean resolveConsent(UUID playerId, boolean accepted, long currentGameTime) {
        if (state == State.FINISHED || state == State.CANCELLED) return false;
        BattleParticipant current = participants.get(playerId);
        if (current == null || current.acceptedHostCategory()) return false;
        if (!accepted) {
            participants.remove(playerId);
            participantStartedAt.remove(playerId);
            submittedAnswers.remove(playerId);
            timedOutParticipants.remove(playerId);
            typingMetrics.remove(playerId);
            typingColdness.remove(playerId);
            sentenceEvaluations.remove(playerId);
            sentenceScores.remove(playerId);
            sentenceEvaluationPending.remove(playerId);
            sentenceEvaluationErrors.remove(playerId);
            rapEvaluations.remove(playerId);
            rapScores.remove(playerId);
            rapEvaluationPending.remove(playerId);
            rapEvaluationErrors.remove(playerId);
            if (participants.isEmpty() && state == State.ACTIVE) state = State.CANCELLED;
            return false;
        }
        participants.put(playerId, current.withConsent(true));
        if (state == State.ACTIVE) participantStartedAt.put(playerId, currentGameTime);
        return true;
    }

    public boolean removeParticipant(UUID playerId) {
        if (state == State.FINISHED || state == State.CANCELLED) return false;
        boolean removed = participants.remove(playerId) != null;
        if (removed) {
            participantStartedAt.remove(playerId);
            submittedAnswers.remove(playerId);
            timedOutParticipants.remove(playerId);
            typingMetrics.remove(playerId);
            typingColdness.remove(playerId);
            sentenceEvaluations.remove(playerId);
            sentenceScores.remove(playerId);
            sentenceEvaluationPending.remove(playerId);
            sentenceEvaluationErrors.remove(playerId);
            rapEvaluations.remove(playerId);
            rapScores.remove(playerId);
            rapEvaluationPending.remove(playerId);
            rapEvaluationErrors.remove(playerId);
        }
        if (removed && (participants.isEmpty() || participants.values().stream().noneMatch(BattleParticipant::acceptedHostCategory))) {
            state = State.CANCELLED;
        }
        return removed;
    }

    public boolean canStart() {
        return !participants.isEmpty() && participants.values().stream().allMatch(BattleParticipant::acceptedHostCategory);
    }

    public List<UUID> playersAwaitingAgeConsent() {
        return participants.values().stream()
                .filter(p -> AgeConsentRules.requiresConsent(p.personalCategory(), hostCategory))
                .filter(p -> !p.acceptedHostCategory())
                .map(BattleParticipant::playerId)
                .toList();
    }

    public void start() { start(0L); }

    public void start(long currentGameTime) {
        if (!canStart()) throw new IllegalStateException("Consent is missing or no participants remain");
        startedAtGameTime = currentGameTime;
        participantStartedAt.clear();
        for (BattleParticipant participant : participants.values()) {
            if (participant.acceptedHostCategory()) participantStartedAt.put(participant.playerId(), currentGameTime);
        }
        state = State.ACTIVE;
    }

    public boolean isWithinLateJoinWindow(long currentGameTime) {
        if (state != State.ACTIVE || startedAtGameTime < 0L) return false;
        long elapsed = currentGameTime - startedAtGameTime;
        // A 200-tick window contains ticks 0..199; tick 200 is already outside 10 seconds.
        return elapsed >= 0L && elapsed < LATE_JOIN_WINDOW_TICKS;
    }

    /** Adds a player during the opening window; lower age settings remain pending consent. */
    public boolean addLateParticipant(BattleParticipant participant, long currentGameTime) {
        if (!isWithinLateJoinWindow(currentGameTime) || participants.containsKey(participant.playerId())) return false;
        boolean consentRequired = AgeConsentRules.requiresConsent(participant.personalCategory(), hostCategory);
        participants.put(participant.playerId(), participant.withConsent(!consentRequired));
        if (!consentRequired) participantStartedAt.put(participant.playerId(), currentGameTime);
        return true;
    }

    public void finish() {
        if (state != State.ACTIVE) throw new IllegalStateException("Battle is not active");
        state = State.FINISHED;
    }

    public void cancel() {
        if (state == State.FINISHED) return;
        state = State.CANCELLED;
    }
}
