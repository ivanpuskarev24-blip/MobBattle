package ru.mobbattle.network;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BattleHudNetworkSyncTest {
    @Test
    void combinedHudFeedbackNeverExceedsPacketCharacterLimit() {
        String feedback = BattleHudNetworkSync.boundedHudText("Вердикт · " + "а".repeat(300), 240);
        assertEquals(240, feedback.length());
    }

    @Test
    void truncationDoesNotLeaveAnUnpairedHighSurrogate() {
        String feedback = BattleHudNetworkSync.boundedHudText("a".repeat(239) + "😀", 240);
        assertEquals(239, feedback.length());
        assertTrue(feedback.isEmpty() || !Character.isHighSurrogate(feedback.charAt(feedback.length() - 1)));
    }
}
