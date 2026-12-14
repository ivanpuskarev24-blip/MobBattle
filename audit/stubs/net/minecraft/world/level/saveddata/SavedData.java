package net.minecraft.world.level.saveddata;

import net.minecraft.nbt.CompoundTag;

public abstract class SavedData {
    private boolean dirty;
    public void setDirty() { dirty = true; }
    public void setDirty(boolean d) { dirty = d; }
    public boolean isDirty() { return dirty; }
    public abstract CompoundTag save(CompoundTag tag);
}
