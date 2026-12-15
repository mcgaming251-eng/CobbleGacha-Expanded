package com.cobbleserverutils.client;

import net.minecraft.client.gui.GuiGraphics;

/**
 * GPT's page effects for the Astral Loom, in canvas pixels: the cosmic stage (cosmic-stage.js), the energy orb, the
 * rarity celebration bursts, the switch sweep, the rarity light and the vignette.
 */
final class AstralFx {
    private AstralFx() {}

    static final double SHATTER = 3.21, SETTLE = 4.50;

    static double clamp(double v) { return Math.max(0, Math.min(1, v)); }
    static double smooth(double v) { double t = clamp(v); return t * t * (3 - 2 * t); }

    // ------------------------------------------------------------------ cosmic stage

    private static final double[][] STARS = new double[188][4];
    static {
        long seed = 837491;
        for (double[] star : STARS) {
            double[] r = new double[4];
            for (int k = 0; k < 4; k++) {
                seed = (seed * 1664525L + 1013904223L) & 0xffffffffL;
                r[k] = seed / 4294967296.0;
            }
            star[0] = r[0] * 2 * Math.PI;
            star[1] = Math.sqrt(r[1]) * .82 + .055;
            star[2] = r[2] * r[2];
            star[3] = r[3] * 2 * Math.PI;
        }
    }

    private static final float[] CLOUD = {0, 1, .42f, .42f, 1, 0};

    /**
     * Paints the stage behind everything. time is the opening's clock; finish eases from 0 to 1 over the 360 ms after
     * the opening hands over. The area covers x0..x1, y0..y1 of the canvas (the whole screen).
     */
    static void cosmos(GuiGraphics g, double ambient, double time, double finish, float x0, float y0, float x1, float y1, float alpha) {
        double width = x1 - x0, height = y1 - y0;
        double charge = smooth((time - .20) / 2.9) * (1 - finish);
        double progress = smooth((time - SHATTER) / (SETTLE - SHATTER));
        double arrival = progress + (1 - progress) * finish;
        double burstTime = (time - SHATTER) / 1.03;
        double pulse = smooth(burstTime / .17) * (1 - smooth((burstTime - .17) / .83)) * (1 - finish);
        double drift = Math.sin(ambient * .24);
        double centerX = x0 + width * .50, centerY = y0 + height * (.48 + .075 * arrival);

        AstralGfx.begin(g, false);
        AstralGfx.rect(x0, y0, x1, y1, AstralGfx.argb(0x080d21, alpha));
        AstralGfx.end();
        double zoom = 1.10 + .11 * charge * (1 - arrival);
        float nebula = (float) (.79 + .21 * arrival) * alpha;
        float nx = (float) (centerX - width * zoom / 2 + width * .017 * drift);
        float ny = (float) (y0 + height * (1 - zoom) / 2 + height * .018 * Math.sin(ambient * .19));
        AstralGfx.texture(g, AstralLoom.tex("sky"), nx, ny, (float) (width * zoom), (float) (height * zoom), 0xffffff, nebula, false);

        AstralGfx.begin(g, true);
        cloud(x0 + width * (.23 + .025 * drift), y0 + height * (.25 + .08 * arrival), width * .66, height * .51, 0x2065be,
                .25 + .20 * charge * (1 - arrival), alpha);
        cloud(x0 + width * (.73 - .03 * drift), y0 + height * (.73 - .10 * arrival), width * .58, height * .49, 0x6c33ac,
                .19 + .21 * charge * (1 - arrival) + .16 * arrival, alpha);
        cloud(x0 + width * .65, y0 + height * .22, width * .54, height * .35, 0x218ea0, .25 * arrival, alpha);
        cloud(centerX, centerY, width * .46, height * .64, 0x9d54ab, .49 * pulse, alpha);

        float px = (float) Math.max(.75, height / 540);
        for (double[] star : STARS) {
            double angularDrift = star[0] + drift * .11 * (.24 + star[2]) + (1 - arrival) * charge * .10;
            double distance = star[1] * (1 - .19 * charge * (1 - arrival) + .15 * pulse * star[2]);
            float x = (float) (centerX + Math.cos(angularDrift) * distance * width * .88);
            float y = (float) (centerY + Math.sin(angularDrift) * distance * height * .87);
            double shimmer = .74 + .26 * Math.sin(ambient * (.8 + star[2]) + star[3]);
            float opacity = (float) ((.18 + .61 * star[2]) * shimmer) * alpha;
            float radius = (float) (.43 + star[2] * 1.05) * px;
            AstralGfx.disc(x, y, radius, AstralGfx.argb(0xbcdaff, opacity), 8);
            if (pulse > .02 && star[2] > .48) {
                AstralGfx.segment(x, y, (float) (x + (x - centerX) * .12 * pulse), (float) (y + (y - centerY) * .12 * pulse),
                        radius * 1.3f, AstralGfx.argb(0xb5c0ff, (float) (opacity * pulse * .44)));
            }
        }
        AstralGfx.end();
    }

