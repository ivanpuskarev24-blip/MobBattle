package net.minecraftforge.event.server;
import net.minecraft.server.MinecraftServer;
public class ServerStoppedEvent {
    private final MinecraftServer server;
    public ServerStoppedEvent(MinecraftServer s) { server = s; }
    public MinecraftServer getServer() { return server; }
}
