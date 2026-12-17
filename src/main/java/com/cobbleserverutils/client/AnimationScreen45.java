package com.cobbleserverutils.client;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Local preview and banner-draft choice. Applying never pulls or grants rewards. */
public final class AnimationScreen45 extends net.minecraft.client.gui.screens.Screen implements NeonEditor {
    private static final int W = 760, H = 490;
    private static final int TEXT = NeonSkin.BODY, MUTED = NeonSkin.LABEL, DIM = NeonSkin.OFF;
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
            default -> "A printed foil pack tears open and its cards fly out, then turn over one by one. The pack matches the best reward. Pokemon get a foil card for their types with their IVs.";
        };
    }

    private static NeonSkin.Tone tone(String animation) {
        return switch (animation) {
            case "ASTRAL" -> NeonSkin.Tone.VIOLET;
            case "COSMIC" -> NeonSkin.Tone.ICE;
            case "CONSTELLATION" -> NeonSkin.Tone.MINT;
            default -> NeonSkin.Tone.GOLD;
        };
    }

    /** Whether the choice plays in the shared showcase: the Astral Loom, or Cosmic Capture. */
    private boolean astral() { return selected.equals(AstralLoom.ID) || selected.equals(AstralLoom.COSMIC) && !CosmicStage.unavailable; }

    private boolean anyTier() { return astral() || selected.equals("PACK"); }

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
        PackStage.close();
        PackOpening45.stop(audio);
        AstralLoom.stopPreview();
        audio.cues = 0;
        started = System.nanoTime();
    }

    private void choose(String animation) {
        selected = animation;
        // The older packs have no Common variant; the others do.
        if (!anyTier() && tier == 0) tier = 1;
        replay();
    }

    @Override
    public void onClose() {
        PackStage.close();
        PackOpening45.stop(audio);
        AstralLoom.stopPreview();
        net.minecraft.client.Minecraft.getInstance().setScreen(previous);
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (button != 0) return false;
        double cx = (x - ox) / scale, cy = (y - oy) / scale;
        for (Hit hit : List.copyOf(hits)) if (hit.has(cx, cy)) { hit.run.run(); GachaOptions.click(); return true; }
        return true;
    }

    // ------------------------------------------------------------------ render

    @Override
    public void render(GuiGraphics g, int mx, int my, float dt) {
        NeonSkin.backdrop(g, width, height);
        var p = g.pose();
        p.pushPose();
        try {
            p.translate(ox, oy, 0);
            p.scale((float) scale, (float) scale, 1);
            int ax = (int) ((mx - ox) / scale), ay = (int) ((my - oy) / scale);
            hits.clear();
            NeonSkin.panel(g, 0, 0, W, H);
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
        NeonSkin.title(g, "Pull animation", 22, 17, 1.6f);
        g.drawString(WishHud30.font(), "Choose how wishes on this banner are revealed. Previews never spend wishes.", 24, 44, MUTED, false);
        boolean hover = ax >= 628 && ax < 736 && ay >= 18 && ay < 42;
        NeonSkin.button(g, 628, 18, 108, 24, sound ? "SOUND: ON" : "SOUND: OFF", sound ? NeonSkin.Tone.MINT : NeonSkin.Tone.ICE, true, hover);
        hits.add(new Hit(628, 18, 108, 24, () -> {
            sound = !sound;
            if (!sound) { PackStage.close(); PackOpening45.stop(audio); AstralLoom.stopPreview(); }
        }));
        NeonSkin.rule(g, 24, 62, 712);
    }

    /** The animation cards: accent bar, name, a short line and tags for the banner's current and new animations. */
    private void list(GuiGraphics g, int ax, int ay) {
        List<String> choices = choices();
        int y = 74, gap = 8, h = Math.min(62, (274 - gap * (choices.size() - 1)) / choices.size());
        String current = availableAnimation(BackgroundClient39.draft.animation);
        for (String animation : choices) {
            int x = 20, w = 220;
            boolean on = selected.equals(animation), hover = ax >= x && ax < x + w && ay >= y && ay < y + h;
            NeonSkin.row(g, x, y, w, h, tone(animation), on || hover);
            AstralLoom.label(g, animationLabel(animation), x + 16, y + 10, 1f, on ? TEXT : tone(animation).color);
            String line = WishHud30.font().plainSubstrByWidth(description(animation), w - 30);
            if (h >= 44) g.drawString(WishHud30.font(), line + (line.length() < description(animation).length() ? "..." : ""), x + 16, y + 26, on ? MUTED : DIM, false);
            int tagX = x + w - 8;
            if (animation.equals(AstralLoom.COSMIC)) tagX = tag(g, tagX, y + h - 16, "NEW", NeonSkin.Tone.VIOLET.color);
            if (animation.equals(current)) tag(g, tagX, y + h - 16, "IN USE", NeonSkin.Tone.MINT.color);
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
        playStage(g);
        NeonSkin.banner(g, SX - 2, SY - 2, SW + 4, SH + 4);
    }

    private void playStage(GuiGraphics g) {
                g.fill(SX, SY, SX + SW, SY + SH, 0xff050a16);
        double t = (System.nanoTime() - started) / 1e9;
        if (astral()) {
            if (t > (selected.equals(AstralLoom.COSMIC) ? 14 : 9.5)) { replay(); t = 0; }
            AstralLoom.preview(g, SX, SY, SW, SH, t, tier, sound, sample(tier), selected);
            return;
        }
        if (selected.equals("PACK")) {
            card(g);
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
                if (sound && t < PackOpening45.duration(packTier)) {
                    PackOpening45.audio(audio, t, t >= 2.45, packTier, 5, selected);
                }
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

    private void card(GuiGraphics g) {
        var pose = g.pose();
        PackStage.prepare(g, this, started, tier, sound, scale * SW / 640);
        pose.pushPose();
        BackgroundClip43.begin(g, SX, SY, SW, SH);
        try {
            pose.translate(SX, SY, 0);
            pose.scale(SW / 640f, SH / 360f, 1);
            PackStage.preview(g);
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
        int first = anyTier() ? 0 : 1, count = 5 - first, gap = 6;
        int w = (SW - gap * (count - 1)) / count, y = SY + SH + 12;
        for (int i = 0; i < count; i++) {
            int value = first + i, x = SX + i * (w + gap);
            int color = 0xff000000 | AstralLoom.RGB[value];
            boolean on = tier == value, hover = ax >= x && ax < x + w && ay >= y && ay < y + 24;
            NeonSkin.Tone[] tones = {NeonSkin.Tone.MINT, NeonSkin.Tone.ICE, NeonSkin.Tone.VIOLET, NeonSkin.Tone.GOLD, NeonSkin.Tone.RED};
            NeonSkin.row(g, x, y, w, 24, tones[value], on || hover);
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
        NeonSkin.rule(g, 24, 430, 712);
        button(g, 20, 442, 220, 30, "REPLAY PREVIEW", NeonSkin.Tone.ICE, ax, ay, this::replay);
        button(g, 252, 442, 300, 30, "USE " + animationLabel(selected).toUpperCase(java.util.Locale.ROOT), NeonSkin.Tone.MINT, ax, ay, () -> {
            BackgroundClient39.draft.animation = selected;
            onClose();
        });
        button(g, 564, 442, 176, 30, "CANCEL", NeonSkin.Tone.RED, ax, ay, this::onClose);
    }

    private void button(GuiGraphics g, int x, int y, int w, int h, String text, NeonSkin.Tone tone, int ax, int ay, Runnable run) {
        boolean hover = ax >= x && ax < x + w && ay >= y && ay < y + h;
        NeonSkin.button(g, x, y, w, h, text, tone, true, hover);
        hits.add(new Hit(x, y, w, h, run));
    }
}

