package ru.mobbattle.battle;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BattleMovementLockPolicyTest {
    @Test
    void onlyActiveNonCreativeNonSpectatorParticipantsAreLocked() {
        assertTrue(BattleMovementLockPolicy.shouldLock(true, false, false, false));
        assertTrue(BattleMovementLockPolicy.shouldLock(false, true, false, false));
        assertTrue(BattleMovementLockPolicy.shouldLock(true, true, false, false));
        assertFalse(BattleMovementLockPolicy.shouldLock(false, false, false, false));
        assertFalse(BattleMovementLockPolicy.shouldLock(true, false, true, false));
        assertFalse(BattleMovementLockPolicy.shouldLock(true, false, false, true));
    }

    @Test
    void tinyFloatingPointNoiseDoesNotTriggerPositionCorrection() {
        assertFalse(BattleMovementLockPolicy.needsPositionCorrection(0.001, 0, 0));
        assertFalse(BattleMovementLockPolicy.needsPositionCorrection(0, 0, 0));
        assertTrue(BattleMovementLockPolicy.needsPositionCorrection(0.1, 0, 0));
    }

    @Test
    void ordinaryMovementIsCorrectedButLargeServerTeleportIsAccepted() {
        assertTrue(BattleMovementLockPolicy.needsPositionCorrection(1.0, 0, 0));
        assertFalse(BattleMovementLockPolicy.isExternalTeleport(1.0, 0, 0));
        assertTrue(BattleMovementLockPolicy.isExternalTeleport(3.0, 0, 0));
        assertFalse(BattleMovementLockPolicy.needsPositionCorrection(3.0, 0, 0));
    }

    @Test
    void diagonalMovementUsesThreeDimensionalDistance() {
        assertTrue(BattleMovementLockPolicy.needsPositionCorrection(1.0, 1.0, 1.0));
        assertTrue(BattleMovementLockPolicy.isExternalTeleport(2.0, 2.0, 2.0));
    }
}
