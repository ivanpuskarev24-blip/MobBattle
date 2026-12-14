package net.minecraft.resources;

public class ResourceLocation {
    private final String ns, path;
    public ResourceLocation(String ns, String path) { this.ns = ns; this.path = path; }
    public ResourceLocation(String full) { int i = full.indexOf(':'); if (i < 0) { ns = "minecraft"; path = full; } else { ns = full.substring(0, i); path = full.substring(i + 1); } }
    public String getNamespace() { return ns; }
    public String getPath() { return path; }
    @Override public String toString() { return ns + ":" + path; }
    @Override public boolean equals(Object o) { return o instanceof ResourceLocation r && r.ns.equals(ns) && r.path.equals(path); }
    @Override public int hashCode() { return Objects.hash(ns, path); }
    private static class Objects { static int hash(Object... a) { return java.util.Arrays.hashCode(a); } }
}
