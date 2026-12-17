package com.cobbleserverutils.client;

import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.sounds.SoundEvents;

/** This player's own graphics, quality of life and sound choices. Kept on this computer; never sent to a server. */
public final class GachaOptions {
    public enum Quality {
        LOW(1280, 0, 1), MEDIUM(1920, 2, 1.4), HIGH(3840, 4, 2);
        /** Widest layer the pull animations render, its edge smoothing, and how much sharper the reward is drawn. */
        final int width, samples; final double sharp;
        Quality(int width, int samples, double sharp) { this.width = width; this.samples = samples; this.sharp = sharp; }
    }

    /** The menu's music. Off leaves Minecraft's own music playing. */
    public enum Track { OFF("Off"), SPACE_ARP("Space Arp"), REDSHIFT("Redshift"), JOURNEY("Journey"); final String label; Track(String label) { this.label = label; } }

    public enum Switch {
        MENU_MOTION(true), WISH_ICONS(true), CARD_MODELS(true), SHAKE(true), SKIP_OPENING(false), AUTO_PLAY(false), CONFIRM_MULTI(false), REMEMBER_BANNER(true), HIDE_OTHERS(false),
        FIREFLIES(true), PARALLAX(true), NAMES(false);
        private final boolean normal; private boolean on;
        Switch(boolean normal) { this.normal = normal; on = Boolean.parseBoolean(UiStyle36.value(key(this), String.valueOf(normal))); }
        public boolean on() { return on; }
    }

    public enum Volume {
        MASTER(100), MENU_MUSIC(50), WISH_MUSIC(100), EFFECTS(100), CLICKS(100);
        private final int normal; private int percent;
        Volume(int normal) {
            this.normal = normal;
            int saved = normal;
            try { saved = Integer.parseInt(UiStyle36.value(key(this), String.valueOf(normal))); } catch (NumberFormatException edited) { /* Back to the usual volume. */ }
            percent = Math.clamp(saved, 0, 100);
        }
        public int percent() { return percent; }
    }

    private static Quality quality = one(Quality.class, "quality", Quality.HIGH);
    /** How the gacha menu uses a window that is not 16 by 9. */
    public enum Aspect { FIT("Fit screen"), CLASSIC("Classic 16:9"); final String label; Aspect(String label) { this.label = label; } }
    /** The landscape behind the gacha menu. */
    public enum Scene {
        LAKE("Alpine Lake"), SAKURA("Sakura Dusk"), CITY("Neon City");
        final String label, picture;
        Scene(String label) { this.label = label; picture = name().toLowerCase(Locale.ROOT); }
    }
    private static Aspect aspect = one(Aspect.class, "aspect", Aspect.FIT);
    private static Scene scene = one(Scene.class, "scene", Scene.LAKE);
    private static Track track = one(Track.class, "menuTrack", Track.SPACE_ARP);

    private GachaOptions() {}

    private static String key(Enum<?> value) { return value.getDeclaringClass().getSimpleName().toLowerCase(Locale.ROOT) + "." + value.name().toLowerCase(Locale.ROOT); }

    private static <T extends Enum<T>> T one(Class<T> type, String key, T normal) {
        try { return Enum.valueOf(type, UiStyle36.value(key, normal.name()).toUpperCase(Locale.ROOT)); } catch (IllegalArgumentException edited) { return normal; }
    }

    // ------------------------------------------------------------------ reading

    static Quality quality() { return quality; }
    static Track track() { return track; }
    static Aspect aspect() { return aspect; }
    static Scene scene() { return scene; }
    static boolean menuMotion() { return Switch.MENU_MOTION.on; }

    /** How loud one kind of sound is, with the overall volume: 0 to 1. */
    static float volume(Volume kind) { return Volume.MASTER.percent / 100f * (kind == Volume.MASTER ? 1 : kind.percent / 100f); }

    /** False for a line about another player's wish while those are hidden. */
    public static boolean shows(Component message) {
        if (!Switch.HIDE_OTHERS.on || !(message.getContents() instanceof TranslatableContents text)
                || !text.getKey().equals("message.cobbleserverutils.gacha_broadcast") || text.getArgs().length == 0) return true;
        var player = Minecraft.getInstance().player;
        String who = text.getArgs()[0] instanceof Component name ? name.getString() : String.valueOf(text.getArgs()[0]);
        return player == null || who.equals(player.getGameProfile().getName());
    }

    static String lastBanner() { return UiStyle36.value("lastBanner", ""); }
    static void lastBanner(String id) { if (!id.equals(lastBanner())) { UiStyle36.put("lastBanner", id); UiStyle36.write(); } }

    // ------------------------------------------------------------------ changing

    static void quality(Quality value) { quality = value; keep("quality", value.name()); }
    static void track(Track value) { track = value; keep("menuTrack", value.name()); }
    static void aspect(Aspect value) { aspect = value; keep("aspect", value.name()); }
    static void scene(Scene value) { scene = value; keep("scene", value.name()); }
    static void set(Switch option, boolean on) { option.on = on; keep(key(option), String.valueOf(on)); }
    /** Only written to disk by save(), as a slider changes it many times. */
    static void set(Volume option, int percent) { option.percent = Math.clamp(percent, 0, 100); UiStyle36.put(key(option), String.valueOf(option.percent)); }
    static void save() { UiStyle36.write(); }
    private static void keep(String key, String value) { UiStyle36.put(key, value); UiStyle36.write(); }

    /** Sets every graphics choice at once. */
    static void preset(Quality value) {
        quality(value);
        UiStyle36.wishFx(value == Quality.HIGH ? UiStyle36.WishFx.FULL : value == Quality.MEDIUM ? UiStyle36.WishFx.STATIC : UiStyle36.WishFx.FLAT);
        set(Switch.MENU_MOTION, value != Quality.LOW);
        set(Switch.WISH_ICONS, value != Quality.LOW);
        set(Switch.CARD_MODELS, value != Quality.LOW);
    }

    /** The preset the graphics choices add up to, or null when they are mixed. */
    static Quality preset() {
        boolean rich = quality != Quality.LOW;
        var fx = quality == Quality.HIGH ? UiStyle36.WishFx.FULL : quality == Quality.MEDIUM ? UiStyle36.WishFx.STATIC : UiStyle36.WishFx.FLAT;
        return UiStyle36.wishFx() == fx && Switch.MENU_MOTION.on == rich && Switch.CARD_MODELS.on == rich ? quality : null;
    }

    static void resetGraphics() { preset(Quality.HIGH); set(Switch.SHAKE, Switch.SHAKE.normal); }
    static void resetDisplay() {
        aspect(Aspect.FIT);
        scene(Scene.LAKE);
        for (Switch option : Switch.values()) if (option.ordinal() >= Switch.FIREFLIES.ordinal()) set(option, option.normal);
    }
    static void resetPlay() { for (Switch option : Switch.values()) if (option.ordinal() >= Switch.SKIP_OPENING.ordinal() && option.ordinal() < Switch.FIREFLIES.ordinal()) set(option, option.normal); }
    static void resetSound() { track(Track.SPACE_ARP); for (Volume option : Volume.values()) set(option, option.normal); save(); }

    // ------------------------------------------------------------------ menu clicks

    /** Whether a screen belongs to this mod. */
    public static boolean ours(Object screen) { return screen != null && screen.getClass().getName().startsWith("com.cobbleserverutils."); }

    /** Minecraft's button click, at the player's volume for this mod's menus. */
    public static void click() {
        float volume = volume(Volume.CLICKS);
        if (volume > 0) Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.value(), 1, .25f * volume));
    }
}
