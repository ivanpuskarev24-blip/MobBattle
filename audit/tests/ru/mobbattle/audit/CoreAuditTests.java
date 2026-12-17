package ru.mobbattle.audit;

import org.junit.jupiter.api.Test;
import ru.mobbattle.ai.AiJudge;
import ru.mobbattle.battle.*;
import ru.mobbattle.dialogue.AgeRapLibrary;
import ru.mobbattle.dialogue.MobDialogueLibrary;
import ru.mobbattle.dialogue.OfflineBattleJudge;
import ru.mobbattle.game.mode.*;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Independent audit tests for the pure-Java core of MobBattle. Each test asserts the behaviour the
 * code, its docs or its own validators promise. A FAIL here is therefore a reproduced defect.
 */
class CoreAuditTests {
    private static final String[] UNKNOWN_MOBS = {
            "examplemod:some_beast", "alexsmobs:grizzly_bear", "mod:xx", "minecraft:not_in_library", "weirdmob"};

    // ------------------------------------------------------------------ H6: hyphenated words in rap
    @Test
    void rap_validatorAcceptsHyphenatedWordAsOneSlot_judgeMustAgree() {
        RapStructure s = RapStructureFactory.forDifficulty(Difficulty.LEVEL_1, "сила"); // 2 lines, 4 slots
        String answer = "по-моему пчела летит мимо";
        Optional<String> normalized = RapAnswerValidator.normalize(answer, s);
        assertTrue(normalized.isPresent(), "precondition: server validator accepts 4 whitespace-separated words");
        OfflineBattleJudge.RapScoreBreakdown b = OfflineBattleJudge.analyzeRap(normalized.get(), "", s);
        System.out.println("EVIDENCE rap-hyphen: usedSlots=" + b.usedSlots() + " required=" + b.requiredSlots()
                + " slotCountValid=" + b.slotCountValid() + " score=" + b.score());
        assertTrue(b.slotCountValid(),
                "judge counted " + b.usedSlots() + " tokens for " + b.requiredSlots() + " slots");
    }

    @Test
    void rap_controlSameAnswerWithoutHyphenIsValid() {
        RapStructure s = RapStructureFactory.forDifficulty(Difficulty.LEVEL_1, "сила");
        String answer = "помоему пчела летит мимо";
        OfflineBattleJudge.RapScoreBreakdown b = OfflineBattleJudge.analyzeRap(
                RapAnswerValidator.normalize(answer, s).orElseThrow(), "", s);
        assertTrue(b.slotCountValid());
    }

    @Test
    void rap_evaluateRapEndToEnd_hyphenatedAnswerIsNotCappedAt20() {
        RapStructure s = RapStructureFactory.forDifficulty(Difficulty.LEVEL_2, "сила"); // 3 lines, 5 slots
        // A well-formed 5-slot answer; one slot is a very common Russian hyphenated word.
        String hyphen = RapAnswerValidator.normalize("кто-то видит мрак и тишина", s).orElseThrow();
        String plain = RapAnswerValidator.normalize("ктото видит мрак и тишина", s).orElseThrow();
        AiJudge.RapEvaluation withHyphen = OfflineBattleJudge.evaluateRap(hyphen, "", s);
        AiJudge.RapEvaluation withoutHyphen = OfflineBattleJudge.evaluateRap(plain, "", s);
        System.out.println("EVIDENCE rap-e2e: hyphen score=" + withHyphen.coldness() + " errors=" + withHyphen.errors());
        System.out.println("EVIDENCE rap-e2e: plain  score=" + withoutHyphen.coldness());
        assertFalse(withHyphen.errors().startsWith("Число слов не совпало"),
                "a valid 5-slot answer was reported as a slot-count mismatch: " + withHyphen.errors());
    }

