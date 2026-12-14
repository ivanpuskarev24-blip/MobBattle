package net.minecraft.nbt;

import java.util.*;

/** Test stub of Minecraft's CompoundTag (only the members the mod uses). Semantics follow vanilla for missing keys. */
public class CompoundTag {
    private final Map<String, Object> map = new LinkedHashMap<>();
    public void putInt(String k, int v) { map.put(k, v); }
    public void putString(String k, String v) { map.put(k, v); }
    public void putBoolean(String k, boolean v) { map.put(k, v); }
    public void putLong(String k, long v) { map.put(k, v); }
    public void put(String k, CompoundTag v) { map.put(k, v); }
    public int getInt(String k) { Object o = map.get(k); return o instanceof Integer i ? i : 0; }
    public long getLong(String k) { Object o = map.get(k); return o instanceof Long i ? i : 0L; }
    public boolean getBoolean(String k) { Object o = map.get(k); return o instanceof Boolean b && b; }
    public String getString(String k) { Object o = map.get(k); return o instanceof String s ? s : ""; }
    public CompoundTag getCompound(String k) { Object o = map.get(k); return o instanceof CompoundTag c ? c : new CompoundTag(); }
    public Set<String> getAllKeys() { return map.keySet(); }
    public void remove(String k) { map.remove(k); }
    public boolean contains(String k) { return map.containsKey(k); }
}
