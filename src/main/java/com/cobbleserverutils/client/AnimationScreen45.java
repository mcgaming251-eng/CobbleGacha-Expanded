package com.cobbleserverutils.client;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Local preview and banner-draft choice. Applying never pulls or grants rewards. */
public final class AnimationScreen45 extends net.minecraft.client.gui.screens.Screen {
    private static final int W = 760, H = 490;
    private static final int GOLD = 0xffeccb6a, TEXT = 0xffeef3f8, MUTED = 0xffa6bdcc, DIM = 0xff6f8597;
    /** Preview stage: 16:9 so the animations fill it edge to edge. */
    private static final int SX = 252, SY = 74, SW = 488, SH = 274;

    private record Hit(int x, int y, int w, int h, Runnable run) {
        boolean has(double px, double py) { return px >= x && px < x + w && py >= y && py < y + h; }
    }

    final net.minecraft.client.gui.screens.Screen previous;
    String selected;
    int tier = 4;
    long started = System.nanoTime();
    boolean sound = true;
    double scale, ox, oy;
    final PackOpening45.State audio = new PackOpening45.State();
    private final List<Hit> hits = new ArrayList<>();

    AnimationScreen45(net.minecraft.client.gui.screens.Screen previous) {
        super(net.minecraft.network.chat.Component.literal("Banner Animation"));
        this.previous = previous;
        selected = availableAnimation(BackgroundClient39.draft.animation);
    }

    private static List<String> choices() {
        if (WishClient27.mixedMode()) return List.of("ASTRAL", "PACK", "COSMIC", "FORGE", "CONSTELLATION");
        return List.of("ASTRAL", "PACK", WishClient27.alternateAnimation());
    }

    public static String availableAnimation(String animation) {
        return animation != null && choices().contains(animation) ? animation : "PACK";
    }

    public static String animationLabel(String animation) {
        return switch (animation) {
            case "COSMIC" -> "Cosmic Capture";
            case "FORGE" -> "Wish Forge";
            case "CONSTELLATION" -> "Companion Constellation";
            case "ASTRAL" -> "Astral Loom";
            default -> "Card Opening";
        };
    }

    private static String description(String animation) {
        return switch (animation) {
            case "ASTRAL" -> "A Wishstone charges and shatters, then every reward forms on a holo deck one by one. Includes 2x Auto, Skip and a results grid.";
            case "COSMIC" -> "A meteor falls to Earth with every reward in its wake, and each one rises from the crater it leaves. Includes 2x Auto, Skip and a results grid.";
            case "FORGE" -> "A forge reveal made for item banners.";
            case "CONSTELLATION" -> "A star-chart reveal made for companion banners.";
            default -> "A foil pack tears open and deals five cards. The pack colour follows the best reward.";
        };
    }

    private static int accent(String animation) {
        return switch (animation) {
            case "ASTRAL" -> 0xffc38bff;
            case "COSMIC" -> 0xff73ccff;
            case "FORGE" -> 0xffffb45e;
            case "CONSTELLATION" -> 0xff8ee0c6;
            default -> 0xffffd47a;
        };
    }

    /** Whether the choice plays in the shared showcase: the Astral Loom, or Cosmic Capture. */
    private boolean astral() { return selected.equals(AstralLoom.ID) || selected.equals(AstralLoom.COSMIC) && !CosmicStage.unavailable; }

    public static void open() {
        var client = net.minecraft.client.Minecraft.getInstance();
        client.setScreen(new AnimationScreen45(client.screen));
    }

    @Override
    protected void init() {
        scale = Math.min((width - 12) / (double) W, (height - 12) / (double) H);
        ox = (width - W * scale) / 2;
        oy = (height - H * scale) / 2;
    }

    @Override public boolean isPauseScreen() { return false; }
    @Override public void renderBackground(GuiGraphics g, int mx, int my, float dt) {}

    void replay() {
        PackOpening45.stop(audio);
        AstralLoom.stopPreview();
        audio.cues = 0;
        started = System.nanoTime();
    }

    private void choose(String animation) {
        selected = animation;
        // Card packs have no Common variant; the showcases do.
        if (!astral() && tier == 0) tier = 1;
        replay();
    }

    @Override
    public void onClose() {
        PackOpening45.stop(audio);
        AstralLoom.stopPreview();
        net.minecraft.client.Minecraft.getInstance().setScreen(previous);
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (button != 0) return false;
        double cx = (x - ox) / scale, cy = (y - oy) / scale;
        for (Hit hit : List.copyOf(hits)) if (hit.has(cx, cy)) { hit.run.run(); return true; }
        return true;
    }

    // ------------------------------------------------------------------ render

