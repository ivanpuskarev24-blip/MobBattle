package net.minecraft.world.entity;

import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;

public class Entity {
    protected final UUID uuid;
    protected boolean alive = true;
    protected final CompoundTag persistentData = new CompoundTag();
    protected MinecraftServer server;
    public Entity(UUID uuid) { this.uuid = uuid; }
    public UUID getUUID() { return uuid; }
    public boolean isAlive() { return alive; }
    public void setAlive(boolean a) { alive = a; }
    public CompoundTag getPersistentData() { return persistentData; }
    public MinecraftServer getServer() { return server; }
}
