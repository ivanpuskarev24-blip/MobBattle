package net.minecraft.server.level;

import java.util.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.storage.DimensionDataStorage;

public class ServerLevel {
    private final MinecraftServer server;
    private final DimensionDataStorage storage = new DimensionDataStorage();
    private final Map<UUID, Entity> entities = new HashMap<>();
    private long gameTime;
    public ServerLevel(MinecraftServer server) { this.server = server; }
    public MinecraftServer getServer() { return server; }
    public DimensionDataStorage getDataStorage() { return storage; }
    public long getGameTime() { return gameTime; }
    public void setGameTime(long t) { gameTime = t; }
    public Entity getEntity(UUID id) { return entities.get(id); }
    public void addEntity(Entity e) { entities.put(e.getUUID(), e); }
}
