package net.minecraftforge.registries;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;

public final class ForgeRegistries {
    public static final Registry<EntityType<?>> ENTITY_TYPES = new Registry<>();
    public static class Registry<T> {
        public ResourceLocation getKey(T value) {
            return value instanceof EntityType<?> e ? new ResourceLocation(e.id) : null;
        }
    }
}
