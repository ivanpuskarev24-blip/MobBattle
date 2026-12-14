package ru.mobbattle;

import ru.mobbattle.battle.*;
import ru.mobbattle.progression.ProgressionStore;
import java.util.UUID;

/** Dependency-free smoke checks for the battle core. Run with tools/run-core-smoke.sh. */
public final class StandaloneLifecycleSmoke {
    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    public static void main(String[] args) {
        voluntaryLeaveDuringPendingRapEvaluation();
        exactLateJoinBoundary();
        activeBattleAggroIsolation();
        combatInterruptionRules();
        scoreAggregationAndModeCounters();
        pvpRules();
        pvpMatchSession();
        pvpSameTickSubmissionTieBreak();
        pvpNoSubmissionTimeoutNoContest();
        sentenceVerdictIsExactlyThreeWords();
        directHitDuelRegistry();
        consistentRapAnswerValidation();
        progressionRestoreBoundsAndIsolation();
        System.out.println("StandaloneLifecycleSmoke: PASS (13 scenarios)");
    }

    private static void voluntaryLeaveDuringPendingRapEvaluation() {
        BattleSessionRegistry registry = new BattleSessionRegistry();
        UUID mob = UUID.randomUUID();
        UUID creator = UUID.randomUUID();
        UUID teammate = UUID.randomUUID();
        BattleSession session = new BattleSession(mob, "minecraft:zombie",
                BattleMode.RAP_BATTLE, AgeCategory.AGE_12, Difficulty.LEVEL_1);
        check(registry.register(session), "session registration");
        check(registry.addHost(session.id(), new BattleParticipant(creator, AgeCategory.AGE_12, true, true)), "host registration");
        check(registry.addParticipant(session.id(), new BattleParticipant(teammate, AgeCategory.AGE_12, true, true)), "teammate registration");
        check(registry.start(session.id(), 500L), "session start");
        check(session.submitAnswer(creator, "раз два три четыре"), "creator answer accepted");
        check(session.beginRapEvaluation(creator), "AI evaluation enters pending state");
        check(registry.removeParticipant(session.id(), creator), "creator can leave");
        check(!session.rapEvaluationPending(creator), "pending AI state cleared for leaver");
        check(!session.submittedAnswers().containsKey(creator), "answer removed for leaver");
        check(session.state() == BattleSession.State.ACTIVE, "battle continues for teammate");
        check(registry.byPlayer(creator).isEmpty(), "creator reservation released");
        check(registry.byPlayer(teammate).orElseThrow() == session, "teammate remains registered");
        check(registry.byMob(mob).orElseThrow() == session, "mob remains reserved");
        check(registry.removeParticipant(session.id(), teammate), "last participant can leave");
        check(registry.byId(session.id()).isEmpty(), "empty session removed");
        check(registry.byMob(mob).isEmpty(), "mob reservation released");
    }


    private static void activeBattleAggroIsolation() {
        BattleSessionRegistry registry = new BattleSessionRegistry();
        UUID battleMob = UUID.randomUUID();
        UUID host = UUID.randomUUID();
        UUID joined = UUID.randomUUID();
        UUID pendingConsent = UUID.randomUUID();
        UUID unrelatedPlayer = UUID.randomUUID();
        UUID otherHostileMob = UUID.randomUUID();

        BattleSession session = new BattleSession(battleMob, "minecraft:zombie",
                BattleMode.SPEED_TYPING, AgeCategory.AGE_16, Difficulty.LEVEL_2);
        check(registry.register(session), "aggro test session registration");
        check(registry.addHost(session.id(), new BattleParticipant(host, AgeCategory.AGE_16, true, true)),
                "aggro test host registration");
        check(registry.start(session.id(), 2_000L), "aggro test battle start");
        check(registry.addLateParticipant(session.id(),
                new BattleParticipant(joined, AgeCategory.AGE_16, true, true), 2_001L),
                "accepted late participant joins");
        check(registry.addLateParticipant(session.id(),
                new BattleParticipant(pendingConsent, AgeCategory.AGE_12, false, true), 2_002L),
                "lower-age participant waits for consent");

        check(registry.activeBattleByPlayer(host).isPresent(), "host is protected during active battle");
        check(registry.activeBattleByPlayer(joined).isPresent(), "accepted late joiner is protected");
        check(registry.activeBattleByPlayer(pendingConsent).isEmpty(),
                "participant awaiting age consent is not treated as active yet");
        check(registry.shouldSuppressMobAggro(host, otherHostileMob),
                "unrelated hostile mob cannot target host");
        check(!registry.shouldSuppressMobAggro(host, battleMob),
                "the challenged mob remains associated with this battle");
        check(registry.shouldSuppressMobAggro(joined, otherHostileMob),
                "unrelated hostile mob cannot target a co-op participant");
        check(!registry.shouldSuppressMobAggro(unrelatedPlayer, otherHostileMob),
                "players outside an active battle keep normal target behavior");
        check(!registry.shouldSuppressMobAggro(pendingConsent, otherHostileMob),
                "pending age-consent player is not protected before acceptance");

        check(registry.resolveConsent(session.id(), pendingConsent, true, 2_010L),
                "pending participant accepts age consent");
        check(registry.shouldSuppressMobAggro(pendingConsent, otherHostileMob),
                "accepted participant becomes protected immediately");
    }