    private static void cloud(double x, double y, double rx, double ry, int rgb, double strength, float alpha) {
        if (strength <= 0) return;
        AstralGfx.radial((float) x, (float) y, (float) rx, (float) ry, rgb, (float) strength * alpha, CLOUD, 48);
    }

    /** The page's vignette: darker on the left behind the reward name, a little on the right. */
    static void vignette(GuiGraphics g, float x0, float y0, float x1, float y1, boolean summary) {
        AstralGfx.begin(g, false);
        if (summary) {
            AstralGfx.rect(x0, y0, x1, y1, 0xa8080e22);
        } else {
            float w = x1 - x0;
            AstralGfx.hgrad(x0, y0, x0 + w * .37f, y1, 0x79070d1f, 0x00070d1f);
            AstralGfx.hgrad(x0 + w * .80f, y0, x1, y1, 0x00080e1c, 0x36080e1c);
        }
        AstralGfx.end();
    }

    // ------------------------------------------------------------------ energy orb

    /** Orb state from showcase.js's updateOrb and clearOrb. */
    static final class Orb {
        double body, size = .18, rise = .42, gather, head, width = .21, phase;
        int color = 0xff596f;
        long dissolveAt;
        double dissolveMs = 600;
        boolean visible;
    }

    static void orbAt(Orb orb, double time) {
        double phase = Math.min(1, (time - 3.27) / (3.88 - 3.27));
        orb.visible = true;
        orb.phase = phase;
        orb.body = smooth((phase - .23) / .72);
        orb.gather = smooth(phase / .20) * (1 - smooth((phase - .58) / .42));
        orb.size = .18 + .82 * orb.body;
        orb.rise = .42 * (1 - orb.body);
        orb.head = smooth(phase) * 1.18;
        orb.width = .13 + .18 * orb.gather;
    }

    /** Draws the orb centred at 50% / 43% of the stage, 13% wide. */
    static void orb(GuiGraphics g, Orb orb, long now) {
        if (!orb.visible) return;
        float box = 960 * .13f, cx = 480, cy = 540 * .43f;
        float opacity = 1, scale = 1, shift = 0;
        if (orb.dissolveAt != 0) {
            double p = clamp((now - orb.dissolveAt) / 1e6 / orb.dissolveMs);
            if (p >= 1) { orb.visible = false; return; }
            double e = bezier(.42, 0, .58, 1, p);
            if (e < .24) {
                double k = e / .24;
                opacity = (float) (1 - .28 * k); scale = (float) (1 + .24 * k); shift = (float) (.07 * k);
            } else {
                double k = (e - .24) / .76;
                opacity = (float) (.72 * (1 - k)); scale = (float) (1.24 - .90 * k); shift = (float) (.07 + .62 * k);
            }
        }
        var pose = g.pose();
        pose.pushPose();
        try {
            pose.translate(cx, cy + shift * box, 0);
            pose.scale(scale, scale, 1);
            double seconds = now / 1e9;
            // GPT's orb exactly as his CSS draws it: layers captured from showcase.css on black, screen-blended.
            float px = box / 250f;
            String colour = orbColour(orb.color);
            if (orb.gather > 0) {
                int step = (int) Math.round(AstralFx.clamp(orb.phase) * 39);
                float size = 680 * px, lift = (float) (orb.rise * box * 2.48f);
                AstralGfx.textureScreen(g, AstralLoom.tex(String.format(java.util.Locale.ROOT, "orb/gather_%02d", step)),
                        -size / 2, -size / 2 + lift, size, size, (float) (orb.gather * .88 * opacity));
            }
            if (orb.body <= 0) return;
            float rise = (float) (orb.rise * box);
            // orb-float: translateY(-8%) at the middle of each 1.7 s ease-in-out cycle.
            double cycle = seconds / 1.7 % 1, wave = cycle < .5 ? cycle * 2 : (1 - cycle) * 2;
            float bob = (float) (-.08 * box * bezier(.42, 0, .58, 1, wave));
            pose.translate(0, rise + bob, 0);
            float s = (float) orb.size;
            pose.scale(s, s, 1);
            float a = (float) orb.body * opacity;
            float base = 420 * px, ring = 280 * px;
            AstralGfx.textureScreen(g, AstralLoom.tex("orb/base_" + colour), -base / 2, -base / 2, base, base, a);
            for (int i = 0; i < 2; i++) {
                double turn = i == 0 ? -24 + 360 * (seconds / 1.15 % 1) : -24 - 360 * (seconds / 1.45 % 1);
                pose.pushPose();
                pose.mulPose(com.mojang.math.Axis.ZP.rotationDegrees((float) turn));
                AstralGfx.textureScreen(g, AstralLoom.tex("orb/" + (i == 0 ? "a_" : "b_") + colour), -ring / 2, -ring / 2, ring, ring, a);
                pose.popPose();
            }
        } finally {
            pose.popPose();
        }
    }

