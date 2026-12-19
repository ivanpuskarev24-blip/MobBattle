package ru.mobbattle.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import ru.mobbattle.MobBattle;
import ru.mobbattle.game.mode.RapGroove;

/** Plays the mob's instrumental loop (no vocals) for the whole rap battle; one loop at a time. */
public final class RapMusic {
    private static LoopSound current;
    private static String currentKey = "";

    private RapMusic() { }

    /** Idempotent: starts, keeps or switches the loop for (mob, level); stops it when {@code mobId} is blank. */
    public static void sync(String mobId, int level) {
        if (mobId == null || mobId.isBlank()) { stop(); return; }
        int lvl = Math.max(1, Math.min(5, level));
        String key = RapGroove.style(mobId) + ":" + lvl + ":" + RapGroove.bpm(mobId, lvl);
        Minecraft mc = Minecraft.getInstance();
        if (key.equals(currentKey) && current != null && mc.getSoundManager().isActive(current)) return;
        stop();
        SoundEvent event = SoundEvent.createVariableRangeEvent(
                new ResourceLocation(MobBattle.MOD_ID, RapGroove.soundEvent(mobId, lvl)));
        current = new LoopSound(event, RapGroove.pitch(mobId, lvl));
        currentKey = key;
        mc.getSoundManager().play(current);
    }

    public static void stop() {
        if (current != null) {
            current.halt();
            Minecraft.getInstance().getSoundManager().stop(current);
        }
        current = null;
        currentKey = "";
    }

    private static final class LoopSound extends AbstractTickableSoundInstance {
        LoopSound(SoundEvent event, float pitch) {
            super(event, SoundSource.MUSIC, SoundInstance.createUnseededRandom());
            this.looping = true;
            this.delay = 0;
            this.volume = 0.5f;
            this.pitch = pitch;
            this.relative = true;
            this.attenuation = SoundInstance.Attenuation.NONE;
        }

        @Override public void tick() { }

        void halt() { stop(); }
    }
}