    private static void combatInterruptionRules() {
        check(BattleCombatRules.shouldCancelMobDamage(true),
                "mobs use the challenge system instead of ordinary damage, even outside a battle");
        check(!BattleCombatRules.shouldCancelMobDamage(false),
                "non-mob damage is not affected by the mob protection rule");
        check(!BattleCombatRules.shouldCancelPlayerHit(false, false, false),
                "vanilla player damage remains available when no duel can start");
        check(BattleCombatRules.shouldCancelPlayerHit(false, false, true),
                "vanilla player damage is cancelled after a duel starts");
        check(BattleCombatRules.shouldCancelPlayerHit(true, false, false)
                        && BattleCombatRules.shouldCancelPlayerHit(false, true, false),
                "player attacks cannot interrupt either participant of an existing battle");
    }

    private static void scoreAggregationAndModeCounters() {
        check(BattleScoring.averageScore(java.util.List.of(80, 60)) == 70,
                "team score must be the mean of equally weighted players");
        check(BattleScoring.toThermometer(0) == -60, "zero score maps to -60 degrees");
        check(BattleScoring.toThermometer(100) == 30, "perfect score maps to +30 degrees");
        check(BattleScoring.averageThermometer(java.util.List.of(20, -40, -30, -50)) == -25,
                "row temperatures must be averaged and stay in the thermometer range");
        check(BattleScoring.averageThermometer(java.util.List.of(-60, 30)) == -15,
                "thermometer average must not sum beyond the scale");

        ProgressionStore store = new ProgressionStore();
        UUID player = UUID.randomUUID();
        check(store.recordModeMobDefeat(player, BattleMode.SENTENCE_COMPLETION) == 1,
                "mode 1 counter increments");
        check(store.recordModeMobDefeat(player, BattleMode.SPEED_TYPING) == 1,
                "mode 2 counter is independent");
        check(store.getModeMobDefeats(player, BattleMode.SENTENCE_COMPLETION) == 1,
                "mode 1 count remains independent");
        check(store.getModeMobDefeats(player, BattleMode.RAP_BATTLE) == 0,
                "mode 3 starts at zero");
        check(store.recordPvpWin(player) == 1 && store.getPvpWins(player) == 1,
                "PvP wins have their own persistent counter");
        check(store.getModeMobDefeats(player, BattleMode.SPEED_TYPING) == 1,
                "PvP wins do not alter mob-defeat counters");
    }

    private static void pvpRules() {
        java.util.Random random = new java.util.Random(42L);
        Difficulty rolled = PvpMatchRules.rollSharedDifficulty(random);
        check(rolled != null, "PvP must roll a valid shared difficulty");
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();
        PvpMatchRules.Outcome win = PvpMatchRules.resolve(first, 91, second, 74);
        check(win.winner() == PvpMatchRules.Winner.FIRST_PLAYER, "higher score wins PvP");
        check(win.firstScore() == 91 && win.secondScore() == 74, "PvP scores are clamped and retained");
        check(PvpMatchRules.resolve(first, 70, second, 70).winner() == PvpMatchRules.Winner.DRAW,
                "equal PvP scores are a draw");
        check(PvpMatchRules.resolve(first, -10, second, 140).secondScore() == 100,
                "PvP scores must be clamped to 0..100");
        boolean rejectedSamePlayer = false;
        try { PvpMatchRules.resolve(first, 50, first, 60); }
        catch (IllegalArgumentException expected) { rejectedSamePlayer = true; }
        check(rejectedSamePlayer, "same player cannot fight themselves");
    }


