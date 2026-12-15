package com.cobbleserverutils.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;

/** A living six-sided stat chart, like the one in the Pokemon games, and the soft shapes it is drawn with. */
final class StatRadar {
    /**
     * One corner, clockwise from the top: its name, the number under it and a smaller note beside that number, and how
     * far out it reaches from 0 to 1, plain and with whatever is added to it.
     */
    record Axis(String name, String value, String note, int color, double base, double full) {}

    private static final int SIDES = 6, GREEN = 0xff8fe0a0;
    private static final double[] COS = new double[SIDES], SIN = new double[SIDES];
    static {
        for (int i = 0; i < SIDES; i++) {
            COS[i] = Math.cos(Math.toRadians(60 * i - 90));
            SIN[i] = Math.sin(Math.toRadians(60 * i - 90));
        }
    }

    private StatRadar() {}

    /** Which corner the pointer is nearest, or -1 away from the chart. */
    static int at(int cx, int cy, int radius, int mx, int my) {
        double x = mx - cx, y = my - cy, distance = Math.hypot(x, y);
        if (distance < 7 || distance > radius + 34) return -1;
        return Math.floorMod((int) Math.round((Math.toDegrees(Math.atan2(y, x)) + 90) / 60), SIDES);
    }

    /** age is milliseconds since the page opened; heat is how lit each corner is, from 0 to 1. */
    static void draw(GuiGraphics g, Axis[] axes, int cx, int cy, int radius, int edge, long age, float[] heat) {
        boolean still = CosmicStage.still();
        double t = CelestialSkin31.clock(), open = still ? 1 : ease(age / 420.0);
        double breathe = still ? .5 : .5 + .5 * Math.sin(t * 1.7);
        CelestialSkin31.texture(g, "light_01", cx - radius * 1.5f, cy - radius * 1.5f, radius * 3, radius * 3, (float) (open * (.16 + .08 * breathe)), edge & 0xffffff, still ? 0 : (float) (t * .12));

        // The web: a dark board, rings spreading out from the middle, and the spokes.
        float board = (float) (radius * open);
        for (int i = 0; i < SIDES; i++) {
            int n = (i + 1) % SIDES;
            triangle(g, cx, cy, 0xd0142a3e, x(cx, board, i), y(cy, board, i), 0xd0081522, x(cx, board, n), y(cy, board, n), 0xd0081522);
        }
        for (int ring = 1; ring <= 4; ring++) {
            float r = board * ring / 4;
            // A ripple of light runs outward through the rings.
            double glow = still ? 0 : Math.max(0, 1 - Math.abs((t * .55 % 1) * 5.5 - ring) * 1.4);
            int color = ring == 4 ? alpha(edge, 190) : mix(0x5a6d93ad, alpha(edge, 200), glow);
            for (int i = 0; i < SIDES; i++) line(g, x(cx, r, i), y(cy, r, i), x(cx, r, i + 1), y(cy, r, i + 1), ring == 4 ? 1.1f : .6f, color, color);
        }
        for (int i = 0; i < SIDES; i++)
            line(g, cx, cy, x(cx, board, i), y(cy, board, i), .5f + heat[i] * .7f, 0x306d93ad, mix(0x706d93ad, alpha(axes[i].color, 255), heat[i]));
        if (!still) sweep(g, cx, cy, board, t * 42 % 360, edge);

        float[] base = new float[SIDES], full = new float[SIDES];
        boolean added = false;
        for (int i = 0; i < SIDES; i++) {
            // Each corner springs out a little after the one before it.
            double grow = still ? 1 : spring((age - 180 - i * 70) / 620.0), stir = still ? 1 : 1 + .012 * Math.sin(t * 2.3 + i * 1.9);
            base[i] = (float) (radius * grow * stir * (.05 + .95 * clamp(axes[i].base)));
            full[i] = (float) (radius * grow * stir * (.05 + .95 * clamp(axes[i].full)));
            added |= Math.abs(full[i] - base[i]) > .5;
        }
        if (added) {
            for (int i = 0; i < SIDES; i++) {
                int n = (i + 1) % SIDES;
                triangle(g, cx, cy, alpha(GREEN, 20), x(cx, full[i], i), y(cy, full[i], i), alpha(GREEN, 105), x(cx, full[n], n), y(cy, full[n], n), alpha(GREEN, 105));
            }
            for (int i = 0; i < SIDES; i++) line(g, x(cx, full[i], i), y(cy, full[i], i), x(cx, full[(i + 1) % SIDES], i + 1), y(cy, full[(i + 1) % SIDES], i + 1), .9f, GREEN, GREEN);
        }
        for (int i = 0; i < SIDES; i++) {
            int n = (i + 1) % SIDES;
            int here = alpha(axes[i].color, (int) (135 + 35 * breathe + 70 * heat[i])), next = alpha(axes[n].color, (int) (135 + 35 * breathe + 70 * heat[n]));
            triangle(g, cx, cy, alpha(mix(axes[i].color, axes[n].color, .5), 60), x(cx, base[i], i), y(cy, base[i], i), here, x(cx, base[n], n), y(cy, base[n], n), next);
        }
        for (int i = 0; i < SIDES; i++) {
            int n = (i + 1) % SIDES, here = mix(axes[i].color, 0xffffffff, .35), next = mix(axes[n].color, 0xffffffff, .35);
            line(g, x(cx, base[i], i), y(cy, base[i], i), x(cx, base[n], n), y(cy, base[n], n), 1, here, next);
        }
        g.flush();

        var font = WishHud30.font();
        for (int i = 0; i < SIDES; i++) {
            float tip = Math.max(base[i], full[i]), px = x(cx, tip, i), py = y(cy, tip, i), halo = 15 + 13 * heat[i] + (float) (still ? 0 : 3 * Math.sin(t * 3 + i));
            CelestialSkin31.texture(g, "light_01", px - halo / 2, py - halo / 2, halo, halo, .55f + .4f * heat[i], axes[i].color & 0xffffff, 0);
            float dot = 2.1f + 1.5f * heat[i];
            quad(g, px, py - dot, 0xffffffff, px - dot, py, axes[i].color, px, py + dot, axes[i].color, px + dot, py, axes[i].color);
            double shown = still ? 1 : ease((age - 260 - i * 70) / 380.0);
            if (shown < .08) continue;
            int wide = font.width(axes[i].value) + (axes[i].note.isEmpty() ? 0 : font.width(" " + axes[i].note));
            int lx = (int) Math.round(cx + COS[i] * (radius + 8)), ly = (int) Math.round(cy + SIN[i] * radius);
            int nameX, valueX, top;
            if (i % 3 == 0) {
                nameX = lx - font.width(axes[i].name) / 2;
                valueX = lx - wide / 2;
                top = i == 0 ? ly - 24 : ly + 6;
            } else {
                boolean right = i < 3;
                nameX = right ? lx : lx - font.width(axes[i].name);
                valueX = right ? lx : lx - wide;
                top = ly - 10;
            }
            int strength = (int) (255 * shown);
            WishHud30.text(g, axes[i].name, nameX, top, alpha(mix(WishHud30.MUTED, axes[i].color, .35 + .65 * heat[i]), strength));
            WishHud30.text(g, axes[i].value, valueX, top + 10, alpha(WishHud30.INK, strength));
            if (!axes[i].note.isEmpty()) WishHud30.text(g, axes[i].note, valueX + font.width(axes[i].value + " "), top + 10, alpha(axes[i].note.startsWith("+") ? GREEN : WishHud30.GOLD, strength));
        }
    }

