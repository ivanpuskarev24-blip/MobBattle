package net.minecraftforge.event.entity.player;
import net.minecraft.world.entity.player.Player;
public class PlayerEvent {
    private final Player player;
    public PlayerEvent(Player p) { player = p; }
    public Player getEntity() { return player; }
    public static class PlayerLoggedOutEvent extends PlayerEvent { public PlayerLoggedOutEvent(Player p) { super(p); } }
}