    private static void pvpMatchSession() {
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();
        PvpMatchSession match = new PvpMatchSession(first, second, BattleMode.SPEED_TYPING, Difficulty.LEVEL_3);
        check(match.contains(first) && match.contains(second), "match contains exactly its two competitors");
        check(match.taskPrompt() != null && !match.taskPrompt().isBlank(), "one shared task is generated");
        check(match.taskPrompt().equals(match.taskPrompt()), "both competitors read the same immutable task");
        check(match.difficulty() == Difficulty.LEVEL_3, "difficulty is fixed for the whole match");
        check(match.submitAnswer(first, "ответ первого"), "first answer accepted");
        check(match.submitScore(first, 80), "score can be recorded after answer");
        check(match.outcome().isEmpty() && match.state() == PvpMatchSession.State.ACTIVE,
                "match must wait for second player's completed evaluation");
        check(match.submitAnswer(second, "ответ второго"), "second answer accepted");
        check(match.submitScore(second, 65), "second score accepted");
        check(match.state() == PvpMatchSession.State.FINISHED, "match finishes after both scores");
        check(match.outcome().orElseThrow().winner() == PvpMatchRules.Winner.FIRST_PLAYER,
                "outcome compares only the two PvP scores");
        check(!match.submitScore(second, 100), "score cannot be overwritten");

        PvpMatchSession tied = new PvpMatchSession(UUID.randomUUID(), UUID.randomUUID(),
                BattleMode.SPEED_TYPING, Difficulty.LEVEL_1, 100L, 1_800L);
        check(tied.submitAnswer(tied.firstPlayer(), "одинаковый ответ", 110L), "first tied answer accepted");
        check(tied.submitAnswer(tied.secondPlayer(), "одинаковый ответ", 120L), "second tied answer accepted");
        check(tied.submitScore(tied.firstPlayer(), 80), "first tied score accepted");
        check(tied.submitScore(tied.secondPlayer(), 80), "second tied score accepted");
        check(tied.outcome().orElseThrow().winner() == PvpMatchRules.Winner.FIRST_PLAYER,
                "equal PvP scores are broken by earlier server-recorded submission; no match draw");

        PvpMatchSession forfeited = new PvpMatchSession(UUID.randomUUID(), UUID.randomUUID(),
                BattleMode.SPEED_TYPING, Difficulty.LEVEL_2);
        UUID quitter = forfeited.firstPlayer();
        UUID remaining = forfeited.secondPlayer();
        check(forfeited.forfeit(quitter), "disconnect during PvP is a forfeit");
        check(forfeited.state() == PvpMatchSession.State.FINISHED
                        && forfeited.outcome().orElseThrow().winner() == PvpMatchRules.Winner.SECOND_PLAYER,
                "the remaining competitor wins when the opponent disconnects");
        check(!forfeited.forfeit(remaining), "a finished match cannot be forfeited again");

        PvpMatchSession cancelled = new PvpMatchSession(UUID.randomUUID(), UUID.randomUUID(),
                BattleMode.SENTENCE_COMPLETION, Difficulty.LEVEL_2);
        check(cancelled.cancel() && cancelled.state() == PvpMatchSession.State.CANCELLED,
                "disconnect can cancel an unfinished PvP match");
        check(cancelled.answers().isEmpty() && cancelled.scores().isEmpty(),
                "cancelled match clears private round data");

        PvpMatchSession sentence = new PvpMatchSession(UUID.randomUUID(), UUID.randomUUID(),
                BattleMode.SENTENCE_COMPLETION, Difficulty.LEVEL_1, 500L, 1_800L);
        String expectedBlanks = sentence.sentenceTask().orElseThrow().blankCount() == 0 ? "" :
                java.util.stream.IntStream.range(0, sentence.sentenceTask().orElseThrow().blankCount())
                        .mapToObj(i -> "слово").collect(java.util.stream.Collectors.joining(" "));
        check(sentence.submitAnswer(sentence.firstPlayer(), expectedBlanks, 520L),
                "sentence PvP accepts exactly the shared template's number of words");
        check(sentence.elapsedMillis(sentence.firstPlayer()) == 1_000L,
                "submission time is computed on the server from game ticks");
        check(!sentence.submitAnswer(sentence.secondPlayer(), "одно", 521L),
                "sentence PvP rejects a response with the wrong gap count");

        PvpMatchSession timed = new PvpMatchSession(UUID.randomUUID(), UUID.randomUUID(),
                BattleMode.SPEED_TYPING, Difficulty.LEVEL_2, 2_000L, 100L);
        check(timed.submitAnswer(timed.firstPlayer(), "частичный ответ", 2_020L),
                "typing PvP accepts a bounded answer before deadline");
        check(timed.beginEvaluation(timed.firstPlayer()), "typing score can enter pending state");
        check(!timed.expireUnanswered(2_099L), "PvP deadline does not fire early");
        check(timed.expireUnanswered(2_100L), "deadline marks the missing opponent as timed out");
        check(timed.score(timed.secondPlayer()).orElseThrow() == 0,
                "timed-out opponent receives zero points");
        check(timed.state() == PvpMatchSession.State.ACTIVE,
                "deadline waits for already-pending evaluation");
        check(timed.submitScore(timed.firstPlayer(), 75),
                "pending evaluation can finish after deadline");
        check(timed.state() == PvpMatchSession.State.FINISHED
                        && timed.outcome().orElseThrow().winner() == PvpMatchRules.Winner.FIRST_PLAYER,
                "PvP resolves after the pending score arrives");
        check(!timed.submitAnswer(timed.secondPlayer(), "late", 2_101L),
                "late answer cannot replace a timeout result");
    }


