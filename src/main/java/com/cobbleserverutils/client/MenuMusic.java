package com.cobbleserverutils.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

/** The gacha menu's own music: carries on through the shop, quests and editors, and steps aside for a wish. */
final class MenuMusic {
    private static Voice voice;
    private static long next;

    private MenuMusic() {}

    /** Called while the gacha menu is drawn; starts the chosen track when it is not playing. */
    static void tick() {
        var track = GachaOptions.track();
        if (track == GachaOptions.Track.OFF || GachaOptions.volume(GachaOptions.Volume.MENU_MUSIC) <= 0) return;
        var sounds = Minecraft.getInstance().getSoundManager();
        if (voice != null && voice.track == track && !voice.ending && sounds.isActive(voice)) return;
        long now = System.nanoTime();
        // A sound engine that is off or reloading is not asked every frame.
        if (voice != null && voice.track == track && now < next) return;
        next = now + 2_000_000_000L;
        if (voice != null) voice.ending = true;
        voice = new Voice(track);
        try {
            sounds.play(voice);
        } catch (RuntimeException ignored) {
            // Music is optional.
        }
    }

    private static ResourceLocation sound(GachaOptions.Track track) {
        return switch (track) {
            case REDSHIFT -> ResourceLocation.fromNamespaceAndPath(AstralLoom.NS, "redshift");
            case JOURNEY -> ResourceLocation.fromNamespaceAndPath("cobbleserverutils", "wish.journey");
            default -> ResourceLocation.fromNamespaceAndPath(AstralLoom.NS, "space_arp_bass");
        };
    }

    private static final class Voice extends AbstractTickableSoundInstance {
        final GachaOptions.Track track;
        boolean ending;

        Voice(GachaOptions.Track track) {
            super(SoundEvent.createVariableRangeEvent(sound(track)), SoundSource.MUSIC, RandomSource.create());
            this.track = track;
            looping = true;
            relative = true;
            attenuation = Attenuation.NONE;
            volume = .001f;
        }

        @Override public void tick() {
            var client = Minecraft.getInstance();
            if (!GachaOptions.ours(client.screen) || GachaOptions.track() != track) ending = true;
            boolean wishing = AstralAudio.playing() || client.screen instanceof com.cobbleserverutils.GachaScreen && !"IDLE".equals(String.valueOf(WishHud30.get(client.screen, "phase")));
            // Journey is recorded quieter than the other two.
            float goal = ending || wishing ? 0 : GachaOptions.volume(GachaOptions.Volume.MENU_MUSIC) * (track == GachaOptions.Track.JOURNEY ? 1 : .62f);
            volume += (goal - volume) * .12f;
            if (goal > 0) client.getMusicManager().stopPlaying();
            if (ending && volume < .01f) stop();
        }

        @Override public boolean canStartSilent() { return true; }
    }
}
