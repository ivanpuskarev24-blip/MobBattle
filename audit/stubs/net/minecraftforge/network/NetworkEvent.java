package net.minecraftforge.network;
import net.minecraft.server.level.ServerPlayer;
public class NetworkEvent {
    public static class Context {
        private final ServerPlayer sender;
        public boolean handled;
        public Context(ServerPlayer sender) { this.sender = sender; }
        public ServerPlayer getSender() { return sender; }
        public void enqueueWork(Runnable r) { if (sender != null && sender.getServer() != null) sender.getServer().execute(r); }
        public void setPacketHandled(boolean b) { handled = b; }
    }
}