    private static void pvpNoSubmissionTimeoutNoContest() {
        PvpMatchSession match = new PvpMatchSession(UUID.randomUUID(), UUID.randomUUID(),
                BattleMode.SPEED_TYPING, Difficulty.LEVEL_1, 3_000L, 100L);
        check(match.expireUnanswered(3_100L), "PvP deadline expires when nobody submits");
        check(match.state() == PvpMatchSession.State.FINISHED, "no-submission match finishes at deadline");
        check(match.outcome().orElseThrow().winner() == PvpMatchRules.Winner.NO_CONTEST,
                "neither attacker nor defender gets a win when neither submitted an answer");
        check(match.outcome().orElseThrow().firstScore() == 0
                        && match.outcome().orElseThrow().secondScore() == 0,
                "both no-submission scores remain zero");
    }

    private static void sentenceVerdictIsExactlyThreeWords() {
        ru.mobbattle.game.mode.SentenceEvaluation evaluation =
                new ru.mobbattle.game.mode.SentenceEvaluation(true, true, true, true,
                        75, "Слишком длинный вердикт от модели", "feedback");
        check(evaluation.verdict().split("\\s+").length == 3,
                "sentence mode verdict is normalized to exactly three words");
    }

    private static void consistentRapAnswerValidation() {
        UUID player = UUID.randomUUID();
        BattleSession cooperative = new BattleSession(UUID.randomUUID(), "minecraft:zombie",
                BattleMode.RAP_BATTLE, AgeCategory.AGE_12, Difficulty.LEVEL_1);
        cooperative.addHost(new BattleParticipant(player, AgeCategory.AGE_12, true, true));
        cooperative.start(100L);
        check(!cooperative.submitAnswer(player, "123 456 789 000", 110L),
                "cooperative rap rejects slots without letters");
        check(!cooperative.submitAnswer(player, "!!! ??? ... ###", 110L),
                "cooperative rap rejects symbol-only slots");
        check(cooperative.submitAnswer(player, "бит 456x панч сила", 110L),
                "cooperative rap accepts slots containing letters");

        PvpMatchSession pvp = new PvpMatchSession(UUID.randomUUID(), UUID.randomUUID(),
                BattleMode.RAP_BATTLE, Difficulty.LEVEL_1, 100L, 1_800L);
        check(!pvp.submitAnswer(pvp.firstPlayer(), "123 456 789 000", 110L),
                "PvP rap applies the same letter validation");
        check(pvp.submitAnswer(pvp.firstPlayer(), "бит 456x панч сила", 110L),
                "PvP rap accepts a valid rhythm-slot answer");
    }


