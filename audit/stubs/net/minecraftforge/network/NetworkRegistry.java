package net.minecraftforge.network;

import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.simple.SimpleChannel;

public class NetworkRegistry {
    public static class ChannelBuilder {
        public static ChannelBuilder named(ResourceLocation r) { return new ChannelBuilder(); }
        public ChannelBuilder networkProtocolVersion(Supplier<String> s) { return this; }
        public ChannelBuilder clientAcceptedVersions(Predicate<String> p) { return this; }
        public ChannelBuilder serverAcceptedVersions(Predicate<String> p) { return this; }
        public SimpleChannel simpleChannel() { return new SimpleChannel(); }
    }
}