    /** A beam of light turning around the web. */
    private static void sweep(GuiGraphics g, int cx, int cy, float radius, double angle, int color) {
        int steps = 9;
        for (int i = 0; i < steps; i++) {
            double from = angle - i * 6, to = from - 6;
            float a = rim(radius, from), b = rim(radius, to);
            triangle(g, cx, cy, 0, cx + a * cos(from), cy + a * sin(from), alpha(color, 78 * (steps - i) / steps), cx + b * cos(to), cy + b * sin(to), alpha(color, 78 * (steps - i - 1) / steps));
        }
    }

    /** How far out the web's edge is in a direction counted from the top. */
    private static float rim(float radius, double angle) {
        return (float) (radius * Math.cos(Math.toRadians(30)) / Math.cos(Math.toRadians(((angle % 60) + 60) % 60 - 30)));
    }

    private static float cos(double angle) { return (float) Math.cos(Math.toRadians(angle - 90)); }
    private static float sin(double angle) { return (float) Math.sin(Math.toRadians(angle - 90)); }
    private static float x(int cx, float r, int side) { return (float) (cx + COS[side % SIDES] * r); }
    private static float y(int cy, float r, int side) { return (float) (cy + SIN[side % SIDES] * r); }

    // ------------------------------------------------------------------ timing and colours

