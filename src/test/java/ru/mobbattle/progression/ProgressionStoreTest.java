package ru.mobbattle.progression;

import org.junit.jupiter.api.Test;
import ru.mobbattle.battle.BattleMode;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ProgressionStoreTest {
    @Test
    void restoredCountersAreBoundedAndIndependent() {
        ProgressionStore store = new ProgressionStore(4);
        UUID player = UUID.randomUUID();
        store.restoreWinCount(player, "minecraft:zombie", 99);
        store.restoreModeMobDefeats(player, BattleMode.RAP_BATTLE, 12);
        store.restorePvpWins(player, 17);

        assertEquals(4, store.getWins(player, "minecraft:zombie"));
        assertEquals(12, store.getModeMobDefeats(player, BattleMode.RAP_BATTLE));
        assertEquals(17, store.getPvpWins(player));
        assertEquals(0, store.getModeMobDefeats(player, BattleMode.SPEED_TYPING));
        assertTrue(store.isMastered(player, "minecraft:zombie"));

        store.restoreWinCount(player, "minecraft:zombie", -5);
        store.restoreModeMobDefeats(player, BattleMode.RAP_BATTLE, Integer.MAX_VALUE);
        store.restorePvpWins(player, Integer.MAX_VALUE);
        assertEquals(0, store.getWins(player, "minecraft:zombie"));
        assertEquals(1_000_000, store.getModeMobDefeats(player, BattleMode.RAP_BATTLE));
        assertEquals(1_000_000, store.getPvpWins(player));
    }

    @Test
    void groupWinAdvancesOnlyEligibleWinningParticipants() {
        ProgressionStore store = new ProgressionStore(3);
        UUID noviceWinner = UUID.randomUUID();
        UUID advancedWinner = UUID.randomUUID();
        UUID loser = UUID.randomUUID();
        store.recordWin(advancedWinner, "minecraft:zombie", 0);

        var advanced = store.recordGroupWin(
                List.of(noviceWinner, advancedWinner, loser),
                List.of(noviceWinner, advancedWinner), "minecraft:zombie");

        assertEquals(java.util.Set.of(noviceWinner), advanced);
        assertEquals(1, store.getWins(noviceWinner, "minecraft:zombie"));
        assertEquals(1, store.getWins(advancedWinner, "minecraft:zombie"));
        assertEquals(0, store.getWins(loser, "minecraft:zombie"));
    }

    @Test
    void snapshotsAreImmutableCopies() {
        ProgressionStore store = new ProgressionStore();
        UUID player = UUID.randomUUID();
        store.recordModeMobDefeat(player, BattleMode.SPEED_TYPING);
        var snapshot = store.snapshotModeMobDefeats(player);

        assertThrows(UnsupportedOperationException.class,
                () -> snapshot.put(BattleMode.RAP_BATTLE, 5));
        store.recordModeMobDefeat(player, BattleMode.SPEED_TYPING);
        assertEquals(1, snapshot.get(BattleMode.SPEED_TYPING));
        assertEquals(2, store.getModeMobDefeats(player, BattleMode.SPEED_TYPING));
    }
}
