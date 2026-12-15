package com.cobbleserverutils.client;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/**
 * GPT's celestial menu kit for the players' Quest Board, Wish Exchange and Wish Leaderboard: the gold window, tabs,
 * buttons, quest and offer frames, currency wallets, ranking rows and medals.
 */
public final class CelestialKit {
    private CelestialKit() {}

    public enum Tone {
        ICE(0xff8ee9ff), MINT(0xff70fbd2), VIOLET(0xffd2afff), GOLD(0xffffdc94), SILVER(0xffe1eeff), BRONZE(0xffffb27f);
        public final int color;
        final String key = name().toLowerCase(Locale.ROOT);
        Tone(int color) { this.color = color; }
    }

    public static final int TITLE = 0xffffe0a7, BODY = 0xffeaf7ff, MUTED = 0xffa7bed8, OFF = 0xff90a3bf, RULE = 0x617395bf;
    private static final Map<String, ResourceLocation> TEXTURES = new HashMap<>();

    /** Source width, height and cap sizes from GPT's slices.json. */
    private enum Family {
        WINDOW(320, 192, 82, 72), BUTTON(240, 72, 42, 32), TAB(256, 80, 48, 34), QUEST(280, 132, 60, 48), SLOT(104, 104, 36, 36),
        WALLET(180, 70, 32, 30), OFFER(264, 240, 66, 66), LIQUID(112, 16, 10, 7), TRACK(136, 24, 14, 11), RANK(260, 84, 44, 36), SEARCH(168, 68, 26, 24);
        final int w, h, cx, cy;
        Family(int w, int h, int cx, int cy) { this.w = w; this.h = h; this.cx = cx; this.cy = cy; }
    }

    private static ResourceLocation tex(String name) {
        return TEXTURES.computeIfAbsent(name, n -> ResourceLocation.fromNamespaceAndPath("cobblegacha_astral", "textures/celestial/" + n + ".png"));
    }
    private static void nine(GuiGraphics g, Family f, String name, int x, int y, int w, int h) {
        NeonSkin.nine(g, tex(name), f.w, f.h, f.cx, f.cy, x, y, w, h, 1);
    }

    // ------------------------------------------------------------------ surfaces

    /** The starry page behind the window. */
    public static void backdrop(GuiGraphics g, int w, int h) { NeonSkin.sky(g, w, h, 0x44020d1d, 0xbb030d1d); }
    public static void window(GuiGraphics g, int x, int y, int w, int h) { nine(g, Family.WINDOW, "window_gold_idle", x, y, w, h); }
    public static void quest(GuiGraphics g, int x, int y, int w, int h, Tone tone, boolean ready) { nine(g, Family.QUEST, "quest_" + tone.key + (ready ? "_selected" : "_idle"), x, y, w, h); }
    public static void slot(GuiGraphics g, int x, int y, int w, int h, Tone tone) { nine(g, Family.SLOT, "slot_" + tone.key + "_idle", x, y, w, h); }
    public static void offer(GuiGraphics g, int x, int y, int w, int h, Tone tone, boolean hover) { nine(g, Family.OFFER, "offer_" + tone.key + (hover ? "_hover" : "_idle"), x, y, w, h); }
    public static void rank(GuiGraphics g, int x, int y, int w, int h, Tone tone, boolean hover) { nine(g, Family.RANK, "rank_" + tone.key + (hover ? "_hover" : "_idle"), x, y, w, h); }
    public static void rule(GuiGraphics g, int x, int y, int w) { g.fill(x, y, x + w, y + 1, RULE); }

    /** The rings behind a shop item, at their own 5:3 shape. */
    public static void orbit(GuiGraphics g, float cx, float cy, float height, Tone tone) {
        float w = height * 5 / 3;
        NeonSkin.whole(g, tex("orbit_" + tone.key), cx - w / 2, cy - height / 2, w, height, 0, 0, 1, 1);
    }

    /** The slow rise and fall of a shop item, up to the given distance; still when motion is turned down. */
    public static float bob(float distance) {
        return NeonSkin.still() ? 0 : (float) (-distance * (.5 - .5 * Math.cos(net.minecraft.Util.getMillis() % 4000 / 4000.0 * Math.PI * 2)));
    }

    // ------------------------------------------------------------------ text

