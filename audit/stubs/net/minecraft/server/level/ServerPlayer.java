package net.minecraft.server.level;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.player.Player;

/** Test stub: records every system message so tests can count what a real player would have seen in chat. */
public class ServerPlayer extends Player {
    public final List<String> chat = new ArrayList<>();
    public ServerPlayer(MinecraftServer server, UUID id, String name) { super(id, name); this.server = server; }
    public ServerLevel serverLevel() { return server.overworld(); }
    public void sendSystemMessage(Component c) { chat.add(c.getString()); }
    public final List<String> actionBar = new ArrayList<>();
    public void displayClientMessage(Component c, boolean bar) { if (bar) actionBar.add(c.getString()); else chat.add(c.getString()); }
}