    // ------------------------------------------------------------------ H6b: hyphenated word in sentence mode
    @Test
    void sentence_hyphenatedInsertKeepsTemplateRecognised() {
        SentenceTask task = new SentenceTask("_____ ели _____ в лесу.", List.of(), 2);
        String filled = SentenceTaskFactory.fill(task.template(), "кто-то хлеб");
        assertNotNull(filled, "precondition: the server accepts 2 whitespace-separated words for 2 blanks");
        SentenceEvaluation ev = OfflineBattleJudge.evaluateSentence(task, filled);
        System.out.println("EVIDENCE sentence-hyphen: filled=" + filled + " meaningPreserved=" + ev.meaningPreserved()
                + " verdict=" + ev.verdict() + " serverScore=" + ev.serverScore());
        assertTrue(ev.meaningPreserved(), "template anchors were mis-aligned by the hyphenated insert");
    }

    @Test
    void sentence_controlPlainInsertIsRecognised() {
        SentenceTask task = new SentenceTask("_____ ели _____ в лесу.", List.of(), 2);
        SentenceEvaluation ev = OfflineBattleJudge.evaluateSentence(task, SentenceTaskFactory.fill(task.template(), "ктото хлеб"));
        assertTrue(ev.meaningPreserved());
    }

    // ------------------------------------------------------------------ H3: session without accepted participants
    @Test
    void coop_hostLeavesWhileLateJoinerAwaitsConsent_sessionDoesNotStayActiveForever() {
        BattleCoordinator coordinator = new BattleCoordinator(new BattleSessionRegistry());
        UUID hostId = UUID.randomUUID(), joinerId = UUID.randomUUID();
        BattleParticipant host = new BattleParticipant(hostId, AgeCategory.AGE_16, true, true);
        BattleSession session = coordinator.create(UUID.randomUUID(), "minecraft:zombie",
                host, BattleMode.SPEED_TYPING, AgeCategory.AGE_16, Difficulty.LEVEL_1).orElseThrow();
        assertTrue(coordinator.start(session.id(), 1_000L));
        BattleCoordinator.LateJoinResult r = coordinator.joinDuringOpening(hostId,
                new BattleParticipant(joinerId, AgeCategory.AGE_6, false, true), 1_010L);
        assertEquals(BattleCoordinator.LateJoinResult.CONSENT_REQUIRED, r);

        assertTrue(coordinator.leave(session.id(), hostId));      // host disconnects / leaves; joiner has not answered yet
        long afterDeadline = 1_000L + session.durationTicks() + 5_000L;
        session.expireUnanswered(afterDeadline);

        boolean stuck = session.state() == BattleSession.State.ACTIVE
                && !session.allParticipantsCompleted()
                && coordinator.byPlayer(joinerId).isPresent();
        System.out.println("EVIDENCE stuck-session: state=" + session.state() + " completed=" + session.allParticipantsCompleted()
                + " joinerStillBusy=" + coordinator.byPlayer(joinerId).isPresent()
                + " acceptedParticipants=" + session.participants().stream().filter(BattleParticipant::acceptedHostCategory).count());
        assertFalse(stuck, "session is ACTIVE, can never complete and keeps the pending joiner busy long after its deadline");
    }

    // ------------------------------------------------------------------ H4: verse for non-library mobs must fit session limits
    @Test
    void rapVerseForNonLibraryMobsIsAcceptedBySession_allAgesAllLevels() {
        List<String> rejected = new ArrayList<>();
        int total = 0;
        for (String mob : UNKNOWN_MOBS) {
            for (AgeCategory age : AgeCategory.values()) {
                for (Difficulty d : Difficulty.values()) {
                    BattleSession session = new BattleSession(UUID.randomUUID(), mob, BattleMode.RAP_BATTLE, age, d);
                    for (int draw = 0; draw < 30; draw++) {
                        String verse = MobDialogueLibrary.rapVerse(mob, d, session.rapStructure(), age);
                        total++;
                        if (!session.setMobRapText(verse)) {
                            String why = describe(verse, session.rapStructure().lineCount());
                            rejected.add(mob + "/" + age + "/" + d + ": " + why);
                        }
                    }
                }
            }
        }
        System.out.println("EVIDENCE modded-verse: checked=" + total + " rejected=" + rejected.size());
        rejected.stream().distinct().limit(8).forEach(x -> System.out.println("   rejected> " + x));
        assertTrue(rejected.isEmpty(), rejected.size() + " of " + total + " generated verses are rejected by BattleSession.setMobRapText");
    }

