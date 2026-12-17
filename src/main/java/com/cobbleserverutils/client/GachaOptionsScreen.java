package com.cobbleserverutils.client;

import static com.cobbleserverutils.client.ResonanceKit.*;

import com.cobbleserverutils.client.GachaOptions.Quality;
import com.cobbleserverutils.client.GachaOptions.Scene;
import com.cobbleserverutils.client.GachaOptions.Switch;
import com.cobbleserverutils.client.GachaOptions.Track;
import com.cobbleserverutils.client.GachaOptions.Volume;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;

/** The player's own settings, behind Settings in the gacha menu: display, graphics, quality of life, and music and sound. */
public final class GachaOptionsScreen extends Screen {
    private static final String[] PAGES = {"Display", "Graphics", "Quality of life", "Music and sound"};
    private static final float TOP = 128, HIGH = 700, ROW = 66, STEP = 74;
    /** The page opened last, kept while the game runs. */
    private static int page;

    private final Screen parent;
    private final List<WishHud30.Hit> hits = new ArrayList<>();
    private Page layout = Page.of(1600, 900);
    private float left, right, y, lookX, lookY;
    private long opened = net.minecraft.Util.getMillis(), turned = opened;
    private int row;
    /** A volume that is being dragged, saved and sampled when it is let go. */
    private Volume dragged;

    private GachaOptionsScreen(Screen parent) {
        super(Component.literal("Gacha settings"));
        this.parent = parent;
    }

    public static void open() {
        var client = Minecraft.getInstance();
        client.setScreen(new GachaOptionsScreen(client.screen));
    }