    private static void progressionRestoreBoundsAndIsolation() {
        ProgressionStore store = new ProgressionStore(4);
        UUID player = UUID.randomUUID();
        store.restoreWinCount(player, "minecraft:zombie", 99);
        store.restoreModeMobDefeats(player, BattleMode.RAP_BATTLE, 12);
        store.restorePvpWins(player, 17);
        check(store.getWins(player, "minecraft:zombie") == 4, "restored mastery wins are capped");
        check(store.getModeMobDefeats(player, BattleMode.RAP_BATTLE) == 12, "mode defeat counter restores directly");
        check(store.getPvpWins(player) == 17, "PvP counter restores independently");
        store.restoreWinCount(player, "minecraft:zombie", -1);
        store.restoreModeMobDefeats(player, BattleMode.RAP_BATTLE, Integer.MAX_VALUE);
        check(store.getWins(player, "minecraft:zombie") == 0, "negative restored wins clamp to zero");
        check(store.getModeMobDefeats(player, BattleMode.RAP_BATTLE) == 1_000_000,
                "restored mode counter has an upper bound");
        check(store.getModeMobDefeats(player, BattleMode.SPEED_TYPING) == 0,
                "restoring one mode does not affect another");
    }

    private static void pvpSameTickSubmissionTieBreak() {
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();
        PvpMatchSession match = new PvpMatchSession(first, second, BattleMode.SPEED_TYPING,
                Difficulty.LEVEL_1, 2_000L, 1_800L);
        check(match.submitAnswer(second, "второй ответ", 2_010L), "second player can submit first");
        check(match.submitAnswer(first, "первый ответ", 2_010L), "first player can submit in same game tick");
        check(match.submitScore(first, 70), "first equal score accepted");
        check(match.submitScore(second, 70), "second equal score accepted");
        check(match.outcome().orElseThrow().winner() == PvpMatchRules.Winner.SECOND_PLAYER,
                "same-tick score ties go to the first server-recorded submission");
    }

    private static void directHitDuelRegistry() {
        PvpMatchRegistry duels = new PvpMatchRegistry();
        UUID attacker = UUID.randomUUID();
        UUID target = UUID.randomUUID();
        UUID third = UUID.randomUUID();
        PvpMatchSession duel = duels.startDuel(attacker, target, BattleMode.SPEED_TYPING,
                Difficulty.LEVEL_2, 1_000L, 1_800L).orElseThrow();
        check(duel.firstPlayer().equals(attacker) && duel.secondPlayer().equals(target),
                "the player who hits first and the target become the exact duel pair");
        check(duel.mode() == BattleMode.SPEED_TYPING,
                "the attacker's selected mode is shared by both competitors");
        check(duels.isMatched(attacker) && duels.isMatched(target),
                "both duel participants are reserved by the same match");
        check(duels.startDuel(third, attacker, BattleMode.RAP_BATTLE,
                Difficulty.LEVEL_1, 1_001L, 1_800L).isEmpty(),
                "a third player cannot interrupt an active duel");
        check(duels.cancelForPlayer(attacker).orElseThrow().equals(target),
                "disconnect forfeit identifies the opponent");
        check(duel.state() == PvpMatchSession.State.FINISHED
                        && duel.outcome().orElseThrow().winner() == PvpMatchRules.Winner.SECOND_PLAYER,
                "disconnect is a technical loss for the leaving player and a win for the opponent");
        check(!duels.isBusy(attacker) && !duels.isBusy(target),
                "finished duel releases both player reservations");
        check(duels.startDuel(attacker, attacker, BattleMode.RAP_BATTLE,
                Difficulty.LEVEL_1, 1_002L, 1_800L).isEmpty(),
                "self-targeting cannot create a PvP duel");
    }

    private static void exactLateJoinBoundary() {
        BattleSessionRegistry registry = new BattleSessionRegistry();
        UUID mob = UUID.randomUUID();
        UUID host = UUID.randomUUID();
        BattleSession session = new BattleSession(mob, "minecraft:skeleton",
                BattleMode.SPEED_TYPING, AgeCategory.AGE_12, Difficulty.LEVEL_1);
        check(registry.register(session), "late-join session registration");
        check(registry.addHost(session.id(), new BattleParticipant(host, AgeCategory.AGE_12, true, true)), "late-join host registration");
        check(registry.start(session.id(), 1_000L), "late-join session start");
        UUID at199 = UUID.randomUUID();
        check(registry.addLateParticipant(session.id(), new BattleParticipant(at199, AgeCategory.AGE_12, true, true), 1_199L),
                "tick 199 must be inside the 200-tick window");
        UUID at200 = UUID.randomUUID();
        check(!registry.addLateParticipant(session.id(), new BattleParticipant(at200, AgeCategory.AGE_12, true, true), 1_200L),
                "tick 200 must be outside the window");
    }
}