    @Test
    void rapVerseForVanillaLibraryMobsIsAcceptedBySession_control() {
        int total = 0, bad = 0;
        for (String mob : List.of("minecraft:zombie", "minecraft:creeper", "minecraft:villager", "minecraft:wither", "minecraft:cow")) {
            for (AgeCategory age : AgeCategory.values()) {
                for (Difficulty d : Difficulty.values()) {
                    BattleSession session = new BattleSession(UUID.randomUUID(), mob, BattleMode.RAP_BATTLE, age, d);
                    for (int draw = 0; draw < 20; draw++) {
                        total++;
                        if (!session.setMobRapText(MobDialogueLibrary.rapVerse(mob, d, session.rapStructure(), age))) bad++;
                    }
                }
            }
        }
        assertEquals(0, bad, bad + "/" + total);
    }

    // ------------------------------------------------------------------ HUD feedback length for local judges
    @Test
    void localJudgeHudFeedbackFitsPacketLimit240() {
        int max = 0;
        for (Difficulty d : Difficulty.values()) {
            SentenceTask task = SentenceTaskFactory.create(d);
            String[] fills = {"кот пёс лес дом ночь море гора река звезда ветер город ветка"};
            String[] words = fills[0].split(" ");
            String answer = String.join(" ", Arrays.copyOf(words, task.blankCount()));
            SentenceEvaluation ev = OfflineBattleJudge.evaluateSentence(task, SentenceTaskFactory.fill(task.template(), answer));
            max = Math.max(max, (ev.verdict() + " · " + ev.feedback()).length());
            RapStructure rs = RapStructureFactory.forDifficulty(d, "сила");
            String rapAnswer = String.join(" ", Arrays.copyOf("слово ветер сила мило кошка окошко дорога тревога".split(" "), rs.rhythmSlots()));
            AiJudge.RapEvaluation re = OfflineBattleJudge.evaluateRap(rapAnswer, "ритм сила слово", rs);
            max = Math.max(max, (re.verdict() + " · " + re.strengths()).length());
        }
        System.out.println("EVIDENCE local-feedback-length: max=" + max);
        assertTrue(max <= 240, "local judge feedback length " + max);
    }

    // ------------------------------------------------------------------ typing: server-side plausibility of speed
    @Test
    void typingInstantPasteGetsMaxScoreEvenWithoutAnyHumanTime_designObservation() {
        BattleCoordinator coordinator = new BattleCoordinator(new BattleSessionRegistry());
        UUID hostId = UUID.randomUUID();
        BattleSession s = coordinator.create(UUID.randomUUID(), "minecraft:zombie",
                new BattleParticipant(hostId, AgeCategory.AGE_12, true, true), BattleMode.SPEED_TYPING,
                AgeCategory.AGE_12, Difficulty.LEVEL_5).orElseThrow();
        coordinator.start(s.id(), 100L);
        long turn = 100L;
        while (s.roundPhase() == ru.mobbattle.battle.BattleRounds.Phase.MOB_TURN) s.advanceRound(++turn);
        assertTrue(coordinator.submitAnswer(s.id(), hostId, s.taskPrompt(), turn + 1L)); // 1 tick (50 ms) after the player's turn opens
        int score = s.typingColdness(hostId).orElse(-1);
        long ms = s.typingMetrics(hostId).orElseThrow().elapsedMillis();
        System.out.println("EVIDENCE typing-paste: score=" + score + " elapsedMillis=" + ms + " chars=" + s.taskPrompt().length());
        // This documents behaviour (no plausibility ceiling on speed). It is reported as an observation, not a defect.
        assertTrue(score == 100);
    }

    private static String describe(String verse, int expectedLines) {
        String[] lines = verse.split("\n", -1);
        int maxLine = Arrays.stream(lines).mapToInt(String::length).max().orElse(0);
        return "len=" + verse.length() + " lines=" + lines.length + "/" + expectedLines + " maxLine=" + maxLine;
    }
}