    @Override public boolean isPauseScreen() { return false; }
    @Override public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float dt) {} // The page paints its own.
    @Override public void onClose() { minecraft.setScreen(parent); }
    @Override public void removed() { GachaOptions.save(); }

    // ------------------------------------------------------------------ drawing

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float dt) {
        layout = Page.of(width, height);
        hits.clear();
        MenuMusic.tick();
        begin(graphics, hits, (mouseX - layout.x()) / layout.scale(), (mouseY - layout.y()) / layout.scale());
        boolean parallax = Switch.PARALLAX.on();
        lookX = ResonanceMenu.follow(lookX, parallax ? (.5f - mx / layout.width()) * 16 : 0);
        lookY = ResonanceMenu.follow(lookY, parallax ? (.5f - my / 900) * 10 : 0);
        ResonanceMenu.scene(graphics, 1, lookX, lookY, 0, Integer.MIN_VALUE);
        var pose = graphics.pose();
        pose.pushPose();
        try {
            pose.translate((float) layout.x(), (float) layout.y(), 0);
            pose.scale((float) layout.scale(), (float) layout.scale(), 1);
            motes(layout.width());
            // Rows as long as on a 16 by 9 screen, so a name never sits far from its switch.
            float w = Math.min(layout.width() - 2 * layout.edge(), 1568);
            left = (layout.width() - w) / 2 + 40;
            right = left + w - 80;
            button("optionsBack", left - 40, 45, 139, 46, "back", "Return", false, true, this::onClose);
            unfold(opened, 0, this::panel);
        } finally {
            ResonanceArt.fade = 1;
            graphics.flush();
            pose.popPose();
        }
        if (dragged != null && !NeonSkin.pressing()) {
            GachaOptions.save();
            if (dragged == Volume.EFFECTS || dragged == Volume.MASTER) AstralAudio.play("rare", .58f);
            else if (dragged == Volume.CLICKS) GachaOptions.click();
            dragged = null;
        }
    }

    private void panel() {
        frame("folio", left - 40, TOP, right - left + 80, HIGH, 60);
        icon("settings", left + 22, TOP + 51, 54);
        title("Settings", left + 62, TOP + 64, 38, CREAM);
        float x = right;
        for (int i = PAGES.length - 1; i >= 0; i--) {
            int n = i;
            float w = Math.max(132, ResonanceKit.width(PAGES[i], 17) + 44);
            x -= w;
            tab("options" + i, x, TOP + 30, w, 42, PAGES[i], i == page, () -> {
                page = n;
                turned = net.minecraft.Util.getMillis();
            });
            x -= 8;
        }
        rect(left, TOP + 92, right - left, 1, 0x9ac8ff, .22);
        row = 0;
        y = TOP + 108;
        switch (page) {
            case 0 -> display();
            case 1 -> graphics();
            case 2 -> play();
            default -> sound();
        }
        button("optionsReset", left, TOP + HIGH - 66, 190, 44, "rotate", "Reset this page", false, true, () -> {
            switch (page) {
                case 0 -> GachaOptions.resetDisplay();
                case 1 -> GachaOptions.resetGraphics();
                case 2 -> GachaOptions.resetPlay();
                default -> GachaOptions.resetSound();
            }
        });
        boolean silent = page == 3 && minecraft.options.getSoundSourceVolume(SoundSource.MUSIC) <= 0;
        text(silent ? "Minecraft's own Music volume is at 0, so no music can play. Raise it in Options, Music & Sounds." : "These settings are yours alone and are saved on this computer.",
                left + 210, TOP + HIGH - 38, 16, silent ? 0xffffb27f : MUTED);
    }

    private void display() {
        choice("Aspect ratio", "Fit screen uses the whole window. Classic keeps the menu in the middle of a wide one.", GachaOptions.Aspect.values(), GachaOptions.aspect(), value -> value.label, GachaOptions::aspect);
        scenes();
        toggle("Background follows the mouse", "The landscape shifts a little as you look around.", Switch.PARALLAX);
        toggle("Fireflies", "Small lights drifting over the water and through the sky.", Switch.FIREFLIES);
        toggle("Always show names", "Keeps the names of the featured rewards below them.", Switch.NAMES);
    }

    /** The three landscapes as pictures of themselves. */
    private void scenes() {
        int at = row++;
        float top = y, high = 150;
        y += high + STEP - ROW;
        unfold(turned, at, () -> {
            frame("slot", left, top, right - left, high, 22);
            text("Background", left + 24, top + 66, 19, INK);
            text("Yours alone. A banner with its own picture still shows that.", left + 24, top + 92, 15.5f, MUTED);
            float w = 208, h = 117, x = right - 20 - Scene.values().length * (w + 12) + 12;
            for (Scene scene : Scene.values()) {
                boolean on = scene == GachaOptions.scene();
                float picture = x, heat = eased("scene" + scene, over(x, top + 16, w, h) ? 1 : 0, .18f);
                ResonanceArt.draw(g, "thumb_" + scene.picture, picture, top + 16, w, h);
                shapes(false);
                int clear = alpha(0x040c1c, 0), full = alpha(0x040c1c, .85);
                AstralGfx.quad(x, top + 92, clear, x + w, top + 92, clear, x + w, top + 133, full, x, top + 133, full);
                int edge = on ? alpha(GOLD, 1) : alpha(0xa4cfef, .45 + .5 * heat);
                float line = on ? 2.4f : 1.2f;
                AstralGfx.rect(x, top + 16, x + w, top + 16 + line, edge);
                AstralGfx.rect(x, top + 133 - line, x + w, top + 133, edge);
                AstralGfx.rect(x, top + 16, x + line, top + 133, edge);
                AstralGfx.rect(x + w - line, top + 16, x + w, top + 133, edge);
                shapesEnd();
                centred(scene.label, x + w / 2, top + 126, 16, on ? GOLD : INK);
                hit(x, top + 16, w, h, () -> GachaOptions.scene(scene));
                x += w + 12;
            }
        });
    }

    private void graphics() {
        choice("Overall quality", GachaOptions.preset() == null ? "Your own mix. Pick one to set the next four." : "Sets the next four options at once.", Quality.values(), GachaOptions.preset(), GachaOptionsScreen::name, GachaOptions::preset);
        choice("Rendering detail", "Sharpness of the pull animations and of the models in this menu. Lower is faster.", Quality.values(), GachaOptions.quality(), GachaOptionsScreen::name, GachaOptions::quality);
        choice("Wish items", "How Wishes look in your hand and inventory.", UiStyle36.WishFx.values(), UiStyle36.wishFx(),
                fx -> switch (fx) { case FULL -> "Animated 3D"; case STATIC -> "Still 3D"; case FLAT -> "2D"; }, UiStyle36::wishFx);
        toggle("Menu animations", "Drifting lights, ripples and moving details in the menus.", Switch.MENU_MOTION);
        toggle("Animated wish icons", "The wishes in the menus play their animation. Off shows still pictures.", Switch.WISH_ICONS);
        toggle("Models on banner tabs", "Live 3D models in the strip of banners. Off is faster.", Switch.CARD_MODELS);
        toggle("Screen shake and flashes", "The shake and white flash when a Cosmic Capture meteor lands.", Switch.SHAKE);
    }

    private void play() {
        toggle("Skip wish openings", "Go straight to your rewards without the opening animation.", Switch.SKIP_OPENING);
        toggle("Play rewards by themselves", "Start every Astral Loom and Cosmic Capture wish on 2x Auto.", Switch.AUTO_PLAY);
        toggle("Ask before a multi wish", "The multi wish button asks if you are sure.", Switch.CONFIRM_MULTI);
        toggle("Remember my banner", "Open the menu on the banner you looked at last.", Switch.REMEMBER_BANNER);
        toggle("Hide other players' wishes", "Keep their wish announcements out of your chat. Yours still show.", Switch.HIDE_OTHERS);
    }

    private void sound() {
        slider("Overall volume", "Everything below, together.", Volume.MASTER);
        choice("Main menu track", "Off leaves Minecraft's own music playing.", Track.values(), GachaOptions.track(), track -> track.label, GachaOptions::track);
        slider("Main menu music", "Plays in the menu, shop, quests and editors.", Volume.MENU_MUSIC);
        slider("Wish music", "Plays during a wish and its rewards.", Volume.WISH_MUSIC);
        slider("Wish sound effects", "Charges, impacts, card flips and rarity cues.", Volume.EFFECTS);
        slider("Button clicks", "Clicks in all of this mod's menus.", Volume.CLICKS);
    }

    private static String name(Quality quality) { return quality == Quality.LOW ? "Low" : quality == Quality.MEDIUM ? "Medium" : "High"; }

    // ------------------------------------------------------------------ rows

    /** One setting: its name and what it does, with the control drawn over the right end. */
    private void row(String name, String about, boolean clickable, Consumer<Float> control) {
        int at = row++;
        float top = y;
        y += STEP;
        unfold(turned, at, () -> {
            float heat = eased("option" + name, clickable && over(left, top, right - left, ROW) ? 1 : 0, .18f);
            frame("slot", left, top, right - left, ROW, 18);
            if (heat > .01f) rect(left + 4, top + 4, right - left - 8, ROW - 8, 0x7fc8ff, .07 * heat);
            text(name, left + 24, top + 29, 19, StatRadar.mix(INK, GOLD, heat));
            text(about, left + 24, top + 51, 15.5f, MUTED);
            control.accept(top);
        });
    }

    private <T> void choice(String name, String about, T[] values, T chosen, Function<T, String> label, Consumer<T> set) {
        row(name, about, false, top -> {
            float w = values.length == 2 ? 168 : 138, x = right - 20 - values.length * (w + 8) + 8;
            for (T value : values) {
                tab("option" + name + value, x, top + 12, w, 42, label.apply(value), value == chosen, () -> set.accept(value));
                x += w + 8;
            }
        });
    }

    private void toggle(String name, String about, Switch option) {
        row(name, about, true, top -> {
            float w = 66, h = 30, x = right - 24 - w, mid = top + ROW / 2, on = eased("switch" + option, option.on() ? 1 : 0, .18f);
            shapes(false);
            pill(x, mid - h / 2, w, h, StatRadar.mix(0xff41597c, 0xffffdfa0, on), 1);
            pill(x + 1.6f, mid - h / 2 + 1.6f, w - 3.2f, h - 3.2f, StatRadar.mix(0xff081428, 0xff6b4a1c, on), 1);
            float knob = x + h / 2 + (w - h) * on;
            AstralGfx.radial(knob, mid, 22, 22, 0xffe3a0, .55f * on * ResonanceArt.fade, new float[] {0, 1, .5f, .4f, 1, 0}, 28);
            AstralGfx.disc(knob, mid, 10.5f, alpha(StatRadar.mix(0xff8fa9c8, 0xfffff3d0, on), 1), 32);
            shapesEnd();
            ResonanceKit.right(option.on() ? "On" : "Off", x - 14, mid + 6, 17, option.on() ? GOLD : MUTED);
            hit(left, top, right - left, ROW, () -> GachaOptions.set(option, !option.on()));
        });
    }

    private static void pill(float x, float y, float w, float h, int argb, double strength) {
        float r = h / 2;
        int color = alpha(argb, strength), steps = 14;
        AstralGfx.rect(x + r, y, x + w - r, y + h, color);
        for (int i = 0; i < steps; i++) {
            double a = Math.PI / 2 + Math.PI * i / steps, b = Math.PI / 2 + Math.PI * (i + 1) / steps;
            float ax = (float) Math.cos(a) * r, ay = (float) Math.sin(a) * r, bx = (float) Math.cos(b) * r, by = (float) Math.sin(b) * r;
            AstralGfx.tri(x + r, y + r, color, x + r + ax, y + r + ay, color, x + r + bx, y + r + by, color);
            AstralGfx.tri(x + w - r, y + r, color, x + w - r - ax, y + r + ay, color, x + w - r - bx, y + r + by, color);
        }
    }

    private void slider(String name, String about, Volume option) {
        row(name, about, false, top -> {
            float w = 400, x = right - 92 - w, mid = top + ROW / 2, inset = w * .026f, all = w - 2 * inset;
            if (dragged == option) GachaOptions.set(option, Math.round(Math.clamp((mx - x - inset) / all, 0, 1) * 100));
            double share = option.percent() / 100.0;
            wide("track", x, mid - 12, w, 24, 1);
            float filled = (float) (all * share), knob = x + inset + filled;
            if (filled > 2) ResonanceArt.bar(g, "fill_ultra", x + inset, mid - 6.5f, Math.max(13, filled), 13, 0, 1, 0);
            boolean hover = dragged == option || over(x - 10, mid - 20, w + 20, 40);
            float heat = eased("slider" + option, hover ? 1 : 0, .15f);
            shapes(false);
            AstralGfx.radial(knob, mid, 24 + 6 * heat, 24 + 6 * heat, 0xffdc94, (.35f + .35f * heat) * ResonanceArt.fade, new float[] {0, 1, .5f, .4f, 1, 0}, 28);
            float r = 11 + 2 * heat;
            for (int i = 0; i < 2; i++) {
                int color = alpha(i == 0 ? 0xffe2a4 : 0x3b2a12, 1);
                float s = i == 0 ? r : r - 3;
                AstralGfx.quad(knob, mid - s, color, knob - s, mid, color, knob, mid + s, color, knob + s, mid, color);
            }
            shapesEnd();
            ResonanceKit.right(option.percent() == 0 ? "Off" : option.percent() + "%", right - 24, mid + 6, 17, option.percent() == 0 ? MUTED : INK);
            hit(x - 10, mid - 20, w + 20, 40, () -> dragged = option);
        });
    }

    // ------------------------------------------------------------------ input

    @Override public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) return true;
        double x = (mouseX - layout.x()) / layout.scale(), down = (mouseY - layout.y()) / layout.scale();
        press(x, down);
        for (var hit : List.copyOf(hits)) if (hit.has(x, down)) {
            hit.action().run();
            if (dragged == null) GachaOptions.click();
            return true;
        }
        return true;
    }
}
