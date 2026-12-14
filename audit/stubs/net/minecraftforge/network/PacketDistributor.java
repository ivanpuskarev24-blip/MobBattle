package net.minecraftforge.network;
import java.util.function.Supplier;
import net.minecraft.server.level.ServerPlayer;
public class PacketDistributor<T> {
    public static final PacketDistributor<ServerPlayer> PLAYER = new PacketDistributor<>();
    public static class PacketTarget {
        public final Supplier<ServerPlayer> player;
        PacketTarget(Supplier<ServerPlayer> p) { player = p; }
    }
    public PacketTarget with(Supplier<ServerPlayer> supplier) { return new PacketTarget(supplier); }
}