    static double clamp(double value) { return Math.max(0, Math.min(1, value)); }
    static double ease(double share) { double left = 1 - clamp(share); return 1 - left * left * left; }
    /** Ease that shoots a little past the end and settles back. */
    static double spring(double share) { double left = clamp(share) - 1; return 1 + 2.5 * left * left * left + 1.5 * left * left; }
    static int alpha(int color, int alpha) { return Math.max(0, Math.min(255, alpha)) << 24 | color & 0xffffff; }
    static int mix(int from, int to, double share) {
        int out = 0;
        for (int shift = 0; shift < 32; shift += 8) {
            int a = from >>> shift & 255, b = to >>> shift & 255;
            out |= (int) Math.round(a + (b - a) * clamp(share)) << shift;
        }
        return out;
    }

    // ------------------------------------------------------------------ shapes

    /** A flat ring seen at an angle, with bright dashes running around it. */
    static void platform(GuiGraphics g, float cx, float cy, float rx, float ry, int color, double turn, double strength) {
        int steps = 60;
        for (int i = 0; i < steps; i++) {
            double a = Math.PI * 2 * i / steps, b = Math.PI * 2 * (i + 1) / steps;
            double dash = .25 + .75 * Math.pow(.5 + .5 * Math.sin((a - turn) * 3), 3);
            int c = alpha(color, (int) (200 * strength * dash));
            line(g, (float) (cx + Math.cos(a) * rx), (float) (cy + Math.sin(a) * ry), (float) (cx + Math.cos(b) * rx), (float) (cy + Math.sin(b) * ry), .7f, c, c);
        }
    }

    /** A line with softened sides, since the menu itself is drawn without smoothing. */
    static void line(GuiGraphics g, float x0, float y0, float x1, float y1, float half, int c0, int c1) {
        float dx = x1 - x0, dy = y1 - y0, length = (float) Math.sqrt(dx * dx + dy * dy);
        if (length < .01f) return;
        float nx = -dy / length, ny = dx / length, out = half + .7f;
        quad(g, x0 + nx * half, y0 + ny * half, c0, x1 + nx * half, y1 + ny * half, c1, x1 - nx * half, y1 - ny * half, c1, x0 - nx * half, y0 - ny * half, c0);
        for (int side = -1; side <= 1; side += 2)
            quad(g, x0 + nx * half * side, y0 + ny * half * side, c0, x1 + nx * half * side, y1 + ny * half * side, c1,
                    x1 + nx * out * side, y1 + ny * out * side, c1 & 0xffffff, x0 + nx * out * side, y0 + ny * out * side, c0 & 0xffffff);
    }

    static void triangle(GuiGraphics g, float x0, float y0, int c0, float x1, float y1, int c1, float x2, float y2, int c2) {
        quad(g, x0, y0, c0, x1, y1, c1, x2, y2, c2, x2, y2, c2);
    }

    /** Any four corners in order, each with its own colour. */
    static void quad(GuiGraphics g, float x0, float y0, int c0, float x1, float y1, int c1, float x2, float y2, int c2, float x3, float y3, int c3) {
        var matrix = g.pose().last().pose();
        var buffer = g.bufferSource().getBuffer(RenderType.gui());
        double turn = (x1 - x0) * (y2 - y0) - (x2 - x0) * (y1 - y0) + (x2 - x0) * (y3 - y0) - (x3 - x0) * (y2 - y0);
        buffer.addVertex(matrix, x0, y0, 0).setColor(c0);
        if (turn > 0) {
            // The menu only draws shapes that wind the other way round.
            buffer.addVertex(matrix, x3, y3, 0).setColor(c3);
            buffer.addVertex(matrix, x2, y2, 0).setColor(c2);
            buffer.addVertex(matrix, x1, y1, 0).setColor(c1);
        } else {
            buffer.addVertex(matrix, x1, y1, 0).setColor(c1);
            buffer.addVertex(matrix, x2, y2, 0).setColor(c2);
            buffer.addVertex(matrix, x3, y3, 0).setColor(c3);
        }
    }
}