    @Override
    public void render(GuiGraphics g, int mx, int my, float dt) {
        g.fillGradient(0, 0, width, height, 0xff060c18, 0xff0b1426);
        var p = g.pose();
        p.pushPose();
        try {
            p.translate(ox, oy, 0);
            p.scale((float) scale, (float) scale, 1);
            int ax = (int) ((mx - ox) / scale), ay = (int) ((my - oy) / scale);
            hits.clear();
            g.fill(0, 0, W, H, 0xf0081220);
            WishFrames.frame(g, WishFrames.Family.STAGE, 0, 0, W, H, GOLD, .55f);
            header(g, ax, ay);
            list(g, ax, ay);
            stage(g);
            rarities(g, ax, ay);
            footer(g, ax, ay);
        } finally {
            g.flush();
            p.popPose();
        }
    }

    private void header(GuiGraphics g, int ax, int ay) {
        AstralLoom.label(g, "PULL ANIMATION", 24, 22, 1.7f, GOLD);
        g.drawString(WishHud30.font(), "Choose how wishes on this banner are revealed. Previews never spend wishes.", 24, 44, MUTED, false);
        // Sound switch.
        int x = 662, y = 20;
        boolean hover = ax >= x - 54 && ax < x + 74 && ay >= y && ay < y + 22;
        g.drawString(WishHud30.font(), "SOUND", x - 46, y + 7, hover ? TEXT : MUTED, false);
        toggle(g, x, y + 3, sound);
        hits.add(new Hit(x - 54, y, 128, 22, () -> {
            sound = !sound;
            if (!sound) { PackOpening45.stop(audio); AstralLoom.stopPreview(); }
        }));
        g.fill(24, 62, 736, 63, 0x40eccb6a);
    }

    private static void toggle(GuiGraphics g, int x, int y, boolean on) {
        int w = 34, h = 16, track = on ? 0xff3e8f74 : 0xff2a3442;
        g.fill(x + 2, y, x + w - 2, y + h, track);
        g.fill(x, y + 2, x + w, y + h - 2, track);
        int k = on ? x + w - 14 : x + 2;
        g.fill(k, y + 2, k + 12, y + h - 2, on ? 0xffe8fff5 : 0xffa6b4c2);
        g.drawString(WishHud30.font(), on ? "ON" : "OFF", x + w + 6, y + 4, on ? 0xff8ee0c6 : DIM, false);
    }

    /** The animation cards: accent bar, name, a short line and tags for the banner's current and new animations. */
    private void list(GuiGraphics g, int ax, int ay) {
        List<String> choices = choices();
        int y = 74, gap = 8, h = Math.min(62, (274 - gap * (choices.size() - 1)) / choices.size());
        String current = availableAnimation(BackgroundClient39.draft.animation);
        for (String animation : choices) {
            int x = 20, w = 220;
            boolean on = selected.equals(animation), hover = ax >= x && ax < x + w && ay >= y && ay < y + h;
            int accent = accent(animation);
            g.fill(x, y, x + w, y + h, on ? 0xe0162236 : hover ? 0xd0111b2c : 0xb00c1524);
            WishFrames.frame(g, WishFrames.Family.CARD, x, y, w, h, accent, on ? 1f : hover ? .5f : .18f);
            g.fill(x + 6, y + 8, x + 9, y + h - 8, on ? accent : (accent & 0x00ffffff) | 0x70000000);
            AstralLoom.label(g, animationLabel(animation).toUpperCase(java.util.Locale.ROOT), x + 16, y + 10, 1f, on ? TEXT : 0xffc8d4de);
            String line = WishHud30.font().plainSubstrByWidth(description(animation), w - 30);
            if (h >= 44) g.drawString(WishHud30.font(), line + (line.length() < description(animation).length() ? "..." : ""), x + 16, y + 26, on ? MUTED : DIM, false);
            int tagX = x + w - 8;
            if (animation.equals(AstralLoom.COSMIC)) tagX = tag(g, tagX, y + h - 16, "NEW", 0xffc38bff);
            if (animation.equals(current)) tag(g, tagX, y + h - 16, "IN USE", 0xff8ee0c6);
            final String choice = animation;
            hits.add(new Hit(x, y, w, h, () -> choose(choice)));
            y += h + gap;
        }
    }

    /** A small pill drawn right-aligned at x; returns the left edge for the next tag. */
    private static int tag(GuiGraphics g, int right, int y, String text, int color) {
        int w = WishHud30.font().width(text) + 10;
        g.fill(right - w, y, right, y + 11, (color & 0x00ffffff) | 0x30000000);
        g.fill(right - w, y + 10, right, y + 11, color);
        g.drawString(WishHud30.font(), text, right - w + 5, y + 2, color, false);
        return right - w - 4;
    }