    /** The captured colour set for an orb colour: the opening's default, or a rarity's once it morphs. */
    private static String orbColour(int rgb) {
        return switch (rgb & 0xffffff) {
            case 0xb0b0b0 -> "common";
            case 0x4fd0e0 -> "rare";
            case 0xd070f0 -> "epic";
            case 0xffc93c -> "ultra";
            case 0xff5566 -> "legendary";
            default -> "default";
        };
    }

    // ------------------------------------------------------------------ celebration

    /** Epic (1), Ultra (2) and Legendary (3) first-reveal bursts, centred on the stage. */
    static void celebrate(GuiGraphics g, int level, int tint, double t) {
        if (level <= 0 || t >= 1 || t < 0) return;
        float unit = 540, cx = 480, cy = 270;
        double energy = smooth(t / .16) * (1 - smooth((t - .48) / .52));
        AstralGfx.begin(g, true);
        if (level == 3) {
            double focus = smooth(t / .24);
            float alpha = (float) (.85 * Math.sin(Math.PI * focus));
            float r = (float) (.40 - .33 * focus) * unit;
            int n = 96;
            float[] xs = new float[n + 1], ys = new float[n + 1];
            for (int i = 0; i <= n; i++) { xs[i] = cx + (float) Math.cos(i * Math.PI * 2 / n) * r; ys[i] = cy + (float) Math.sin(i * Math.PI * 2 / n) * r; }
            AstralGfx.glowLine(xs, ys, n + 1, .0022f * unit, .014f * unit, tint, alpha);
        }
        if (level >= 2) {
            for (int side : new int[] {-1, 1}) {
                float[] xs = new float[53], ys = new float[53];
                int count = 0;
                for (int j = 0; j <= 52; j++) {
                    double p = t * 1.30 - j / 100.0;
                    if (p < 0 || p > 1) continue;
                    xs[count] = cx + (float) (side * (.23 + .12 * Math.sin(p * Math.PI)) * Math.cos(p * 4.5)) * unit;
                    ys[count] = cy + (float) (.25 - p * .65) * unit;
                    count++;
                }
                if (count > 1) AstralGfx.glowLine(xs, ys, count, .0022f * unit, .014f * unit, tint, (float) (energy * .68));
            }
        }
        int count = 10 + level * 6;
        for (int i = 0; i < count; i++) {
            double cycle = (t - (level == 3 ? .21 : .05) - (i % 5) * .03) / .63;
            if (cycle <= 0 || cycle >= 1) continue;
            double a = i * 2.39996;
            double radius = .11 + (.19 + .15 * (i % 4) / 3.0 + .06 * level) * (1 - Math.pow(1 - cycle, 3));
            float x = cx + (float) (Math.cos(a) * radius * 1.25) * unit;
            float y = cy + (float) (Math.sin(a) * radius * .78 + .09 - .14 * cycle) * unit;
            float size = (float) ((.003 + .002 * (i % 4)) * Math.sin(Math.PI * cycle)) * unit;
            int color = AstralGfx.argb(i % 3 != 0 ? tint : 0xfff6d8, (float) (Math.sin(Math.PI * cycle) * .95));
            // Eight-point star, stretched vertically.
            for (int j = 0; j < 8; j++) {
                double a0 = j * Math.PI / 4, a1 = (j + 1) * Math.PI / 4;
                float r0 = j % 2 == 1 ? size * .31f : size, r1 = (j + 1) % 2 == 1 ? size * .31f : size;
                AstralGfx.tri(x, y, color, x + (float) Math.cos(a0) * r0, y + (float) Math.sin(a0) * r0 * 1.6f, color,
                        x + (float) Math.cos(a1) * r1, y + (float) Math.sin(a1) * r1 * 1.6f, color);
            }
            AstralGfx.radial(x, y, size * 2.2f, size * 2.2f * 1.3f, i % 3 != 0 ? tint : 0xfff6d8, (float) (Math.sin(Math.PI * cycle) * .35), new float[] {0, 1, 1, 0}, 12);
        }
        AstralGfx.end();
    }

