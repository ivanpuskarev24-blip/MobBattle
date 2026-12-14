package ru.mobbattle.battle;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityTeleportEvent;
import net.minecraftforge.event.entity.EntityTravelToDimensionEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * Enforces battle movement restrictions on the authoritative server.
 * Survival/adventure players are pinned in place; creative and spectator players are exempt.
 */
public final class BattleMovementLockEvents {
    private static final Map<MinecraftServer, Map<UUID, Anchor>> ANCHORS = new WeakHashMap<>();

    private record Anchor(net.minecraft.server.level.ServerLevel level, double x, double y, double z) {
        static Anchor at(ServerPlayer player) {
            return new Anchor(player.serverLevel(), player.getX(), player.getY(), player.getZ());
        }
    }

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        MinecraftServer server = player.getServer();
        if (server == null) return;

        UUID playerId = player.getUUID();
        if (!isActiveParticipant(server, playerId)
                || !BattleMovementLockPolicy.shouldLock(
                        isActiveMobParticipant(server, playerId),
                        isActivePvpParticipant(server, playerId),
                        player.isCreative(), player.isSpectator())) {
            release(server, playerId);
            return;
        }

        Map<UUID, Anchor> anchors = anchors(server);
        Anchor anchor = anchors.get(playerId);
        if (anchor == null || anchor.level() != player.serverLevel()) {
            if (player.isPassenger()) player.stopRiding();
            anchors.put(playerId, Anchor.at(player));
            anchor = anchors.get(playerId);
        }

        double dx = player.getX() - anchor.x();
        double dy = player.getY() - anchor.y();
        double dz = player.getZ() - anchor.z();

        // A server teleport is an intentional relocation, not player movement.
        // Forge teleport events normally update the anchor before this tick; this
        // fallback also covers server-side teleports which bypass that event.
        if (BattleMovementLockPolicy.isExternalTeleport(dx, dy, dz)) {
            anchors.put(playerId, Anchor.at(player));
        } else if (BattleMovementLockPolicy.needsPositionCorrection(dx, dy, dz)) {
            player.connection.teleport(anchor.x(), anchor.y(), anchor.z(),
                    player.getYRot(), player.getXRot());
        }

        player.setDeltaMovement(Vec3.ZERO);
        player.fallDistance = 0.0F;
        player.setSprinting(false);
    }

    @SubscribeEvent
    public void onEntityTeleport(EntityTeleportEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.getServer() == null) return;
        MinecraftServer server = player.getServer();
        UUID playerId = player.getUUID();
        if (!isActiveParticipant(server, playerId)
                || !BattleMovementLockPolicy.shouldLock(
                        isActiveMobParticipant(server, playerId),
                        isActivePvpParticipant(server, playerId),
                        player.isCreative(), player.isSpectator())) return;

        Anchor anchor = anchors(server).get(playerId);
        if (anchor == null || anchor.level() != player.serverLevel()) {
            anchor = Anchor.at(player);
            anchors(server).put(playerId, anchor);
        }

        // Server commands remain authoritative teleports. Ender pearls and chorus fruit
        // are player-initiated movement, so redirect them back to the battle anchor.
        if (event instanceof EntityTeleportEvent.TeleportCommand
                || event instanceof EntityTeleportEvent.SpreadPlayersCommand) {
            anchors(server).put(playerId, new Anchor(player.serverLevel(),
                    event.getTargetX(), event.getTargetY(), event.getTargetZ()));
        } else {
            event.setTargetX(anchor.x());
            event.setTargetY(anchor.y());
            event.setTargetZ(anchor.z());
        }
    }

    /** Nether/end portal travel is player movement; command teleports use EntityTeleportEvent instead. */
    @SubscribeEvent
    public void onTravelToDimension(EntityTravelToDimensionEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.getServer() == null) return;
        UUID playerId = player.getUUID();
        MinecraftServer server = player.getServer();
        if (isActiveParticipant(server, playerId)
                && BattleMovementLockPolicy.shouldLock(
                        isActiveMobParticipant(server, playerId),
                        isActivePvpParticipant(server, playerId),
                        player.isCreative(), player.isSpectator())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.getServer() == null) return;
        MinecraftServer server = player.getServer();
        UUID playerId = player.getUUID();
        if (isActiveParticipant(server, playerId)
                && BattleMovementLockPolicy.shouldLock(
                        isActiveMobParticipant(server, playerId),
                        isActivePvpParticipant(server, playerId),
                        player.isCreative(), player.isSpectator())) {
            anchors(server).put(playerId, Anchor.at(player));
        } else {
            release(server, playerId);
        }
    }

    @SubscribeEvent
    public void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && player.getServer() != null) {
            release(player.getServer(), player.getUUID());
        }
    }

    @SubscribeEvent
    public void onServerStopped(ServerStoppedEvent event) {
        clearServer(event.getServer());
    }

    /** Call after a mod performs a same-dimension server teleport during a battle. */
    public static void refreshAfterServerTeleport(ServerPlayer player) {
        if (player == null || player.getServer() == null) return;
        MinecraftServer server = player.getServer();
        UUID playerId = player.getUUID();
        if (isActiveParticipant(server, playerId)
                && BattleMovementLockPolicy.shouldLock(
                        isActiveMobParticipant(server, playerId),
                        isActivePvpParticipant(server, playerId),
                        player.isCreative(), player.isSpectator())) {
            anchors(server).put(playerId, Anchor.at(player));
        }
    }

    private static boolean isActiveParticipant(MinecraftServer server, UUID playerId) {
        return isActiveMobParticipant(server, playerId) || isActivePvpParticipant(server, playerId);
    }

    private static boolean isActiveMobParticipant(MinecraftServer server, UUID playerId) {
        return BattleServerRuntime.coordinator(server).activeBattleByPlayer(playerId).isPresent();
    }

    private static boolean isActivePvpParticipant(MinecraftServer server, UUID playerId) {
        PvpMatchSession match = BattleServerRuntime.pvpMatches(server).matchForPlayer(playerId).orElse(null);
        return match != null && match.state() == PvpMatchSession.State.ACTIVE && match.contains(playerId);
    }

    private static synchronized Map<UUID, Anchor> anchors(MinecraftServer server) {
        return ANCHORS.computeIfAbsent(server, ignored -> new HashMap<>());
    }

    private static void release(MinecraftServer server, UUID playerId) {
        synchronized (BattleMovementLockEvents.class) {
            Map<UUID, Anchor> serverAnchors = ANCHORS.get(server);
            if (serverAnchors != null) {
                serverAnchors.remove(playerId);
                if (serverAnchors.isEmpty()) ANCHORS.remove(server);
            }
        }
    }

    static synchronized void clearServer(MinecraftServer server) {
        ANCHORS.remove(server);
    }
}
