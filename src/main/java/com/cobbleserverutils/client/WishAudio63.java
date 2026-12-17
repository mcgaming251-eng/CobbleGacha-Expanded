package com.cobbleserverutils.client;

import java.util.Arrays;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

/** The card and pack animations' bundled cues and music, at the player's volumes. */
public final class WishAudio63 {
    private static Object pull, reward;
    private static boolean warned;
    private static int priority;
    private static long lastReveal, lastFlip, nextMusicCheck;

    private WishAudio63() {}

    public static void phase(Object screen, String phase) {
        try {
            if (!Arrays.asList("SHAKING", "FLASH", "REVEAL").contains(phase)) {
                stop(pull);
                stop(reward);
                pull = reward = null;
                priority = 0;
                nextMusicCheck = 0;
                return;
            }
            long now = System.nanoTime();
            if (pull != null && now < nextMusicCheck) return;
            if (pull == null || !Minecraft.getInstance().getSoundManager().isActive((SoundInstance) pull)) pull = play("journey", true, 1);
            nextMusicCheck = now + 1_000_000_000L;
        } catch (RuntimeException error) {
            warn(error);
        }
    }

    public static void flip() {
        long now = System.nanoTime();
        if (now - lastFlip < 90_000_000L) return;
        lastFlip = now;
        try { play("flip", false, .5f); } catch (RuntimeException error) { warn(error); }
    }

    public static void reveal(int power) {
        long now = System.nanoTime();
        if (now - lastReveal < 1_200_000_000L && (power < priority || power == priority && now - lastReveal < 350_000_000L)) return;
        try {
            stop(reward);
            reward = play(switch (power) { case 0 -> "item"; case 1 -> "rare"; case 2 -> "epic"; case 3 -> "ultra"; default -> "legendary"; }, false, power == 0 ? .38f : .58f);
            priority = power;
            lastReveal = now;
        } catch (RuntimeException error) {
            warn(error);
        }
    }

    /** Also called by name from PackOpening45 and DeckAudio48. Music keeps the level set in sounds.json. */
    static Object play(String name, boolean music, float volume) {
        float level = music ? GachaOptions.volume(GachaOptions.Volume.WISH_MUSIC) : volume * GachaOptions.volume(GachaOptions.Volume.EFFECTS);
        var sound = new SimpleSoundInstance(ResourceLocation.fromNamespaceAndPath("cobbleserverutils", "wish." + name), music ? SoundSource.MUSIC : SoundSource.MASTER,
                level, 1, RandomSource.create(), false, 0, SoundInstance.Attenuation.NONE, 0, 0, 0, true);
        if (level > 0) Minecraft.getInstance().getSoundManager().play(sound);
        return sound;
    }

    static Object packMusic() {
        return play("pack_groove", true, 1);
    }

    static void stop(Object sound) {
        if (sound instanceof SoundInstance instance) Minecraft.getInstance().getSoundManager().stop(instance);
    }

    private static void warn(Throwable error) {
        if (!warned) System.err.println("[CobbleGacha] Wish audio unavailable: " + error);
        warned = true;
    }
}

