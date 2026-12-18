package net.minecraft.world.entity.player;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.world.entity.Entity;

public class Player extends Entity {
    public boolean hasPermissions(int level) { return false; }
    protected final GameProfile profile;
    public Player(UUID id, String name) { super(id); this.profile = new GameProfile(name); }
    public GameProfile getGameProfile() { return profile; }
}
