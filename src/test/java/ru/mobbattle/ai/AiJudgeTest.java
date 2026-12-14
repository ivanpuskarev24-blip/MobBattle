package ru.mobbattle.ai;

import org.junit.jupiter.api.Test;
import ru.mobbattle.game.mode.SentenceEvaluation;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AiJudgeTest {
    @Test
    void oneWordVerdictsUseCorrectAgreementForEveryKnownLabel() {
        Map<String, String> expected = Map.of(
                "Рифмы", "Рифмы звучат мощно",
                "Слова", "Слова звучат мощно",
                "Ритм", "Ритм звучит мощно",
                "Фраза", "Фраза звучит мощно",
                "Стих", "Стих звучит мощно",
                "Строки", "Строки звучат мощно"
        );

        expected.forEach((input, verdict) -> {
            String actual = AiJudge.exactlyThreeWords(input);
            assertEquals(verdict, actual, "Incorrect grammatical agreement for: " + input);
            assertEquals(3, actual.split("\\s+").length,
                    "Verdict must contain exactly three words for: " + input);
        });
    }

    @Test
    void unknownOneWordVerdictsUseNeutralWordingAndAllPathsKeepThreeWords() {
        assertEquals("Это звучит мощно", AiJudge.exactlyThreeWords("Неизвестно"));
        assertEquals("Это звучит мощно", AiJudge.exactlyThreeWords("неизвестно"));
        assertEquals("Рифмы звучат мощно", AiJudge.exactlyThreeWords("рифмы"));
        assertEquals("Оценка без вердикта", AiJudge.exactlyThreeWords(null));
        assertEquals("Рифмы звучат отлично", AiJudge.exactlyThreeWords("Рифмы звучат"));
        assertEquals("Это слишком длинный", AiJudge.exactlyThreeWords("Это слишком длинный вердикт"));

        SentenceEvaluation sentence = new SentenceEvaluation(
                true, true, true, true, 75, "Строки", "Проверка текста");
        assertEquals("Строки звучат мощно", sentence.verdict());

        AiJudge.RapEvaluation rap = new AiJudge.RapEvaluation(75, "Рифмы", "", "");
        assertEquals("Рифмы звучат мощно", rap.verdict());
    }
}
