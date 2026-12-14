package ru.mobbattle.network;

import net.minecraft.server.level.ServerPlayer;
import ru.mobbattle.battle.BattleCoordinator;
import ru.mobbattle.battle.BattleServerRuntime;
import ru.mobbattle.battle.BattleSession;

import java.util.UUID;

/** Server-side authorization helpers. Client-provided UUIDs are only selectors, never identities. */
public final class BattleSessionAuthorization {
    private BattleSessionAuthorization() {}

    /** Returns a session only when it is currently owned by the authenticated network sender. */
    public static BattleSession ownedSession(ServerPlayer sender, UUID requestedSessionId) {
        if (sender == null || requestedSessionId == null || sender.getServer() == null) return null;
        BattleCoordinator coordinator = BattleServerRuntime.coordinator(sender.getServer());
        BattleSession session = coordinator.byPlayer(sender.getUUID()).orElse(null);
        return session != null && session.id().equals(requestedSessionId) ? session : null;
    }
}
