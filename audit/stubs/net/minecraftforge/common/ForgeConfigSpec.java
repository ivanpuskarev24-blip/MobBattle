package net.minecraftforge.common;

import java.util.function.Supplier;

/** Stub: values throw IllegalStateException until a test flips LOADED (same as Forge's "config not loaded yet"). */
public class ForgeConfigSpec {
    public static volatile boolean LOADED = false;
    public void save() {}

    public static class ConfigValue<T> implements Supplier<T> {
        private final T def; private volatile T override;
        ConfigValue(T def) { this.def = def; }
        @Override public T get() {
            if (!LOADED) throw new IllegalStateException("Cannot get config value before config is loaded.");
            return override != null ? override : def;
        }
        public void set(T v) { override = v; }
    }
    public static class IntValue extends ConfigValue<Integer> { IntValue(int d) { super(d); } }
    public static class BooleanValue extends ConfigValue<Boolean> { BooleanValue(boolean d) { super(d); } }
    public static class DoubleValue extends ConfigValue<Double> { DoubleValue(double d) { super(d); } }

    public static class Builder {
        public Builder comment(String... c) { return this; }
        public Builder push(String s) { return this; }
        public Builder pop() { return this; }
        public IntValue defineInRange(String p, int def, int min, int max) { return new IntValue(def); }
        public DoubleValue defineInRange(String p, double def, double min, double max) { return new DoubleValue(def); }
        public BooleanValue define(String p, boolean def) { return new BooleanValue(def); }
        public ConfigValue<String> define(String p, String def) { return new ConfigValue<>(def); }
        public ForgeConfigSpec build() { return new ForgeConfigSpec(); }
    }
}
