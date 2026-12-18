package net.minecraft.server;

import java.util.*;
import com.mojang.authlib.GameProfile;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.players.PlayerList;

/**
 * Test stub. execute() queues a task; runPendingTasks() runs queued tasks the way vanilla's BlockableEventLoop.doRunTask does:
 * an Exception thrown by a task is caught and logged (not rethrown). Caught exceptions are exposed in swallowed.
 */
public class MinecraftServer {
    public boolean isSingleplayerOwner(GameProfile p) { return false; }
    private final ServerLevel overworld = new ServerLevel(this);
    private final PlayerList players = new PlayerList();
    private final Deque<Runnable> tasks = new ArrayDeque<>();
    public final List<Throwable> swallowed = new ArrayList<>();
    public ServerLevel overworld() { return overworld; }
    public PlayerList getPlayerList() { return players; }
    public Iterable<ServerLevel> getAllLevels() { return List.of(overworld); }
    public synchronized void execute(Runnable r) { tasks.add(r); }
    public int runPendingTasks() {
        int n = 0;
        while (true) {
            Runnable r;
            synchronized (this) { r = tasks.poll(); }
            if (r == null) break;
            n++;
            try { r.run(); } catch (Exception e) { swallowed.add(e); }
        }
        return n;
    }
    public synchronized int pendingTaskCount() { return tasks.size(); }
}
