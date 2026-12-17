package ru.mobbattle;

import org.junit.jupiter.api.Test;
import ru.mobbattle.battle.*;
import ru.mobbattle.game.mode.*;
import ru.mobbattle.progression.ProgressionStore;

import java.util.Collections;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class BattleRulesTest {
    @Test
    void enderDragonWitherAndWardenAreBossLikeNotOrdinaryMobs() {
        assertTrue(BossMobRules.isBossTypeId("minecraft:ender_dragon"));
        assertTrue(BossMobRules.isBossTypeId("minecraft:wither"));
        assertTrue(BossMobRules.isBossTypeId("minecraft:warden"));
        assertFalse(BossMobRules.isBossTypeId("minecraft:elder_guardian"));
        assertFalse(BossMobRules.isBossTypeId("minecraft:ravager"));
        assertFalse(BossMobRules.isBossTypeId(null));
        assertEquals(Difficulty.LEVEL_5,
                Difficulty.forEncounter(BossMobRules.isBossTypeId("minecraft:warden"), 0));
        assertEquals(Difficulty.LEVEL_5,
                Difficulty.forEncounter(BossMobRules.isBossTypeId("minecraft:ender_dragon"), 4));
    }

    @Test
    void ordinaryMobDamageIsSuppressedByTheChallengeSystemAtAllTimes() {
        assertTrue(BattleCombatRules.shouldCancelMobDamage(true));
        assertFalse(BattleCombatRules.shouldCancelMobDamage(false));
    }

    @Test
    void vanillaPlayerDamageIsCancelledOnlyForStartedOrProtectedDuels() {
        assertFalse(BattleCombatRules.shouldCancelPlayerHit(false, false, false));
        assertTrue(BattleCombatRules.shouldCancelPlayerHit(false, false, true));
        assertTrue(BattleCombatRules.shouldCancelPlayerHit(true, false, false));
        assertTrue(BattleCombatRules.shouldCancelPlayerHit(false, true, false));
    }
    @Test
    void pvpStartsOnlyForTheTwoPlayersInTheDirectHitEvent() {
        PvpMatchRegistry matches = new PvpMatchRegistry();
        UUID attacker = UUID.randomUUID();
        UUID target = UUID.randomUUID();
        UUID third = UUID.randomUUID();
        PvpMatchSession duel = matches.startDuel(attacker, target, BattleMode.SPEED_TYPING,
                Difficulty.LEVEL_2, 100L, 1_800L).orElseThrow();
        assertEquals(attacker, duel.firstPlayer());
        assertEquals(target, duel.secondPlayer());
        assertEquals(BattleMode.SPEED_TYPING, duel.mode());
        assertTrue(matches.isBusy(attacker));
        assertTrue(matches.isBusy(target));
        assertTrue(matches.startDuel(third, attacker, BattleMode.RAP_BATTLE,
                Difficulty.LEVEL_1, 101L, 1_800L).isEmpty());
        assertEquals(target, matches.cancelForPlayer(attacker).orElseThrow());
        assertFalse(matches.isBusy(attacker));
        assertFalse(matches.isBusy(target));
    }

    @Test
    void pvpSessionUsesOneSharedTaskAndWaitsForBothServerScores() {
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();
        PvpMatchSession match = new PvpMatchSession(first, second, BattleMode.SENTENCE_COMPLETION,
                Difficulty.LEVEL_2, 500L, 1_800L);
        long t = 500L;
        java.util.Set<String> prompts = new java.util.HashSet<>();
        for (int round = 1; round <= 4; round++) {
            assertEquals(round, match.currentRound());
            assertTrue(prompts.add(match.taskPrompt()), "tasks must not repeat inside one match");
            assertTrue(match.submitAnswer(first, fullPvp(match), t + 20L));
            assertTrue(match.beginEvaluation(first));
            assertTrue(match.submitAnswer(second, fullPvp(match), t + 30L));
            assertTrue(match.submitScore(second, 60));
            assertEquals(PvpMatchSession.State.ACTIVE, match.state());
            assertTrue(match.submitScore(first, 85));
            if (round < 4) {
                assertEquals(PvpMatchSession.State.ACTIVE, match.state());
                t += 200L;
                assertTrue(match.advanceRound(t));
            }
        }
        assertEquals(PvpMatchSession.State.FINISHED, match.state());
        assertEquals(PvpMatchRules.Winner.FIRST_PLAYER, match.outcome().orElseThrow().winner());
    }

    @Test
    void pvpWinsAreStoredSeparatelyFromMobVictoryCounters() {
        ProgressionStore store = new ProgressionStore();
        UUID player = UUID.randomUUID();
        store.recordModeMobDefeat(player, BattleMode.SENTENCE_COMPLETION);
        assertEquals(1, store.recordPvpWin(player));
        assertEquals(1, store.getPvpWins(player));
        assertEquals(1, store.getModeMobDefeats(player, BattleMode.SENTENCE_COMPLETION));
        assertEquals(0, store.getModeMobDefeats(player, BattleMode.SPEED_TYPING));
    }

    @Test
    void sentenceTemplatesHaveDifficultySpecificGapCounts() {
        int[] expected = {2, 3, 4, 5, 6};
        for (int level = 1; level <= 5; level++) {
            for (int iteration = 0; iteration < 100; iteration++) {
                SentenceTask task = SentenceTaskFactory.create(Difficulty.fromLevel(level));
                assertEquals(expected[level - 1], task.blankCount());
                String words = String.join(" ", Collections.nCopies(task.blankCount(), "слово"));
                String completed = SentenceTaskFactory.fill(task.template(), words);
                assertNotNull(completed);
                assertFalse(completed.contains("_____"));
                assertNull(SentenceTaskFactory.fill(task.template(), "одно"));
            }
        }
    }

    @Test
    void punctuationIsNotValidatedWhenFillingGaps() {
        String result = SentenceTaskFactory.fill("_____ увидел _____!", "кот собаку");
        assertEquals("кот увидел собаку!", result);
    }

    @Test
    void sentenceModeAcceptsPunctuationWithoutValidatingIt() {
        assertEquals("кот, увидел собаку!!!", SentenceTaskFactory.fill("_____ увидел _____", "кот, собаку!!!"));
        assertNotNull(SentenceTaskFactory.fill("_____ увидел _____", "«кот» собаку."));
    }

    @Test
    void rapStructureScalesWithDifficulty() {
        int[] lines = {2, 3, 4, 6, 8};
        for (int level = 1; level <= 5; level++) {
            RapStructure structure = RapStructureFactory.forDifficulty(Difficulty.fromLevel(level), "а");
            assertEquals(lines[level - 1], structure.lineCount());
            assertEquals(level + 3, structure.rhythmSlots());
        }
    }

    @Test
    void battleScoringComparesThermometerScoresAndHandlesTies() {
        assertEquals(BattleScoring.Winner.PLAYER, BattleScoring.compare(88, 70).winner());
        assertEquals(BattleScoring.Winner.MOB, BattleScoring.compare(20, 70).winner());
        assertEquals(BattleScoring.Winner.DRAW, BattleScoring.compare(70, 70).winner());
        assertEquals(100, BattleScoring.compare(150, -5).playerScore());
        assertEquals(0, BattleScoring.compare(150, -5).mobScore());
    }


    @Test
    void teamScoreIsTheAverageAndThermometerNeverExceedsItsScale() {
        assertEquals(70, BattleScoring.averageScore(java.util.List.of(80, 60)));
        assertEquals(-60, BattleScoring.toThermometer(0));
        assertEquals(30, BattleScoring.toThermometer(100));
        assertEquals(-25, BattleScoring.averageThermometer(java.util.List.of(20, -40, -30, -50)));
        assertEquals(-15, BattleScoring.averageThermometer(java.util.List.of(-60, 30)));
    }

    @Test
    void mobDefeatCountersAreIndependentForEachMode() {
        ProgressionStore store = new ProgressionStore();
        UUID player = UUID.randomUUID();
        assertEquals(1, store.recordModeMobDefeat(player, BattleMode.SENTENCE_COMPLETION));
        assertEquals(1, store.recordModeMobDefeat(player, BattleMode.SPEED_TYPING));
        assertEquals(2, store.recordModeMobDefeat(player, BattleMode.SENTENCE_COMPLETION));
        assertEquals(2, store.getModeMobDefeats(player, BattleMode.SENTENCE_COMPLETION));
        assertEquals(1, store.getModeMobDefeats(player, BattleMode.SPEED_TYPING));
        assertEquals(0, store.getModeMobDefeats(player, BattleMode.RAP_BATTLE));
    }

    @Test
    void speedTypingDisplaysPointsWhileSentenceModeDisplaysDegrees() {
        UUID player = UUID.randomUUID();
        BattleSession typing = new BattleSession(UUID.randomUUID(), "minecraft:zombie",
                BattleMode.SPEED_TYPING, AgeCategory.AGE_12, Difficulty.LEVEL_1);
        typing.addHost(new BattleParticipant(player, AgeCategory.AGE_12, true, true));
        typing.start(100L);
        assertTrue(typing.submitAnswer(player, typing.taskPrompt(), 300L));
        assertEquals(typing.typingColdness(player).orElseThrow(), typing.displayValue(player));

        BattleSession sentence = new BattleSession(UUID.randomUUID(), "minecraft:zombie",
                BattleMode.SENTENCE_COMPLETION, AgeCategory.AGE_12, Difficulty.LEVEL_1);
        sentence.addHost(new BattleParticipant(player, AgeCategory.AGE_12, true, true));
        sentence.start(100L);
        assertEquals(-60, sentence.displayValue(player));
    }


    @Test
    void cooperativeResultsWaitUntilEveryRemainingPlayerAndJudgeFinish() {
        BattleSession session = new BattleSession(UUID.randomUUID(), "minecraft:zombie",
                BattleMode.RAP_BATTLE, AgeCategory.AGE_12, Difficulty.LEVEL_1);
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();
        session.addHost(new BattleParticipant(first, AgeCategory.AGE_12, true, true));
        session.addParticipant(new BattleParticipant(second, AgeCategory.AGE_12, true, true));
        session.start(100L);
        assertTrue(session.submitAnswer(first, "бит рифма панч сила", 120L));
        assertTrue(session.beginRapEvaluation(first));
        assertFalse(session.allParticipantsCompleted());
        assertTrue(session.submitAnswer(second, "бит рифма панч сила", 130L));
        assertTrue(session.beginRapEvaluation(second));
        assertFalse(session.allParticipantsCompleted());
        assertTrue(session.completeRapEvaluation(first,
                new ru.mobbattle.ai.AiJudge.RapEvaluation(70, "Хорошо звучит", "рифмы", "ритм")));
        assertFalse(session.allParticipantsCompleted());
        assertTrue(session.completeRapEvaluation(second,
                new ru.mobbattle.ai.AiJudge.RapEvaluation(80, "Очень хорошо звучит", "рифмы", "ритм")));
        // One finished exchange is not a finished battle: three more rounds follow.
        assertFalse(session.allParticipantsCompleted());
        assertEquals(BattleSession.RoundEvent.ROUND_COMPLETED, drive(session, 130L));
    }

    @Test
    void sentenceJudgeResultClampsThermometerScore() {
        SentenceEvaluation evaluation = new SentenceEvaluation(true, true, true, true, 140, "холодно и мощно", "Хороший ответ");
        assertEquals(100, evaluation.coldness());
        assertTrue(evaluation.passed());
    }

    @Test
    void typingFeedbackMarksCorrectIncorrectAndUpcomingCharacters() {
        TypingFeedback feedback = TypingFeedback.compare("мир", "мр", 1000);
        assertEquals(TypingFeedback.State.CORRECT, feedback.characters().get(0).state());
        assertEquals(TypingFeedback.State.INCORRECT, feedback.characters().get(1).state());
        assertEquals('р', feedback.characters().get(1).typed());
        assertEquals(TypingFeedback.State.UPCOMING, feedback.characters().get(2).state());
        assertEquals(1, feedback.metrics().correctCharacters());
        assertEquals(1, feedback.metrics().incorrectCharacters());
    }

    @Test
    void groupProgressOnlyAdvancesPlayersAtTheMinimum() {
        ProgressionStore store = new ProgressionStore();
        UUID lower = UUID.randomUUID();
        UUID higher = UUID.randomUUID();
        store.recordWin(higher, "minecraft:zombie", 0); // higher player has one previous win
        store.recordWin(lower, "minecraft:zombie", 0);  // lower player catches up
        store.recordWin(higher, "minecraft:zombie", 0); // higher player gets no award at group minimum 0
        assertEquals(1, store.getWins(lower, "minecraft:zombie"));
        assertEquals(1, store.getWins(higher, "minecraft:zombie"));
    }

    @Test
    void battleDeadlineCountsDownAndExpiresOnServerTime() {
        BattleSession session = new BattleSession(UUID.randomUUID(), "minecraft:zombie",
                BattleMode.SPEED_TYPING, AgeCategory.AGE_12, Difficulty.LEVEL_1);
        UUID player = UUID.randomUUID();
        session.addHost(new BattleParticipant(player, AgeCategory.AGE_12, true, true));
        session.setDurationSeconds(15);
        session.start(1_000L);
        assertEquals(300L, session.remainingTicks(1_000L));
        assertEquals(100L, session.remainingTicks(1_200L));
        assertFalse(session.isTimeExpired(1_299L));
        assertTrue(session.isTimeExpired(1_300L));
    }

    @Test
    void sessionRegistryPreventsDuplicateMobAndPlayerParticipation() {
        BattleSessionRegistry registry = new BattleSessionRegistry();
        UUID mobId = UUID.randomUUID();
        BattleSession first = new BattleSession(mobId, "minecraft:zombie", BattleMode.SENTENCE_COMPLETION,
                AgeCategory.AGE_12, Difficulty.LEVEL_1);
        assertTrue(registry.register(first));
        assertFalse(registry.register(new BattleSession(mobId, "minecraft:zombie", BattleMode.SENTENCE_COMPLETION,
                AgeCategory.AGE_12, Difficulty.LEVEL_1)));
        UUID playerId = UUID.randomUUID();
        assertTrue(registry.addParticipant(first.id(), new BattleParticipant(playerId, AgeCategory.AGE_12, false, true)));
        assertFalse(registry.addParticipant(first.id(), new BattleParticipant(playerId, AgeCategory.AGE_12, false, true)));
        assertTrue(registry.byPlayer(playerId).isPresent());
        assertTrue(registry.remove(first.id()));
        assertTrue(registry.byPlayer(playerId).isEmpty());
    }

    @Test
    void participantCanVoluntarilyLeaveActiveBattleAndIsReleasedFromRegistry() {
        BattleSessionRegistry registry = new BattleSessionRegistry();
        UUID mobId = UUID.randomUUID();
        UUID hostId = UUID.randomUUID();
        UUID guestId = UUID.randomUUID();
        BattleSession session = new BattleSession(mobId, "minecraft:zombie", BattleMode.SPEED_TYPING,
                AgeCategory.AGE_12, Difficulty.LEVEL_1);
        assertTrue(registry.register(session));
        assertTrue(registry.addHost(session.id(), new BattleParticipant(hostId, AgeCategory.AGE_12, true, true)));
        assertTrue(registry.addParticipant(session.id(), new BattleParticipant(guestId, AgeCategory.AGE_12, true, true)));
        assertTrue(registry.start(session.id(), 100L));

        assertTrue(registry.removeParticipant(session.id(), guestId));
        assertTrue(registry.byPlayer(guestId).isEmpty());
        assertTrue(registry.byPlayer(hostId).isPresent());
        assertEquals(BattleSession.State.ACTIVE, registry.byId(session.id()).orElseThrow().state());

        assertTrue(registry.removeParticipant(session.id(), hostId));
        assertTrue(registry.byPlayer(hostId).isEmpty());
        assertTrue(registry.byId(session.id()).isEmpty());
        assertTrue(registry.byMob(mobId).isEmpty());
    }

    @Test
    void hostAgeOverrideWaitsForConsentBeforeStarting() {
        BattleSession session = new BattleSession(UUID.randomUUID(), "minecraft:zombie", BattleMode.RAP_BATTLE,
                AgeCategory.AGE_18, Difficulty.LEVEL_1);
        UUID player = UUID.randomUUID();
        session.addParticipant(new BattleParticipant(player, AgeCategory.AGE_12, false, true));
        assertFalse(session.canStart());
        assertEquals(java.util.List.of(player), session.playersAwaitingAgeConsent());
        assertTrue(session.resolveConsent(player, true));
        assertTrue(session.canStart());
    }

    @Test
    void onlyLowestProgressingWinnersReceiveGroupProgress() {
        ProgressionStore store = new ProgressionStore();
        UUID lower = UUID.randomUUID();
        UUID higher = UUID.randomUUID();
        store.recordWin(higher, "minecraft:skeleton", 0);
        var advanced = store.recordGroupWin(java.util.List.of(lower, higher), java.util.List.of(lower, higher), "minecraft:skeleton");
        assertEquals(java.util.Set.of(lower), advanced);
        assertEquals(1, store.getWins(lower, "minecraft:skeleton"));
        assertEquals(1, store.getWins(higher, "minecraft:skeleton"));
    }

    @Test
    void activeBattleAcceptsOneBoundedAnswerFromEachParticipant() {
        BattleSession session = new BattleSession(UUID.randomUUID(), "minecraft:zombie",
                BattleMode.SENTENCE_COMPLETION, AgeCategory.AGE_12, Difficulty.LEVEL_1);
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();
        session.addHost(new BattleParticipant(first, AgeCategory.AGE_12, true, true));
        session.addParticipant(new BattleParticipant(second, AgeCategory.AGE_12, true, true));
        session.start();

        assertTrue(session.submitAnswer(first, full(session)));
        assertFalse(session.submitAnswer(first, full(session)));
        assertTrue(session.submitAnswer(second, full(session)));
        assertFalse(session.submitAnswer(second, "x".repeat(513)));
        assertFalse(session.submitAnswer(second, ""));
        assertFalse(session.submittedAnswers().get(first).contains("_____"));
        assertTrue(session.submittedAnswers().get(first).contains("кот"));
    }


    @Test
    void typingAccuracyCountsMissingCharactersAgainstTheWholePrompt() {
        TypingFeedback feedback = TypingFeedback.compare("кот", "ко", 10_000);
        assertEquals(2.0 / 3.0 * 100.0, feedback.metrics().accuracyPercent(3), 0.001);
        assertEquals(100.0, feedback.metrics().accuracyPercent(), 0.001);
    }

    @Test
    void speedTypingSubmissionStoresServerTimedMetricsAndPersonalThermometer() {
        BattleSession session = new BattleSession(UUID.randomUUID(), "minecraft:zombie",
                BattleMode.SPEED_TYPING, AgeCategory.AGE_12, Difficulty.LEVEL_1);
        UUID player = UUID.randomUUID();
        session.addHost(new BattleParticipant(player, AgeCategory.AGE_12, true, true));
        session.start(1_000L);
        assertTrue(session.submitAnswer(player, session.taskPrompt(), 1_200L));
        assertTrue(session.typingMetrics(player).isPresent());
        assertTrue(session.typingColdness(player).orElseThrow() >= 0);
        assertTrue(session.typingColdness(player).orElseThrow() <= 100);
        assertTrue(session.thermometerValue(player) >= -60);
        assertTrue(session.thermometerValue(player) <= 30);
        assertFalse(session.submitAnswer(player, session.taskPrompt(), 1_300L));
    }

    @Test
    void lateJoinTypingTimerStartsWhenThatPlayerJoins() {
        BattleSession session = new BattleSession(UUID.randomUUID(), "minecraft:zombie",
                BattleMode.SPEED_TYPING, AgeCategory.AGE_12, Difficulty.LEVEL_1);
        UUID host = UUID.randomUUID();
        UUID latePlayer = UUID.randomUUID();
        session.addHost(new BattleParticipant(host, AgeCategory.AGE_12, true, true));
        session.start(1_000L);
        assertTrue(session.addLateParticipant(
                new BattleParticipant(latePlayer, AgeCategory.AGE_12, true, true), 1_050L));
        assertTrue(session.submitAnswer(latePlayer, session.taskPrompt(), 1_060L));
        assertEquals(500L, session.typingMetrics(latePlayer).orElseThrow().elapsedMillis());
    }

    @Test
    void rapBattleRequiresOneWordForEveryRhythmPositionAndScoresOnlyAfterAiJudge() {
        BattleSession session = new BattleSession(UUID.randomUUID(), "minecraft:zombie",
                BattleMode.RAP_BATTLE, AgeCategory.AGE_12, Difficulty.LEVEL_1);
        UUID player = UUID.randomUUID();
        session.addHost(new BattleParticipant(player, AgeCategory.AGE_12, true, true));
        session.start(50L);
        assertEquals(4, session.rapStructure().rhythmSlots());
        assertFalse(session.submitAnswer(player, "arbitrary text", 60L));
        assertTrue(session.submitAnswer(player, "бит рифма панч сила", 60L));
        assertTrue(session.beginRapEvaluation(player));
        assertTrue(session.hasPendingRapEvaluations());
        assertEquals(0, session.authoritativePlayerScores().get(player));
        var evaluation = new ru.mobbattle.ai.AiJudge.RapEvaluation(87, "Сильно звучит", "точные рифмы", "мало панчей");
        assertTrue(session.completeRapEvaluation(player, evaluation));
        assertFalse(session.hasPendingRapEvaluations());
        assertEquals(87, session.authoritativePlayerScores().get(player));
        assertEquals(87, session.rapScore(player).orElseThrow());
        assertFalse(session.completeRapEvaluation(player, evaluation));
    }

    @Test
    void cooperativeRapBattleRejectsRhythmSlotsWithoutLetters() {
        BattleSession session = new BattleSession(UUID.randomUUID(), "minecraft:zombie",
                BattleMode.RAP_BATTLE, AgeCategory.AGE_12, Difficulty.LEVEL_1);
        UUID player = UUID.randomUUID();
        session.addHost(new BattleParticipant(player, AgeCategory.AGE_12, true, true));
        session.start(50L);
        assertFalse(session.submitAnswer(player, "123 456 789 000", 60L));
        assertFalse(session.submitAnswer(player, "!!! ??? ... ###", 60L));
        assertTrue(session.submitAnswer(player, "бит 456x панч сила", 60L));
    }

    @Test
    void pvpRapBattleUsesTheSameLetterValidationAsCooperativeBattle() {
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();
        PvpMatchSession match = new PvpMatchSession(first, second, BattleMode.RAP_BATTLE,
                Difficulty.LEVEL_1, 50L, 1_800L);
        assertFalse(match.submitAnswer(first, "123 456 789 000", 60L));
        assertFalse(match.submitAnswer(first, "!!! ??? ... ###", 60L));
        assertTrue(match.submitAnswer(first, "бит 456x панч сила", 60L));
    }

    @Test
    void rapJudgeVerdictIsNormalizedToExactlyThreeWords() {
        assertEquals("Слишком круто звучит", new ru.mobbattle.ai.AiJudge.RapEvaluation(
                75, "Слишком круто звучит прямо сейчас", "рифмы", "ошибки").verdict());
        assertEquals(3, new ru.mobbattle.ai.AiJudge.RapEvaluation(
                75, "Мощно", "рифмы", "ошибки").verdict().split("\\s+").length);
    }

    @Test
    void rapBattleRejectsMissingOrMultiwordRhythmSlots() {
        BattleSession session = new BattleSession(UUID.randomUUID(), "minecraft:zombie",
                BattleMode.RAP_BATTLE, AgeCategory.AGE_12, Difficulty.LEVEL_2);
        UUID player = UUID.randomUUID();
        session.addHost(new BattleParticipant(player, AgeCategory.AGE_12, true, true));
        session.start(50L);
        assertEquals(5, session.rapStructure().rhythmSlots());
        assertFalse(session.submitAnswer(player, "one two three four", 60L));
        assertFalse(session.submitAnswer(player, "one two three four five six", 60L));
        assertFalse(session.submitAnswer(player, "one two three four five six", 60L));
    }

    @Test
    void answerCannotBeSubmittedBeforeBattleStartsOrByNonParticipant() {
        BattleSession session = new BattleSession(UUID.randomUUID(), "minecraft:zombie",
                BattleMode.SPEED_TYPING, AgeCategory.AGE_12, Difficulty.LEVEL_1);
        UUID participant = UUID.randomUUID();
        session.addHost(new BattleParticipant(participant, AgeCategory.AGE_12, true, true));
        assertFalse(session.submitAnswer(participant, "answer"));
        session.start();
        assertFalse(session.submitAnswer(UUID.randomUUID(), "answer"));
    }

    @Test
    void lateJoinIsAllowedOnlyDuringFirstTenSecondsAndRequiresAgeConsentWhenNeeded() {
        BattleSession session = new BattleSession(UUID.randomUUID(), "minecraft:zombie",
                BattleMode.SENTENCE_COMPLETION, AgeCategory.AGE_18, Difficulty.LEVEL_1);
        UUID host = UUID.randomUUID();
        UUID latePlayer = UUID.randomUUID();
        session.addHost(new BattleParticipant(host, AgeCategory.AGE_18, true, true));
        session.start(1_000L);

        BattleParticipant younger = new BattleParticipant(latePlayer, AgeCategory.AGE_12, false, true);
        assertTrue(session.isWithinLateJoinWindow(1_199L));
        assertFalse(session.isWithinLateJoinWindow(1_200L));
        assertTrue(session.addLateParticipant(younger, 1_199L));
        assertFalse(session.participants().stream()
                .filter(p -> p.playerId().equals(latePlayer)).findFirst().orElseThrow().acceptedHostCategory());
        assertFalse(session.submitAnswer(latePlayer, "answer"));
        assertTrue(session.resolveConsent(latePlayer, true));
        assertTrue(session.submitAnswer(latePlayer, full(session)));
        assertFalse(session.isWithinLateJoinWindow(1_200L));
        assertFalse(session.addLateParticipant(new BattleParticipant(UUID.randomUUID(), AgeCategory.AGE_18, true, true), 1_200L));
    }

    @Test
    void lateJoinAgeConsentStartsTypingClockWhenPlayerAccepts() {
        BattleSession session = new BattleSession(UUID.randomUUID(), "minecraft:zombie",
                BattleMode.SPEED_TYPING, AgeCategory.AGE_18, Difficulty.LEVEL_1);
        UUID host = UUID.randomUUID();
        UUID joiner = UUID.randomUUID();
        session.addHost(new BattleParticipant(host, AgeCategory.AGE_18, true, true));
        session.start(1_000L);
        assertTrue(session.addLateParticipant(
                new BattleParticipant(joiner, AgeCategory.AGE_12, false, true), 1_100L));
        assertFalse(session.submitAnswer(joiner, "test", 1_150L));
        assertTrue(session.resolveConsent(joiner, true, 1_200L));
        assertTrue(session.submitAnswer(joiner, "test", 1_220L));
        assertEquals(1_000L, session.typingMetrics(joiner).orElseThrow().elapsedMillis());
    }

    @Test
    void coordinatorCanJoinByClickingAnExistingParticipantDuringOpeningWindow() {
        BattleSessionRegistry registry = new BattleSessionRegistry();
        BattleCoordinator coordinator = new BattleCoordinator(registry);
        UUID host = UUID.randomUUID();
        UUID mob = UUID.randomUUID();
        BattleSession session = coordinator.create(mob, "minecraft:zombie",
                new BattleParticipant(host, AgeCategory.AGE_12, true, true),
                BattleMode.SPEED_TYPING, AgeCategory.AGE_12, Difficulty.LEVEL_1).orElseThrow();
        assertTrue(coordinator.start(session.id(), 50L));
        UUID joiner = UUID.randomUUID();
        assertEquals(BattleCoordinator.LateJoinResult.JOINED,
                coordinator.joinDuringOpening(host,
                        new BattleParticipant(joiner, AgeCategory.AGE_12, false, true), 249L));
        assertTrue(coordinator.byPlayer(joiner).isPresent());
        UUID secondJoiner = UUID.randomUUID();
        assertEquals(BattleCoordinator.LateJoinResult.JOINED,
                coordinator.joinDuringOpening(joiner,
                        new BattleParticipant(secondJoiner, AgeCategory.AGE_12, false, true), 249L));
        assertTrue(coordinator.byPlayer(secondJoiner).isPresent());
        assertEquals(BattleCoordinator.LateJoinResult.WINDOW_CLOSED,
                coordinator.joinDuringOpening(joiner,
                        new BattleParticipant(UUID.randomUUID(), AgeCategory.AGE_12, false, true), 250L));
    }

    @Test
    void lateJoinWindowIsExactlyTwoHundredTicksAndDoesNotRestartForNewParticipants() {
        BattleSession session = new BattleSession(UUID.randomUUID(), "minecraft:zombie",
                BattleMode.SPEED_TYPING, AgeCategory.AGE_12, Difficulty.LEVEL_1);
        UUID host = UUID.randomUUID();
        UUID firstJoiner = UUID.randomUUID();
        UUID secondJoiner = UUID.randomUUID();
        session.addHost(new BattleParticipant(host, AgeCategory.AGE_12, true, true));
        session.start(5_000L);
        assertTrue(session.addLateParticipant(
                new BattleParticipant(firstJoiner, AgeCategory.AGE_12, true, true), 5_199L));
        assertTrue(session.isWithinLateJoinWindow(5_199L));
        assertFalse(session.isWithinLateJoinWindow(5_200L));
        assertFalse(session.addLateParticipant(
                new BattleParticipant(secondJoiner, AgeCategory.AGE_12, true, true), 5_200L));
    }

    @Test
    void decliningLateJoinConsentRemovesOnlyThatPlayerFromTheRegistry() {
        BattleSessionRegistry registry = new BattleSessionRegistry();
        BattleCoordinator coordinator = new BattleCoordinator(registry);
        UUID host = UUID.randomUUID();
        UUID mob = UUID.randomUUID();
        BattleSession session = coordinator.create(mob, "minecraft:zombie",
                new BattleParticipant(host, AgeCategory.AGE_18, true, true),
                BattleMode.SPEED_TYPING, AgeCategory.AGE_18, Difficulty.LEVEL_1).orElseThrow();
        assertTrue(coordinator.start(session.id(), 10L));
        UUID joiner = UUID.randomUUID();
        assertEquals(BattleCoordinator.LateJoinResult.CONSENT_REQUIRED,
                coordinator.joinDuringOpening(host,
                        new BattleParticipant(joiner, AgeCategory.AGE_12, false, true), 11L));
        assertTrue(coordinator.byPlayer(joiner).isPresent());
        assertFalse(coordinator.answerAgeConsent(session.id(), joiner, false, 12L));
        assertTrue(coordinator.byPlayer(joiner).isEmpty());
        assertTrue(coordinator.byPlayer(host).isPresent());
        assertEquals(BattleSession.State.ACTIVE, coordinator.bySessionId(session.id()).orElseThrow().state());
    }

    @Test
    void bossDifficultyIsFixedAtFive() {
        assertEquals(Difficulty.LEVEL_5, Difficulty.forEncounter(true, 0));
        assertEquals(Difficulty.LEVEL_1, Difficulty.forEncounter(false, 0));
        assertEquals(Difficulty.LEVEL_5, Difficulty.forEncounter(false, 4));
    }

    @Test
    void ageOverrideRequiresConsentOnlyForLowerPersonalCategory() {
        assertTrue(AgeConsentRules.requiresConsent(AgeCategory.AGE_12, AgeCategory.AGE_18));
        assertFalse(AgeConsentRules.canJoin(AgeCategory.AGE_12, AgeCategory.AGE_18, false));
        assertTrue(AgeConsentRules.canJoin(AgeCategory.AGE_18, AgeCategory.AGE_12, false));
    }

    @Test
    void sentenceEvaluationUsesServerWeightedScoreAndClampsColdness() {
        SentenceEvaluation evaluation = new SentenceEvaluation(true, true, true, true,
                100, "Отличный ответ", "Связно и оригинально");
        assertEquals(100, evaluation.serverScore());
        SentenceEvaluation weak = new SentenceEvaluation(false, false, false, false,
                0, "Слабый ответ", "Есть ошибки");
        assertEquals(0, weak.serverScore());
        SentenceEvaluation bounded = new SentenceEvaluation(true, true, true, true,
                150, "Оценка", "Текст");
        assertEquals(100, bounded.coldness());
    }

    @Test
    void sentenceEvaluationCanOnlyCompleteAfterValidatedSubmissionAndPendingState() {
        BattleSession session = new BattleSession(UUID.randomUUID(), "minecraft:zombie",
                BattleMode.SENTENCE_COMPLETION, AgeCategory.AGE_12, Difficulty.LEVEL_1);
        UUID player = UUID.randomUUID();
        session.addHost(new BattleParticipant(player, AgeCategory.AGE_12, true, true));
        session.start(100L);
        assertFalse(session.beginSentenceEvaluation(player));
        assertTrue(session.submitAnswer(player, full(session)));
        assertTrue(session.beginSentenceEvaluation(player));
        assertTrue(session.sentenceEvaluationPending(player));
        SentenceEvaluation evaluation = new SentenceEvaluation(true, true, true, true,
                80, "Хороший ответ", "Смысл сохранён");
        assertTrue(session.completeSentenceEvaluation(player, evaluation));
        assertFalse(session.sentenceEvaluationPending(player));
        assertEquals(96, session.sentenceScore(player).orElseThrow());
        assertFalse(session.completeSentenceEvaluation(player, evaluation));
        assertEquals(-60 + Math.round(96 * 0.9f), session.thermometerValue(player));
    }

    @Test
    void sentenceEvaluationFailureDoesNotInventAScore() {
        BattleSession session = new BattleSession(UUID.randomUUID(), "minecraft:zombie",
                BattleMode.SENTENCE_COMPLETION, AgeCategory.AGE_12, Difficulty.LEVEL_1);
        UUID player = UUID.randomUUID();
        session.addHost(new BattleParticipant(player, AgeCategory.AGE_12, true, true));
        session.start(100L);
        assertTrue(session.submitAnswer(player, full(session)));
        assertTrue(session.beginSentenceEvaluation(player));
        assertTrue(session.failSentenceEvaluation(player, "API unavailable"));
        assertFalse(session.sentenceEvaluationPending(player));
        assertTrue(session.sentenceScore(player).isEmpty());
        assertEquals("API unavailable", session.sentenceEvaluationError(player));
    }
    @Test
    void authoritativeSentenceScoreFeedsSharedBattleResultAndWaitsForAi() {
        BattleSession session = new BattleSession(UUID.randomUUID(), "minecraft:zombie",
                BattleMode.SENTENCE_COMPLETION, AgeCategory.AGE_12, Difficulty.LEVEL_1);
        UUID player = UUID.randomUUID();
        session.addHost(new BattleParticipant(player, AgeCategory.AGE_12, true, true));
        session.start(10L);
        assertTrue(session.submitAnswer(player, full(session)));
        assertTrue(session.beginSentenceEvaluation(player));
        assertTrue(session.hasPendingSentenceEvaluations());
        assertEquals(0, session.authoritativePlayerScores().get(player));
        assertTrue(session.completeSentenceEvaluation(player,
                new SentenceEvaluation(true, true, true, true, 80, "Хорошо", "Связно")));
        assertFalse(session.hasPendingSentenceEvaluations());
        assertEquals(96, session.authoritativePlayerScores().get(player));
    }

    @Test
    void authoritativeTypingScoreUsesServerCalculatedColdness() {
        BattleSession session = new BattleSession(UUID.randomUUID(), "minecraft:zombie",
                BattleMode.SPEED_TYPING, AgeCategory.AGE_12, Difficulty.LEVEL_1);
        UUID player = UUID.randomUUID();
        session.addHost(new BattleParticipant(player, AgeCategory.AGE_12, true, true));
        session.start(100L);
        assertTrue(session.submitAnswer(player, session.taskPrompt(), 300L));
        assertEquals(session.typingColdness(player).orElseThrow(),
                session.authoritativePlayerScores().get(player));
    }

    @Test
    void failedAiJudgeDoesNotCreateFakeAuthoritativePoints() {
        BattleSession session = new BattleSession(UUID.randomUUID(), "minecraft:zombie",
                BattleMode.SENTENCE_COMPLETION, AgeCategory.AGE_12, Difficulty.LEVEL_1);
        UUID player = UUID.randomUUID();
        session.addHost(new BattleParticipant(player, AgeCategory.AGE_12, true, true));
        session.start(100L);
        assertTrue(session.submitAnswer(player, full(session)));
        assertTrue(session.beginSentenceEvaluation(player));
        assertTrue(session.failSentenceEvaluation(player, "API unavailable"));
        assertEquals(0, session.authoritativePlayerScores().get(player));
        assertFalse(session.hasPendingSentenceEvaluations());
    }


    @Test
    void coordinatorCancellationReleasesMobAndEveryParticipantReservation() {
        BattleSessionRegistry registry = new BattleSessionRegistry();
        BattleCoordinator coordinator = new BattleCoordinator(registry);
        UUID mobId = UUID.randomUUID();
        UUID hostId = UUID.randomUUID();
        UUID guestId = UUID.randomUUID();
        BattleSession session = new BattleSession(mobId, "minecraft:zombie",
                BattleMode.SPEED_TYPING, AgeCategory.AGE_12, Difficulty.LEVEL_1);
        assertTrue(registry.register(session));
        assertTrue(registry.addHost(session.id(), new BattleParticipant(hostId, AgeCategory.AGE_12, true, true)));
        assertTrue(registry.addParticipant(session.id(), new BattleParticipant(guestId, AgeCategory.AGE_12, true, true)));
        assertTrue(registry.start(session.id(), 10L));

        assertTrue(coordinator.cancel(session.id()));
        assertTrue(coordinator.bySessionId(session.id()).isEmpty());
        assertTrue(coordinator.byMob(mobId).isEmpty());
        assertTrue(coordinator.byPlayer(hostId).isEmpty());
        assertTrue(coordinator.byPlayer(guestId).isEmpty());
        assertTrue(coordinator.activeSessions().isEmpty());
    }

    @Test
    void voluntaryLeaveFromOneParticipantKeepsOtherPlayersAndBattleActive() {
        BattleSessionRegistry registry = new BattleSessionRegistry();
        BattleCoordinator coordinator = new BattleCoordinator(registry);
        UUID mobId = UUID.randomUUID();
        UUID hostId = UUID.randomUUID();
        UUID guestId = UUID.randomUUID();
        BattleSession session = new BattleSession(mobId, "minecraft:zombie",
                BattleMode.SENTENCE_COMPLETION, AgeCategory.AGE_12, Difficulty.LEVEL_1);
        assertTrue(registry.register(session));
        assertTrue(registry.addHost(session.id(), new BattleParticipant(hostId, AgeCategory.AGE_12, true, true)));
        assertTrue(registry.addParticipant(session.id(), new BattleParticipant(guestId, AgeCategory.AGE_12, true, true)));
        assertTrue(registry.start(session.id(), 10L));
        assertTrue(session.submitAnswer(hostId, full(session)));
        assertTrue(session.beginSentenceEvaluation(hostId));

        assertTrue(coordinator.leave(session.id(), hostId));
        assertEquals(BattleSession.State.ACTIVE, session.state());
        assertTrue(session.participants().stream().noneMatch(p -> p.playerId().equals(hostId)));
        assertTrue(session.participants().stream().anyMatch(p -> p.playerId().equals(guestId)));
        assertTrue(session.submittedAnswers().isEmpty());
        assertFalse(session.hasPendingSentenceEvaluations());
        assertTrue(coordinator.byPlayer(hostId).isEmpty());
        assertEquals(session, coordinator.byPlayer(guestId).orElseThrow());
        assertEquals(session, coordinator.byMob(mobId).orElseThrow());
    }

    @Test
    void lastParticipantLeavingRemovesCancelledSessionAndMobReservation() {
        BattleSessionRegistry registry = new BattleSessionRegistry();
        BattleCoordinator coordinator = new BattleCoordinator(registry);
        UUID mobId = UUID.randomUUID();
        UUID hostId = UUID.randomUUID();
        BattleSession session = new BattleSession(mobId, "minecraft:skeleton",
                BattleMode.SPEED_TYPING, AgeCategory.AGE_12, Difficulty.LEVEL_1);
        assertTrue(registry.register(session));
        assertTrue(registry.addHost(session.id(), new BattleParticipant(hostId, AgeCategory.AGE_12, true, true)));
        assertTrue(registry.start(session.id(), 10L));

        assertTrue(coordinator.leave(session.id(), hostId));
        assertTrue(coordinator.bySessionId(session.id()).isEmpty());
        assertTrue(coordinator.byMob(mobId).isEmpty());
        assertTrue(coordinator.byPlayer(hostId).isEmpty());
    }

    @Test
    void battleCreatorCanLeaveDuringPendingRapJudgingWithoutStoppingOtherPlayers() {
        BattleSessionRegistry registry = new BattleSessionRegistry();
        BattleCoordinator coordinator = new BattleCoordinator(registry);
        UUID mobId = UUID.randomUUID();
        UUID creatorId = UUID.randomUUID();
        UUID otherId = UUID.randomUUID();
        BattleSession session = new BattleSession(mobId, "minecraft:zombie",
                BattleMode.RAP_BATTLE, AgeCategory.AGE_12, Difficulty.LEVEL_1);
        assertTrue(registry.register(session));
        assertTrue(registry.addHost(session.id(), new BattleParticipant(creatorId, AgeCategory.AGE_12, true, true)));
        assertTrue(registry.addParticipant(session.id(), new BattleParticipant(otherId, AgeCategory.AGE_12, true, true)));
        assertTrue(registry.start(session.id(), 100L));
        assertTrue(session.submitAnswer(creatorId, "раз два три четыре"));
        assertTrue(session.beginRapEvaluation(creatorId));

        assertTrue(coordinator.leave(session.id(), creatorId));

        assertEquals(BattleSession.State.ACTIVE, session.state());
        assertFalse(session.hasPendingRapEvaluations());
        assertTrue(session.submittedAnswers().isEmpty());
        assertTrue(coordinator.byPlayer(creatorId).isEmpty());
        assertEquals(session, coordinator.byPlayer(otherId).orElseThrow());
        assertEquals(session, coordinator.byMob(mobId).orElseThrow());
    }


    @Test
    void voluntaryLeaveCanCancelAnInvitationBeforeTheBattleStarts() {
        BattleSessionRegistry registry = new BattleSessionRegistry();
        BattleCoordinator coordinator = new BattleCoordinator(registry);
        UUID mobId = UUID.randomUUID();
        UUID hostId = UUID.randomUUID();
        BattleSession session = new BattleSession(mobId, "minecraft:zombie",
                BattleMode.RAP_BATTLE, AgeCategory.AGE_12, Difficulty.LEVEL_1);
        assertTrue(registry.register(session));
        assertTrue(registry.addHost(session.id(), new BattleParticipant(hostId, AgeCategory.AGE_12, true, true)));
        assertEquals(BattleSession.State.CONSENT, session.state());

        assertTrue(coordinator.leaveVoluntarily(session.id(), hostId));
        assertTrue(coordinator.bySessionId(session.id()).isEmpty());
        assertTrue(coordinator.byPlayer(hostId).isEmpty());
        assertTrue(coordinator.byMob(mobId).isEmpty());
    }

    @Test
    void voluntaryLeaveIsRejectedAfterBattleStartsButServerLifecycleRemovalStillWorks() {
        BattleSessionRegistry registry = new BattleSessionRegistry();
        BattleCoordinator coordinator = new BattleCoordinator(registry);
        UUID mobId = UUID.randomUUID();
        UUID hostId = UUID.randomUUID();
        BattleSession session = new BattleSession(mobId, "minecraft:zombie",
                BattleMode.RAP_BATTLE, AgeCategory.AGE_12, Difficulty.LEVEL_2);
        assertTrue(registry.register(session));
        assertTrue(registry.addHost(session.id(), new BattleParticipant(hostId, AgeCategory.AGE_12, true, true)));
        assertTrue(registry.start(session.id(), 200L));

        assertFalse(coordinator.leaveVoluntarily(session.id(), hostId));
        assertEquals(BattleSession.State.ACTIVE, session.state());
        assertEquals(1, session.participants().size());
        assertEquals(session, coordinator.byPlayer(hostId).orElseThrow());

        // The server lifecycle still has a separate administrative removal path.
        assertTrue(coordinator.leave(session.id(), hostId));
        assertTrue(coordinator.byPlayer(hostId).isEmpty());
    }

    @Test
    void playerCannotLeaveAnotherSessionOrRemoveAnotherParticipant() {
        BattleSessionRegistry registry = new BattleSessionRegistry();
        BattleCoordinator coordinator = new BattleCoordinator(registry);
        UUID mobId = UUID.randomUUID();
        UUID hostId = UUID.randomUUID();
        UUID strangerId = UUID.randomUUID();
        BattleSession session = new BattleSession(mobId, "minecraft:skeleton",
                BattleMode.SPEED_TYPING, AgeCategory.AGE_12, Difficulty.LEVEL_1);
        assertTrue(registry.register(session));
        assertTrue(registry.addHost(session.id(), new BattleParticipant(hostId, AgeCategory.AGE_12, true, true)));
        assertTrue(registry.start(session.id(), 0L));

        assertFalse(coordinator.leave(session.id(), strangerId));

        assertEquals(BattleSession.State.ACTIVE, session.state());
        assertEquals(1, session.participants().size());
        assertEquals(session, coordinator.byPlayer(hostId).orElseThrow());
        assertEquals(session, coordinator.byMob(mobId).orElseThrow());
    }

    @Test
    void registryExposesOnlyActiveSessionsForLifecycleCleanup() {
        BattleSessionRegistry registry = new BattleSessionRegistry();
        BattleSession active = new BattleSession(UUID.randomUUID(), "minecraft:zombie",
                BattleMode.SPEED_TYPING, AgeCategory.AGE_12, Difficulty.LEVEL_1);
        active.addHost(new BattleParticipant(UUID.randomUUID(), AgeCategory.AGE_12, true, true));
        assertTrue(registry.register(active));
        assertTrue(registry.start(active.id(), 40L));

        BattleSession waiting = new BattleSession(UUID.randomUUID(), "minecraft:skeleton",
                BattleMode.SPEED_TYPING, AgeCategory.AGE_12, Difficulty.LEVEL_1);
        assertTrue(registry.register(waiting));

        assertEquals(java.util.List.of(active), registry.activeSessions());
        assertThrows(UnsupportedOperationException.class, () -> registry.activeSessions().clear());
    }


    @Test
    void pvpEqualScoresUseEarliestServerRecordedSubmissionEvenWithinOneTick() {
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();
        PvpMatchSession match = new PvpMatchSession(first, second, BattleMode.SPEED_TYPING,
                Difficulty.LEVEL_1, 2_000L, 1_800L);
        long t = 2_000L;
        for (int round = 1; round <= 4; round++) {
            assertTrue(match.submitAnswer(second, "ответ второго", t + 10L));
            assertTrue(match.submitAnswer(first, "ответ первого", t + 10L));
            assertTrue(match.submitScore(first, 70));
            assertTrue(match.submitScore(second, 70));
            if (round < 4) { t += 200L; assertTrue(match.advanceRound(t)); }
        }
        assertEquals(PvpMatchRules.Winner.SECOND_PLAYER, match.outcome().orElseThrow().winner());
    }

    @Test
    void pvpTimeoutWithNoSubmissionsIsNoContestAndDoesNotRewardInitiator() {
        PvpMatchSession match = new PvpMatchSession(UUID.randomUUID(), UUID.randomUUID(),
                BattleMode.SPEED_TYPING, Difficulty.LEVEL_1, 1_000L, 100L);
        long t = 1_000L;
        for (int round = 1; round <= 4; round++) {
            t += 100L;
            assertTrue(match.expireUnanswered(t));
            if (round < 4) { assertEquals(PvpMatchSession.State.ACTIVE, match.state()); t += 100L; assertTrue(match.advanceRound(t)); }
        }
        assertEquals(PvpMatchSession.State.FINISHED, match.state());
        assertEquals(PvpMatchRules.Winner.NO_CONTEST, match.outcome().orElseThrow().winner());
        assertEquals(0, match.outcome().orElseThrow().firstScore());
        assertEquals(0, match.outcome().orElseThrow().secondScore());
    }

    @Test
    void pvpDisconnectForfeitAwardsTheRemainingPlayerTheWin() {
        PvpMatchRegistry registry = new PvpMatchRegistry();
        UUID leaving = UUID.randomUUID();
        UUID remaining = UUID.randomUUID();
        PvpMatchSession match = registry.startDuel(leaving, remaining, BattleMode.SPEED_TYPING,
                Difficulty.LEVEL_1, 100L, 1_800L).orElseThrow();
        assertEquals(remaining, registry.cancelForPlayer(leaving).orElseThrow());
        assertEquals(PvpMatchSession.State.FINISHED, match.state());
        assertEquals(PvpMatchRules.Winner.SECOND_PLAYER, match.outcome().orElseThrow().winner());
        assertFalse(registry.isBusy(leaving));
        assertFalse(registry.isBusy(remaining));
    }

    @Test
    void cooperativeDeadlineMarksMissingAnswerAsZeroAndCompletesSession() {
        UUID player = UUID.randomUUID();
        BattleSession session = new BattleSession(UUID.randomUUID(), "minecraft:zombie",
                BattleMode.SPEED_TYPING, AgeCategory.AGE_12, Difficulty.LEVEL_1);
        session.addHost(new BattleParticipant(player, AgeCategory.AGE_12, true, true));
        session.setDurationSeconds(15);
        session.start(1_000L);

        assertFalse(session.isTimeExpired(1_299L));
        assertFalse(session.expireUnanswered(1_299L));
        assertTrue(session.isTimeExpired(1_300L));
        assertTrue(session.expireUnanswered(1_300L));
        assertTrue(session.timedOut(player));
        assertFalse(session.allParticipantsCompleted());
        runToEnd(session, 1_300L);
        assertTrue(session.allParticipantsCompleted());
        assertEquals(0, session.authoritativePlayerScores().get(player));
        assertFalse(session.submitAnswer(player, "слишком поздно", 1_300L));
    }

    @Test
    void submittedAnswerStillWaitsForAiEvaluationAfterDeadline() {
        UUID player = UUID.randomUUID();
        BattleSession session = new BattleSession(UUID.randomUUID(), "minecraft:zombie",
                BattleMode.SENTENCE_COMPLETION, AgeCategory.AGE_12, Difficulty.LEVEL_1);
        session.addHost(new BattleParticipant(player, AgeCategory.AGE_12, true, true));
        session.setDurationSeconds(15);
        session.start(2_000L);
        assertTrue(session.submitAnswer(player, full(session), 2_010L));
        assertTrue(session.beginSentenceEvaluation(player));
        session.expireUnanswered(2_300L + 0L);
        assertFalse(session.allParticipantsCompleted());
        assertTrue(session.completeSentenceEvaluation(player,
                new SentenceEvaluation(true, true, true, true, 70, "три слова здесь", "хорошо")));
        assertFalse(session.allParticipantsCompleted());
        assertEquals(BattleSession.RoundEvent.ROUND_COMPLETED, drive(session, 2_300L));
    }


    @Test
    void hostDisconnectCancelsSessionWhenOnlyLateJoinConsentIsPending() {
        BattleSessionRegistry registry = new BattleSessionRegistry();
        UUID mobId = UUID.randomUUID();
        UUID hostId = UUID.randomUUID();
        UUID pendingId = UUID.randomUUID();
        BattleSession session = new BattleSession(mobId, "minecraft:zombie",
                BattleMode.SPEED_TYPING, AgeCategory.AGE_18, Difficulty.LEVEL_1);
        assertTrue(registry.register(session));
        assertTrue(registry.addHost(session.id(), new BattleParticipant(hostId, AgeCategory.AGE_18, true, true)));
        assertTrue(registry.start(session.id(), 100L));
        assertTrue(registry.addLateParticipant(session.id(),
                new BattleParticipant(pendingId, AgeCategory.AGE_6, false, true), 110L));

        assertTrue(registry.removeParticipant(session.id(), hostId));

        assertTrue(registry.byId(session.id()).isEmpty());
        assertTrue(registry.byPlayer(pendingId).isEmpty());
        assertTrue(registry.byMob(mobId).isEmpty());
        assertFalse(registry.resolveConsent(session.id(), pendingId, true, 111L));
    }

    @Test
    void mobRapTextAcceptsLongerValidVersesWithinTheExpandedPacketLimit() {
        BattleSession session = new BattleSession(UUID.randomUUID(), "examplemod:long_name_mob",
                BattleMode.RAP_BATTLE, AgeCategory.AGE_12, Difficulty.LEVEL_4);
        String line = "Сильный ритм ведёт меня через ночной город и длинные дороги к победе без остановки";
        String verse = String.join("\n", java.util.Collections.nCopies(6, line));
        assertTrue(verse.length() > 420);
        assertTrue(verse.length() <= BattleSession.MAX_MOB_RAP_TEXT_LENGTH);
        assertTrue(session.setMobRapText(verse));
        assertEquals(verse, session.mobRapText());
    }


    // ---- helpers for the four-round model ----
    private static String full(BattleSession session) {
        int n = session.sentenceTask().orElseThrow().blankCount();
        String[] words = {"кот", "дом", "лес", "ночь", "река", "гора", "ветер"};
        return SentenceTaskFactory.fill(session.taskPrompt(), String.join(" ", java.util.Arrays.copyOf(words, n)));
    }

    private static String fullPvp(PvpMatchSession match) {
        int n = match.sentenceTask().orElseThrow().blankCount();
        String[] words = {"кот", "дом", "лес", "ночь", "река", "гора", "ветер"};
        return SentenceTaskFactory.fill(match.taskPrompt(), String.join(" ", java.util.Arrays.copyOf(words, n)));
    }

    /** Ticks the server round machine once per tick until the battle completes (or the tick budget ends). */
    private static long runToEnd(BattleSession session, long from) {
        long now = from;
        for (int i = 0; i < 20_000 && !session.allParticipantsCompleted(); i++) session.advanceRound(++now);
        return now;
    }

    /** Ticks until the current round has been archived (ROUND_COMPLETED / ALL_ROUNDS_COMPLETED). */
    private static BattleSession.RoundEvent drive(BattleSession session, long from) {
        long now = from;
        for (int i = 0; i < 5_000; i++) {
            BattleSession.RoundEvent event = session.advanceRound(++now);
            if (event == BattleSession.RoundEvent.ROUND_COMPLETED
                    || event == BattleSession.RoundEvent.ALL_ROUNDS_COMPLETED) return event;
        }
        return BattleSession.RoundEvent.NONE;
    }
}