    // ------------------------------------------------------------------ switch sweep and rarity light

    private static final float[] LINEAR = {0, 1, 1, 0};

    /** The light that sweeps across the deck as a reward arrives. p runs 0 to 1 over 520 ms. */
    static void sweep(GuiGraphics g, int accent, double clarity, int direction, double p) {
        if (p < 0 || p >= 1) return;
        double e = easeOut(p);
        double opacity = e < .29 ? clarity * e / .29 : clarity * (1 - (e - .29) / .71);
        double sx = .48 + (1.18 - .48) * e, sy = .68 + (1 - .68) * e;
        double tx = direction * 7 + (direction * -3 - direction * 7) * e, ty = 5 + (-9 - 5) * e;
        float left = 96, top = 118.8f, w = 768, h = 367.2f;
        float cx = (float) (left + w / 2 + tx / 100 * w), cy = (float) (top + h / 2 + ty / 100 * h);
        var pose = g.pose();
        pose.pushPose();
        try {
            pose.translate(cx, cy, 0);
            pose.scale((float) sx, (float) sy, 1);
            float ox = 0, oy = h * (.67f - .5f), oy2 = h * (.66f - .5f);
            AstralGfx.begin(g, true);
            AstralGfx.radial(ox, oy2, w * .35f, h * .43f, accent, (float) (opacity * .30), LINEAR, 48);
            AstralGfx.radial(ox, oy, w * .49f, h * .16f, accent, (float) (opacity * .37), LINEAR, 48);
            AstralGfx.radial(ox, oy, w * .48f, h * .02f, AstralGfx.mix(accent, 0xffffff, .68), (float) (opacity * 1), LINEAR, 48);
            AstralGfx.end();
        } finally {
            pose.popPose();
        }
    }

    /** CSS ease-out: cubic-bezier(0, 0, .58, 1). */
    static double easeOut(double x) { return bezier(0, 0, .58, 1, x); }

    /** Solves a CSS cubic-bezier timing function. */
    static double bezier(double x1, double y1, double x2, double y2, double x) {
        if (x <= 0) return 0;
        if (x >= 1) return 1;
        double lo = 0, hi = 1, t = x;
        for (int i = 0; i < 24; i++) {
            t = (lo + hi) / 2;
            double u = 1 - t, bx = 3 * u * u * t * x1 + 3 * u * t * t * x2 + t * t * t;
            if (bx < x) lo = t; else hi = t;
        }
        double u = 1 - t;
        return 3 * u * u * t * y1 + 3 * u * t * t * y2 + t * t * t;
    }

    /** The soft rarity pool above the deck. */
    static void rarityLight(GuiGraphics g, float gx, float gy, int accent, float alpha) {
        float w = 960 * .43f, h = 540 * .32f;
        float left = gx - w / 2, top = gy - h * .72f;
        float cx = left + w / 2, cy = top + h * .66f;
        AstralGfx.begin(g, true);
        AstralGfx.radial(cx, cy, w * .5f * 1.414f, h * .66f * 1.414f, accent, .25f * alpha, new float[] {0, 1, .69f, 0}, 48);
        AstralGfx.end();
    }
}
