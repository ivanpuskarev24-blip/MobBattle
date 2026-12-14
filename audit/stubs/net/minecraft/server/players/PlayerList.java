package net.minecraft.server.players;

import java.util.*;
import net.minecraft.server.level.ServerPlayer;

public class PlayerList {
    private final Map<UUID, ServerPlayer> online = new LinkedHashMap<>();
    public void add(ServerPlayer p) { online.put(p.getUUID(), p); }
    public void remove(UUID id) { online.remove(id); }
    public ServerPlayer getPlayer(UUID id) { return online.get(id); }
    public List<ServerPlayer> getPlayers() { return new ArrayList<>(online.values()); }
}
