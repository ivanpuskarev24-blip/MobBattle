package ru.mobbattle;

import org.junit.jupiter.api.Test;
import ru.mobbattle.battle.*;
import ru.mobbattle.dialogue.AnswerQuality;
import ru.mobbattle.dialogue.OfflineBattleJudge;
import ru.mobbattle.game.mode.SentenceTask;
import ru.mobbattle.game.mode.SentenceTaskFactory;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/** Server round model, full-sentence input and the anti-nonsense gate (pure logic, no Minecraft classes). */
class FourRoundsTest {
    @Test
    void roundMachineWalksFourExchangesAndFinishes() {
        BattleRounds r = new BattleRounds();
        r.begin(0L);
        assertEquals(BattleRounds.Phase.MOB_TURN, r.phase());
        for (int round = 1; round <= 4; round++) {
            assertEquals(round, r.round());
            assertFalse(r.openPlayerTurnIfDue(10L, 60L));
            assertTrue(r.openPlayerTurnIfDue(1_000L * round, 60L));
            assertTrue(r.isPlayerTurn());
            assertTrue(r.beginEvaluation(1_000L * round));
            BattleRounds.Phase next = r.completeEvaluation(1_000L * round);
            assertEquals(round < 4 ? BattleRounds.Phase.ROUND_BREAK : BattleRounds.Phase.FINISHED, next);
            if (round < 4) {
                assertFalse(r.startNextRoundIfDue(1_000L * round + 10L, 60L));
                assertTrue(r.startNextRoundIfDue(1_000L * round + 60L, 60L));
            }
        }
        assertTrue(r.isFinished());
    }

    @Test
    void coopBattleNeedsAllFourRoundsAndDoesNotFinishAfterFirstSubmission() {
        BattleSession session = new BattleSession(UUID.randomUUID(), "minecraft:zombie",
                BattleMode.SENTENCE_COMPLETION, AgeCategory.AGE_12, Difficulty.LEVEL_1);
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        session.addHost(new BattleParticipant(a, AgeCategory.AGE_12, true, true));
        session.addParticipant(new BattleParticipant(b, AgeCategory.AGE_12, true, true));
        session.setMobTurnTicks(40);
        session.setRoundBreakTicks(20);
        session.start(100L);
        assertEquals(BattleRounds.Phase.MOB_TURN, session.roundPhase());
        assertFalse(session.submitAnswer(a, "кот дом", 110L), "no answers during the mob's turn");
        long now = 100L;
        java.util.Set<String> prompts = new java.util.HashSet<>();
        for (int round = 1; round <= 4; round++) {
            assertEquals(round, session.currentRound());
            while (session.roundPhase() == BattleRounds.Phase.MOB_TURN) session.advanceRound(++now);
            assertEquals(BattleRounds.Phase.PLAYER_TURN, session.roundPhase());
            assertTrue(prompts.add(session.taskPrompt()));
            int blanks = session.sentenceTask().orElseThrow().blankCount();
            String[] words = {"кот", "дом", "лес", "ночь", "река", "гора", "ветер"};
            String text = SentenceTaskFactory.fill(session.taskPrompt(), String.join(" ", java.util.Arrays.copyOf(words, blanks)));
            assertTrue(session.submitAnswer(a, text, now));
            assertFalse(session.allParticipantsCompleted());
            assertTrue(session.submitAnswer(b, text, now));
            for (UUID p : List.of(a, b)) {
                assertTrue(session.beginSentenceEvaluation(p));
                assertTrue(session.completeSentenceEvaluation(p,
                        new ru.mobbattle.game.mode.SentenceEvaluation(true, true, true, true, 70, "ok", "ok")));
            }
            if (round < 4) {
                assertFalse(session.allParticipantsCompleted());
                while (session.currentRound() == round) session.advanceRound(++now);
            }
        }
        while (!session.allParticipantsCompleted()) session.advanceRound(++now);
        assertEquals(BattleRounds.Phase.FINISHED, session.roundPhase());
        assertEquals(4, session.archivedRoundScores().size());
    }

    @Test
    void sentenceModeAcceptsWholeSentenceAndChecksTheSkeleton() {
        String template = "Зомби медленно _____ к нашему дому и громко _____.";
        assertEquals("Зомби медленно шёл к нашему дому и громко рычал.",
                SentenceTaskFactory.parseFullSentence(template, "Зомби медленно шёл к нашему дому и громко рычал."));
        // punctuation and case are not a reason to reject
        assertNotNull(SentenceTaskFactory.parseFullSentence(template, "зомби медленно шёл к нашему дому и громко рычал"));
        // changed or removed fixed part
        assertNull(SentenceTaskFactory.parseFullSentence(template, "Скелет медленно шёл к нашему дому и громко рычал."));
        assertNull(SentenceTaskFactory.parseFullSentence(template, "Зомби медленно шёл к дому и громко рычал."));
        // an extra word / a blank left empty
        assertNull(SentenceTaskFactory.parseFullSentence(template, "Зомби медленно шёл быстро к нашему дому и громко рычал."));
        assertNull(SentenceTaskFactory.parseFullSentence(template, "Зомби медленно _____ к нашему дому и громко рычал."));
        assertNull(SentenceTaskFactory.parseFullSentence(template, "кот дом"));
    }

    @Test
    void ordinaryRussianWordsPassAndRandomCharactersAreRejected() {
        for (String w : "кот пёс лес дом ночь море гора река звезда ветер город ветка взгляд сфинкс здравствуйте страшный подъезд мышь".split(" "))
            assertTrue(AnswerQuality.looksLikeWord(w), w);
        for (String w : "asdf йцукен ффффф ждлорп ывапр лплпплпл ккккк фыва ячсм qwerty ьььь вфцвфцвфц ппппрр 12345 abc".split(" "))
            assertFalse(AnswerQuality.looksLikeWord(w), w);
    }

    @Test
    void randomCharactersInBlanksCannotEarnAGoodScore() {
        SentenceTask task = SentenceTaskFactory.create(Difficulty.LEVEL_2);
        String bad = SentenceTaskFactory.fill(task.template(),
                String.join(" ", java.util.Collections.nCopies(task.blankCount(), "ждлорп")));
        var evaluation = OfflineBattleJudge.evaluateSentence(task, bad, "minecraft:zombie", Difficulty.LEVEL_2);
        assertTrue(evaluation.coldness() <= 10, "nonsense must score at most 10, was " + evaluation.coldness());
        assertEquals("Слова не осмысленны", evaluation.verdict());
    }

    @Test
    void rapBattleIsUnavailableWithoutRealVoiceInput() {
        assertFalse(VoiceGateway.isAvailable());
    }
}
