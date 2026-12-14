package net.minecraftforge.event;
import net.minecraft.server.MinecraftServer;
public class TickEvent {
    public enum Phase { START, END }
    public final Phase phase;
    protected TickEvent(Phase p) { phase = p; }
    public static class ServerTickEvent extends TickEvent {
        private final MinecraftServer server;
        public ServerTickEvent(Phase p, MinecraftServer s) { super(p); server = s; }
        public MinecraftServer getServer() { return server; }
    }
}
