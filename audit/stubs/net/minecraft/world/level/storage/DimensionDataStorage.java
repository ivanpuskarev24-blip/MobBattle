package net.minecraft.world.level.storage;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.saveddata.SavedData;
import java.util.*;
import java.util.function.*;

public class DimensionDataStorage {
    private final Map<String, SavedData> cache = new HashMap<>();
    @SuppressWarnings("unchecked")
    public <T extends SavedData> T computeIfAbsent(Function<CompoundTag, T> load, Supplier<T> create, String name) {
        return (T) cache.computeIfAbsent(name, n -> create.get());
    }
}
