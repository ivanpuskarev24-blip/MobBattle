package net.minecraft.world.entity;

import java.util.UUID;

public class Mob extends Entity {
    private final EntityType<?> type;
    public Mob(EntityType<?> type) { super(UUID.randomUUID()); this.type = type; }
    public Mob(UUID id, EntityType<?> type) { super(id); this.type = type; }
    public EntityType<?> getType() { return type; }
}
