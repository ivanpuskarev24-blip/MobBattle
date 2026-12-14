package ru.mobbattle.dialogue;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class OfflineBattleJudgeTokenizationTest {
    @Test
    void keepsHyphenatedRussianCompoundsAsSingleWords() {
        assertEquals(List.of("по-моему", "кто-то", "из-за", "слово"),
                OfflineBattleJudge.tokens("по-моему кто-то из-за слово"));
    }
}