    /** The star and page title. */
    public static void title(GuiGraphics g, String text, int x, int y) {
        NeonSkin.whole(g, tex("star"), x, y - 6, 23, 23, 0, 0, 1, 1);
        AstralLoom.label(g, text, x + 31, y, 1.6f, TITLE);
    }
    public static void label(GuiGraphics g, String text, float x, float y, float scale, int color) { AstralLoom.label(g, text, x, y, scale, color); }
    public static void labelCentred(GuiGraphics g, String text, float x, float y, float scale, int color) {
        AstralLoom.label(g, text, x - width(text) * scale / 2f, y, scale, color);
    }
    public static int width(String text) { return WishHud30.font().width(AstralLoom.display(text)); }

    // ------------------------------------------------------------------ controls

    public static void button(GuiGraphics g, int x, int y, int w, int h, String label, Tone tone, boolean enabled, boolean hover) {
        String state = !enabled ? "disabled" : hover && NeonSkin.pressing() ? "pressed" : hover ? "hover" : "idle";
        nine(g, Family.BUTTON, "button_" + tone.key + "_" + state, x, y, w, h);
        NeonSkin.sheen(g, x, y, w, h, enabled && hover);
        Font font = WishHud30.font();
        String shown = NeonSkin.fit(font, ScheduleSkin.display(label), w - 12);
        g.drawString(font, shown, x + (w - font.width(shown)) / 2, y + (h - 7) / 2, enabled ? BODY : OFF, enabled);
    }

    /** A category tab; the chosen one keeps its bright rail while hovered. */
    public static void tab(GuiGraphics g, int x, int y, int w, int h, String label, Tone tone, boolean enabled, boolean selected, boolean hover) {
        nine(g, Family.TAB, "tab_" + tone.key + (selected ? "_selected" : hover && enabled ? "_hover" : "_idle"), x, y, w, h);
        NeonSkin.sheen(g, x, y, w, h, enabled && hover);
        float scale = Math.min(1.1f, (w - 16) / (float) Math.max(1, width(label)));
        labelCentred(g, label, x + w / 2f, y + (h - 8 * scale) / 2f, scale, enabled ? tone.color : OFF);
    }

    /** A progress bar with liquid; empty at zero and rounded at both ends. */
    public static void progress(GuiGraphics g, int x, int y, int w, int h, double amount, Tone tone) {
        nine(g, Family.TRACK, "track", x, y, w, h);
        double t = Math.max(0, Math.min(1, amount));
        int filled = (int) Math.round(t * (w - 2));
        if (t <= 0 || filled < 1) return;
        // The liquid keeps its rounded end at any width; slivers narrower than its caps are cut from it instead.
        int shape = Math.max(filled, h);
        int[] clip = EditorBounds44.clip(g.pose().last().pose(), x + 1, y, filled, h);
        g.enableScissor(clip[0], clip[1], clip[2], clip[3]);
        try { nine(g, Family.LIQUID, "liquid_" + tone.key, x + 1, y + 1, shape, h - 2); } finally { g.disableScissor(); }
    }

    /** A currency balance; the icon is drawn by the caller. Returns the width it needs. */
    public static int walletWidth(String name, String amount) { var font = WishHud30.font(); return 32 + font.width(name) + 6 + font.width(amount) + 10; }
    public static void wallet(GuiGraphics g, int x, int y, int w, int h, String name, String amount, Tone tone) {
        nine(g, Family.WALLET, "wallet_" + tone.key + "_idle", x, y, w, h);
        var font = WishHud30.font();
        int ty = y + (h - 7) / 2;
        g.drawString(font, name, x + 30, ty, BODY, false);
        g.drawString(font, amount, x + w - 10 - font.width(amount), ty, tone.color, true);
    }

    /** A place in the ranking: the first three carry a medal behind the number. */
    public static void medal(GuiGraphics g, int rank, float cx, float cy, float height) {
        var font = WishHud30.font();
        Tone tone = place(rank);
        if (rank >= 1 && rank <= 3) {
            float w = height * 96 / 88;
            NeonSkin.whole(g, tex("medal_" + tone.key), cx - w / 2, cy - height / 2, w, height, 0, 0, 1, 1);
        }
        String text = String.valueOf(rank);
        g.drawString(font, text, Math.round(cx - font.width(text) / 2f), Math.round(cy - 4), tone.color, true);
    }
    public static Tone place(int rank) { return rank == 1 ? Tone.GOLD : rank == 2 ? Tone.SILVER : rank == 3 ? Tone.BRONZE : Tone.ICE; }

    /** The search box; its frame follows focus. */
    public static EditBox search(Font font, int x, int y, int w, int h, Component label) {
        return NeonSkin.framed(font, x, y, w, h, 10, label, (g, box, state) -> nine(g, Family.SEARCH, "search_ice_" + (state.equals("invalid") ? "idle" : state), box[0], box[1], box[2], box[3]));
    }
}
