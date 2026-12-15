package com.cobbleserverutils.client;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

/** Showcase sounds: one-shot cues and the looping music ("Space Arp" or "Redshift"), which ends with the gacha screen. */
final class AstralAudio {
    private record Later(long at, Runnable run) {}
    private static final List<Later> LATER = new ArrayList<>();

    private static long heard;

    private AstralAudio() {}

    /** Whether a wish's music is sounding, so the menu's music can step aside. */
    static boolean playing() { return heard != 0 && System.nanoTime() - heard < 300_000_000L; }

    private static ResourceLocation id(String name) { return ResourceLocation.fromNamespaceAndPath(AstralLoom.NS, name); }

    static Object play(String name, float level) {
        float volume = level * GachaOptions.volume(GachaOptions.Volume.EFFECTS);
        if (volume <= 0) return null;
        try {
            var sound = new SimpleSoundInstance(id(name), SoundSource.MASTER, volume, 1, RandomSource.create(), false, 0,
                    SoundInstance.Attenuation.NONE, 0, 0, 0, true);
            Minecraft.getInstance().getSoundManager().play(sound);
            return sound;
        } catch (RuntimeException error) {
            return null;
        }
    }

    static void stop(Object sound) {
        if (sound instanceof SoundInstance instance) Minecraft.getInstance().getSoundManager().stop(instance);
    }

    /** Runs a cue after a delay in nanoseconds; drained from the render loop. */
    static void later(long delay, Runnable run) {
        if (delay <= 0) run.run();
        else LATER.add(new Later(System.nanoTime() + delay, run));
    }

    static void tick() {
        if (LATER.isEmpty()) return;
        long now = System.nanoTime();
        for (Later later : List.copyOf(LATER)) if (now >= later.at) { LATER.remove(later); later.run.run(); }
    }

    /** Starts a looping track. at: at its full volume from the first note, for a score timed to the picture. */
    static Music music(Object owner, String track, float volume, boolean at) {
        Music music = new Music(owner, track, volume, at);
        try {
            Minecraft.getInstance().getSoundManager().play(music);
        } catch (RuntimeException ignored) {
            // Music is optional.
        }
        return music;
    }

    /** The looping music, easing between volumes and fading out when it ends or the screen closes. */
    static final class Music extends AbstractTickableSoundInstance {
        private final Object owner;
        float target;
        private boolean ending;

        Music(Object owner, String track, float volume, boolean at) {
            super(SoundEvent.createVariableRangeEvent(id(track)), SoundSource.MUSIC, RandomSource.create());
            this.owner = owner;
            this.looping = true;
            this.relative = true;
            this.attenuation = Attenuation.NONE;
            this.volume = at ? volume * GachaOptions.volume(GachaOptions.Volume.WISH_MUSIC) : .001f;
            this.target = volume;
        }

        void end() { ending = true; }

        @Override
        public void tick() {
            if (Minecraft.getInstance().screen != owner) ending = true;
            if (!ending) heard = System.nanoTime();
            float goal = ending ? 0 : target * GachaOptions.volume(GachaOptions.Volume.WISH_MUSIC);
            // About 850 ms to settle at 20 ticks per second.
            volume += (goal - volume) * .12f;
            if (ending && volume < .01f) stop();
        }

        @Override
        public boolean canStartSilent() { return true; }
    }
}
