package ru.mobbattle.network;

import org.junit.jupiter.api.Test;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class NicknameRegistryTest {
    @Test void nicknameIsReservedCaseInsensitivelyEvenWhenOwnerIsOffline() {
        NicknameRegistry registry = new NicknameRegistry();
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();
        assertTrue(registry.claim(first, "Neo"));
        assertFalse(registry.claim(second, "neo"));
        assertEquals("Neo", registry.get(first));
    }

    @Test void samePlayerCanReclaimNameAndChangeOwnNickname() {
        NicknameRegistry registry = new NicknameRegistry();
        UUID player = UUID.randomUUID();
        assertTrue(registry.claim(player, "Neo"));
        assertTrue(registry.claim(player, "Nova"));
        assertTrue(registry.claim(UUID.randomUUID(), "Neo"));
    }

    @Test void legacyImportDoesNotStealAnotherPlayersReservation() {
        NicknameRegistry registry = new NicknameRegistry();
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();
        assertTrue(registry.claim(first, "Neo"));
        assertFalse(registry.importLegacy(second, "NEO"));
    }

    @Test void malformedNamesAreRejected() {
        NicknameRegistry registry = new NicknameRegistry();
        assertFalse(registry.claim(UUID.randomUUID(), "tooLong"));
        assertFalse(registry.claim(UUID.randomUUID(), "bad name"));
    }
}