    private void stage(GuiGraphics g) {
        WishFrames.frame(g, WishFrames.Family.STAGE, SX - 5, SY - 5, SW + 10, SH + 10, accent(selected), .8f);
        g.fill(SX, SY, SX + SW, SY + SH, 0xff050a16);
        double t = (System.nanoTime() - started) / 1e9;
        if (astral()) {
            if (t > (selected.equals(AstralLoom.COSMIC) ? 14 : 9.5)) { replay(); t = 0; }
            AstralLoom.preview(g, SX, SY, SW, SH, t, tier, sound, sample(tier), selected);
            return;
        }
        int packTier = Math.max(1, tier);
        var pose = g.pose();
        pose.pushPose();
        BackgroundClip43.begin(g, SX, SY, SW, SH);
        try {
            pose.translate(SX, SY, 0);
            pose.scale(SW / 640f, SH / 360f, 1);
            if (!selected.equals("COSMIC")) {
                PackOpening45.render(g, Math.min(t, PackOpening45.duration(packTier) - .5), packTier, t >= 2.45, 5, null, selected);
                if (sound && t < PackOpening45.duration(packTier)) PackOpening45.audio(audio, t, t >= 2.45, PackOpening45.variant(packTier));
            } else {
                Cosmic33.sky(g, t, 0, packTier);
                Cosmic33.particles(g, t, packTier);
                Cosmic33.descent(g, t, packTier, true);
                Cosmic33.portal(g, t, 0, packTier);
            }
        } finally {
            g.flush();
            g.disableScissor();
            pose.popPose();
        }
    }

    private static ItemStack sample(int tier) {
        return new ItemStack(switch (tier) {
            case 0 -> Items.APPLE;
            case 1 -> Items.EMERALD;
            case 2 -> Items.AMETHYST_SHARD;
            case 3 -> Items.GOLDEN_APPLE;
            default -> Items.NETHER_STAR;
        });
    }

    /** Rarity chips choose which reward colour the preview shows. */
    private void rarities(GuiGraphics g, int ax, int ay) {
        int first = astral() ? 0 : 1, count = 5 - first, gap = 6;
        int w = (SW - gap * (count - 1)) / count, y = SY + SH + 12;
        for (int i = 0; i < count; i++) {
            int value = first + i, x = SX + i * (w + gap);
            int color = 0xff000000 | AstralLoom.RGB[value];
            boolean on = tier == value, hover = ax >= x && ax < x + w && ay >= y && ay < y + 24;
            g.fill(x, y, x + w, y + 24, on ? (color & 0x00ffffff) | 0x38000000 : hover ? 0x601a2a3e : 0x40101a28);
            g.fill(x, y + 22, x + w, y + 24, on ? color : (color & 0x00ffffff) | 0x50000000);
            // A small diamond emblem in the rarity colour.
            int cx = x + 12, cy = y + 11;
            for (int d = 0; d < 4; d++) g.fill(cx - d, cy - 3 + d, cx + d + 1, cy - 2 + d, color);
            for (int d = 0; d < 3; d++) g.fill(cx - 2 + d, cy + 1 + d, cx + 3 - d, cy + 2 + d, color);
            AstralLoom.label(g, AstralLoom.LABELS[value], x + 22, y + 8, .9f, on ? TEXT : hover ? 0xffc8d4de : MUTED);
            hits.add(new Hit(x, y, w, 24, () -> { tier = value; replay(); }));
        }
        int textY = y + 34;
        for (var line : WishHud30.font().split(net.minecraft.network.chat.Component.literal(description(selected)), SW)) {
            g.drawString(WishHud30.font(), line, SX, textY, MUTED, false);
            textY += 11;
        }
    }

    private void footer(GuiGraphics g, int ax, int ay) {
        g.fill(24, 430, 736, 431, 0x30eccb6a);
        button(g, 20, 442, 220, 30, "REPLAY PREVIEW", 0xff8eafc0, ax, ay, this::replay);
        button(g, 252, 442, 300, 30, "USE " + animationLabel(selected).toUpperCase(java.util.Locale.ROOT), GOLD, ax, ay, () -> {
            BackgroundClient39.draft.animation = selected;
            onClose();
        });
        button(g, 564, 442, 176, 30, "CANCEL", 0xff8eafc0, ax, ay, this::onClose);
    }

    private void button(GuiGraphics g, int x, int y, int w, int h, String text, int accent, int ax, int ay, Runnable run) {
        boolean hover = ax >= x && ax < x + w && ay >= y && ay < y + h;
        g.fill(x, y, x + w, y + h, hover ? 0xe01a2c44 : 0xd0101c2e);
        WishFrames.frame(g, WishFrames.Family.COMPACT, x, y, w, h, accent, hover ? .95f : .55f);
        AstralLoom.label(g, text, x + w / 2f, y + h / 2f - 4, 1f, hover ? 0xffffffff : accent, true);
        hits.add(new Hit(x, y, w, h, run));
    }
}
