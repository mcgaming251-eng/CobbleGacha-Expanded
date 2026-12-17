package com.cobbleserverutils.client;

import static com.cobbleserverutils.client.BannerPen.flat;
import static com.cobbleserverutils.client.BannerPen.grad;
import static java.lang.Math.PI;
import static java.lang.Math.cos;
import static java.lang.Math.pow;
import static java.lang.Math.sin;

import com.cobbleserverutils.client.BannerPen.Fill;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * GPT's thirty redrawn banners, each drawn from coordinates and moving in a loop of six seconds. This follows its
 * scenes.js step by step, down to the order in which the random numbers are taken, so that both show the same picture.
 */
class BannerScenes {
    private record Design(String style, int left, int middle, int right, int one, int two) {}

    private static final Map<String, Design> DESIGNS = new LinkedHashMap<>();
    static final double W = 952, H = 208, T = PI * 2;

    static {
        add("creation_reality", "fold", 0x050e22, 0x26155e, 0x270858, 0x5ebdff, 0xc471ff);
        add("crown_tundra", "moon", 0x0d0d39, 0x573aa0, 0x241456, 0xaa8aff, 0xf3bfff);
        add("crowned_eternity", "shard", 0x001533, 0x322085, 0x44001e, 0x168cff, 0xff153c);
        add("dragon", "wing", 0x030826, 0x451249, 0x740321, 0x656eff, 0xff432c);
        add("arcane_clash", "arc", 0x210438, 0x9a318e, 0x053f87, 0xff50ec, 0x41e4ff);
        add("aura_of_life_ruin", "iris", 0x001b5c, 0x070f1c, 0x530411, 0x2685ff, 0xff273e);
        add("cosmic_seed", "compass", 0x060f4c, 0x60458e, 0x74175a, 0x7dafff, 0xffd87b);
        add("dreams_and_nightmares", "eclipse", 0x120d21, 0x302050, 0x7956a1, 0xa588d7, 0xe3baff);
        add("eclipse_of_light", "solar", 0x402046, 0x27147c, 0x120631, 0xffbe52, 0xb779ff);
        add("eon_duality", "arc", 0x994420, 0x544067, 0x0b2462, 0xffb261, 0x74cbff);
        add("genetic_origins", "helix", 0x00427c, 0x994395, 0x420d57, 0x21ecff, 0xff54ea);
        add("island_guardians", "leaf", 0x053938, 0x3a896a, 0xd6b531, 0x6cf4c7, 0xffee70);
        add("isle_of_armor", "forge", 0x160e09, 0x674016, 0x8a2409, 0xffca6e, 0xff8236);
        add("lake_guardians", "lake", 0x0a408c, 0xd29238, 0xcd6414, 0x88edff, 0xfff79a);
        add("legends_of_towers", "aurora", 0x744d54, 0xb4bcd7, 0x2157a0, 0xffd279, 0x6bfafa);
        add("mask_and_malice", "iris", 0xe6630a, 0x984474, 0x024c51, 0xffef5f, 0x22f5ce);
        add("null_protocol", "gates", 0x260852, 0xb438ba, 0x033179, 0xd476ff, 0x48d8ff);
        add("origin_of_all", "compass", 0x083957, 0x527768, 0xd79624, 0x6bc7e7, 0xffe687);
        add("paradox_horizon", "shard", 0x85220f, 0x422a86, 0x08269a, 0xff842e, 0x38caff);
        add("primal_tempest", "wing", 0x062635, 0x392247, 0x8d350f, 0x45ccec, 0xff9948);
        add("regi_legends", "storm", 0x01466b, 0x349eb4, 0x713276, 0x5ffbff, 0xffa2cc);
        add("roar_of_johto", "wing", 0x740a17, 0x5c214c, 0x0a1340, 0xff7839, 0x889dff);
        add("stars_beyond", "gates", 0x2d1049, 0x442788, 0x0a4973, 0xf34fed, 0x6ad8ff);
        add("starter", "leaf", 0xc39110, 0x8aaf2d, 0x00544a, 0xfff278, 0x88ff80);
        add("super_duper", "arc", 0x316a67, 0x875d79, 0x0d3654, 0xefff98, 0xff8fba);
        add("swords_of_justice", "solar", 0x0d8cd4, 0xcf9f61, 0xfb9618, 0x94e4ff, 0xfff5b2);
        add("tempest_incarnate", "storm", 0x061147, 0x1d447b, 0x68532f, 0x549cff, 0xffcb69);
        add("treasures_of_ruin", "wing", 0x600e20, 0x462137, 0x0d092e, 0xff9655, 0xa192ff);
        add("truth_ideals", "helix", 0x070e35, 0x3c3d81, 0x942307, 0x6f97ff, 0xff8931);
        add("wings_of_kanto", "iris", 0xb17217, 0x554a80, 0x003581, 0xffed68, 0x6bdcff);
        // The banner that is always there, new ones without a picture, and the two collections the gacha modes make.
        add("standard", "isles", 0x0b1d48, 0x3c58a8, 0x5a2a6e, 0xffe0a0, 0x9ae4ff);
        add("companion_collection", "petals", 0x2c0e44, 0x8a3c80, 0x14305c, 0xffb4dc, 0xffe8b4);
        add("supply_collection", "cave", 0x160c34, 0x40286c, 0x0c3048, 0xc89aff, 0x7ce8ff);
        BannerSetScenes.addAll();
    }

    static void add(String id, String style, int left, int middle, int right, int one, int two) {
        DESIGNS.put(id, new Design(style, left, middle, right, one, two));
    }

    static Iterable<String> ids() { return DESIGNS.keySet(); }

    final BannerPen pen;
    final String id, style;
    /** The sky's three colours, then the scene's two lights. */
    final int L, M, R, A, B;
    /** How far the loop is, from 0 to 1, and the same as an angle. */
    final double F, t;
    private int seed = 1;

    static void draw(BannerPen pen, String id, double time) {
        (BannerSetScenes.has(DESIGNS.get(id).style) ? new BannerSetScenes(pen, id, time) : new BannerScenes(pen, id, time)).scene();
    }

    BannerScenes(BannerPen pen, String id, double time) {
        var design = DESIGNS.get(id);
        this.pen = pen;
        this.id = id;
        style = design.style;
        L = design.left; M = design.middle; R = design.right; A = design.one; B = design.two;
        F = time - Math.floor(time);
        t = T * F;
        for (char letter : id.toCharArray()) seed = seed * 37 + letter;
    }

    double rand() {
        seed = seed * 1664525 + 1013904223;
        return Integer.toUnsignedLong(seed) / 4294967296d;
    }

    static int full(int rgb) { return 0xff000000 | rgb; }
    static int with(int alpha, int rgb) { return alpha << 24 | rgb; }

    // ------------------------------------------------------------------ small shapes

    void path(int argb, double... p) { pen.fill(p, flat(argb)); }
    void path(Fill fill, double... p) { pen.fill(p, fill); }
    void line(double w, int argb, double... p) { pen.stroke(p, w, flat(argb)); }
    void line(double w, Fill fill, double... p) { pen.stroke(p, w, fill); }
    void circ(double x, double y, double r, int argb) { pen.circle(x, y, r, flat(argb)); }
    void fog(double x, double y, double r, int rgb, double opacity, double aspect) { pen.fog(x, y, r, rgb, opacity, aspect); }
    void arc(double x, double y, double r, double start, double end, int argb, double w) { pen.stroke(BannerPen.bend(x, y, r, start, end), w, flat(argb)); }

    void star(double x, double y, double r, int rgb) {
        if (r < .2) return;
        fog(x, y, 5 * r, rgb, .43, 1);
        pen.fan(x, y, new double[] {x - r, y, x - r * .18, y - r * .18, x, y - r * 1.4, x + r * .18, y - r * .18, x + r, y, x + r * .18, y + r * .18, x, y + r * 1.4,
                x - r * .18, y + r * .18}, flat(0xfffffaff));
    }

    void clock(double x, double y, double r, int rgb, int dir) {
        pen.save();
        pen.translate(x, y);
        pen.scale(1, .98);
        for (int j = 0; j < 3; j++) {
            double a = t * dir * (j == 1 ? -1 : 1) + j * 1.9, q = r * (.59 + .205 * j);
            arc(0, 0, q, 0, T, with(0x66, rgb), .8);
            if (j == 1) for (double at = 0, round = T * (q + 4); at < round; at += 5) arc(0, 0, q + 4, at / (q + 4), Math.min(at + 1, round) / (q + 4), with(0x88, rgb), 2);
            for (int k = 0; k < 3; k++) {
                double b = a + k * T / 3, u = q * cos(b), v = q * sin(b);
                arc(0, 0, q, b, b + .46, with(0x95, rgb), 1.35);
                if (j == 2) star(u, v, 2.7, rgb);
                else {
                    circ(u, v, 2.2, full(rgb));
                    circ(u, v, 1.1, 0xfffff7ef);
                }
            }
        }
        pen.restore();
    }

    private void dust(int n, boolean snow) {
        for (int i = 0; i < n; i++) {
            double x = rand() * W, y = rand() * H, z = rand(), a = rand() * T, flick = .55 + .44 * cos(t * (1 + i % 3) + a);
            if (snow) {
                x += 12 * sin(a + t) + 5 * sin(t * 2 + a);
                y = (y + H * F * (1 + i % 2)) % H;
            }
            pen.alpha = flick * (.34 + .62 * z);
            if (!snow && i % 11 == 0) star(x, y, 1 + 1.9 * z, i % 2 != 0 ? A : B);
            else circ(x, y, .27 + z * (snow ? 1.42 : .76), 0xfffffbff);
        }
        pen.alpha = 1;
    }

    void streak(double x, double y, double dx, double dy, double f, int rgb) {
        double u = x + dx * f, v = y + dy * f;
        pen.save();
        pen.alpha = pow(sin(PI * f), 2);
        line(1, grad(u - dx * .33, v - dy * .33, u, v, with(0, rgb), full(rgb), 0xffffffff), u - dx * .33, v - dy * .33, u, v);
        star(u, v, 2.2, rgb);
        pen.restore();
    }

    void ridge(double y, double amplitude, int argb, double phase) {
        double[] top = new double[98], ground = new double[98];
        for (int i = 0; i <= 48; i++) {
            top[i * 2] = ground[i * 2] = i * 20;
            top[i * 2 + 1] = y + sin(i * .47 + phase) * amplitude * .45 + sin(i * .21 + phase) * amplitude * .28 + rand() * amplitude * .3;
            ground[i * 2 + 1] = H;
        }
        pen.strip(top, ground, flat(argb));
    }

    private void iceMoon(double x, double y, double r, int flip) {
        pen.save();
        pen.translate(x, y);
        pen.scale(flip, 1);
        fog(0, 0, r * 2.55, B, .71, 1);
        double dx = -r * (.18 + .06 * sin(t)), dy = -r * .095, inner = r * .965;
        double[] moon = BannerPen.round(0, 0, r);
        pen.save();
        pen.rotate(.31 * sin(t));
        pen.circle(0, 0, r, grad(-r, -r, r, r, 0xff9674df, full(B), 0xfffffaff, 0xffe6a5ff));
        for (int i = 0; i < 38; i++) {
            double a = rand() * T, v = rand() * r;
            inside(BannerPen.round(v * cos(a), v * sin(a), rand() * 6), moon, flat(0x28ffffff));
        }
        inside(BannerPen.round(dx, dy, inner), moon, grad(-r, 0, r * .6, r, 0xff151344, 0xff332273, 0xff6743af));
        double[] rim = BannerPen.bend(dx, dy, inner, 0, T);
        for (int i = 0, from = -1; i < rim.length; i += 2) {
            boolean in = Math.hypot(rim[i], rim[i + 1]) < r;
            if (in && from < 0) from = i;
            if (from >= 0 && (!in || i == rim.length - 2)) {
                pen.stroke(Arrays.copyOfRange(rim, from, in ? i + 2 : i), 1.35, flat(0xafffebff));
                from = -1;
            }
        }
        pen.restore();
        arc(0, 0, r, 0, T, 0xafebccff, 1);
        double a = .6 + .68 * sin(t);
        star(r * cos(a), r * sin(a), 4.5 + sin(2 * t), B);
        pen.restore();
    }

    private void inside(double[] shape, double[] border, Fill fill) {
        double[] part = BannerPen.common(shape, border);
        if (part.length >= 6) pen.fill(part, fill);
    }

    private void cloud(double x, double y, double r, int rgb) {
        pen.save();
        pen.translate(x, y);
        pen.scale(r, r);
        double[][] curves = {{-83, 20, -65, 20, -55, 19}, {-47, 5, -31, 7, -24, 10}, {-18, -6, -2, -11, 13, -4}, {28, -22, 48, -19, 57, -1}, {83, -3, 86, 20, 110, 34}, {135, 35, 156, 75, 178, 130}};
        double[] p = new double[2 + curves.length * 20 + 2];
        double fx = -90, fy = 34;
        p[0] = fx;
        p[1] = fy;
        int at = 2;
        for (double[] c : curves) {
            at = BannerPen.curve(p, at, fx, fy, c[0], c[1], c[2], c[3], c[4], c[5], 10);
            fx = c[4];
            fy = c[5];
        }
        p[at++] = -145;
        p[at] = 130;
        pen.fan(16, 130, p, grad(0, -16, 0, 64, full(rgb), full(rgb), 0xff191448));
        pen.restore();
    }

    void ribbon(double x0, double y0, double x1, double y1, double x2, double y2, double x3, double y3, double h, Fill fill, int edge) {
        int steps = 24;
        double[] top = new double[steps * 2 + 2], under = new double[steps * 2 + 2];
        top[0] = under[0] = x0;
        top[1] = under[1] = y0;
        BannerPen.curve(top, 2, x0, y0, x1, y1, x2, y2, x3, y3, steps);
        BannerPen.curve(under, 2, x0, y0, x1, y1 - h * .39, x2, y2 + h, x3, y3, steps);
        pen.strip(top, under, fill);
        if (edge == 0) return;
        pen.stroke(top, .65, flat(edge));
        pen.stroke(under, .65, flat(edge));
    }

    // ------------------------------------------------------------------ the scenes

    private void fold() {
        double x = 476, y = 131;
        fog(x, y, 212, 0x8545ff, .33, .48);
        for (int s = -1; s <= 1; s += 2) {
            for (int i = -5; i <= 5; i++) {
                double xx = x + i * (38 + 4 * sin(t)), yy = s < 0 ? -7 : 220;
                line(.85, grad(x, y, xx, yy, 0x88d596ff, 0x42bc82ff, 0x13a07aff), x, y, xx, yy);
                if (i < 5) path(i % 2 != 0 ? 0x0ba36efe : 0x047955ff, x, y, xx, yy, xx + 38, yy);
            }
            for (int i = 0; i < 6; i++) {
                double f = (F + i / 6d) % 1, d = pow(1 - f, 1.8), h = d * (s < 0 ? 138 : 98), w = h * 1.5;
                pen.alpha = .54 * sin(PI * f);
                line(.95, grad(x - w, 0, x + w, 0, 0x00be8eff, 0xffbf8dff, 0x00be8eff), x - w, y + s * h, x - w * .39, y + s * h * 1.08, x + w * .39, y + s * h * 1.08, x + w, y + s * h);
                pen.alpha = 1;
            }
            for (int j = 0; j < 18; j++) {
                double f = (F * (j % 2 + 1) + rand()) % 1, d = pow(1 - f, 1.5), xx = x + d * (rand() - .5) * 389, yy = y + s * d * (s < 0 ? 141 : 95);
                pen.alpha = sin(PI * f);
                line(.8, 0xffdfc9ff, xx, yy, x + (xx - x) * 1.088, y + (yy - y) * 1.088);
                circ(xx, yy, .9, 0xfffffaff);
                pen.alpha = 1;
            }
        }
        fog(x, y, 103, B, .54 + .3 * cos(t * 3), .15);
        star(x, y, 5 + 1.4 * sin(3 * t), B);
    }

    private void tundra() {
        fog(469, 95, 491, 0xc7a1ff, .55, .31);
        clock(-12, 64, 149, A, -1);
        clock(845, 85, 130, B, 1);
        iceMoon(846, 85 + 2.8 * sin(t), 74, 1);
        streak(565, -5, -146, 69, (F + .55) % 1, B);
        for (int i = 0; i < 3; i++) {
            double x = 52 + i * 48 + sin(t + i) * 13;
            cloud(x, 91 + i * 43, 1.45 - i * .12, new int[] {0x342173, 0x493486, 0x644096}[i]);
            cloud(953 - i * 63 + 12 * cos(t + i), 182 + i * 18, 1.26, new int[] {0x7049ac, 0x8f67cb, 0x7451b0}[i]);
        }
        for (int i = 0; i < 2; i++) {
            pen.save();
            if (i == 1) mirror();
            for (int j = 0; j < 4; j++) cloud(14 + j * 42 + 8 * sin(t + j), (i == 1 ? 180 : 143) + j * 21, 1.2, new int[] {0x201652, 0x281960, 0x33206b, 0x412982}[j]);
            pen.restore();
        }
        clock(-9, 69, 108, 0xf2cdff, 1);
        dust(47, true);
    }

    void mirror() {
        pen.translate(W, 0);
        pen.scale(-1, 1);
    }

    private void shards() {
        for (int side = 0; side < 2; side++) {
            pen.save();
            if (side == 1) mirror();
            int color = side == 1 ? B : A, base = full(side == 1 ? R : L), white = side == 1 ? 0xffffaab6 : 0xff8beaff;
            fog(57, 167, 230, color, .32, 1);
            for (int i = 0; i < 11; i++) {
                double y = -55 + i * 24, x = -28 + rand() * 45, h = rand() * 44 + 63, w = rand() * 100 + 40;
                double travel = sin(t * (1 + i % 2) + i * .64 + side * 1.4);
                pen.save();
                pen.translate(x + travel * (5 + i * .32), y + travel * 4);
                double jx = w * .57, jy = h * .28, ex = w * .56, ey = h * .43, lit = pow(.5 + .5 * cos(t * 2 - i * .8 + side), 4);
                path(grad(0, 0, w, h, base, with(0xaa, color), base), -50, -35, jx, jy, w, h, 4, h * .56, -59, h * .38);
                path(grad(0, 0, w, h, base, full(color), white), -39, -35, jx, jy, w, h, ex, ey);
                path(grad(0, 0, w, h, base, base, full(color)), 0, 0, ex, ey, w, h);
                line(.8, full(color), -25, -12, ex, ey, w, h);
                pen.alpha = lit;
                path(grad(0, 0, w, h, with(0, color), full(color), white), -39, -35, jx, jy, w, h, ex, ey);
                fog(w * .66, h * .47, 48, color, .75, 1);
                pen.restore();
            }
            for (int i = 0; i < 17; i++) {
                double f = (F + rand()) % 1, x = 75 + rand() * 65 + f * 112, y = rand() * 220 - 24 * f, w = rand() * 6 + 1;
                pen.save();
                pen.alpha = .8 * sin(PI * f);
                pen.translate(x, y);
                pen.rotate(t + rand() * T);
                path(full(color), -w, 0, 0, -w * .31, w * 1.4, 0, 0, .42 * w);
                path(white, -w, 0, 0, -w * .31, w * 1.4, 0);
                pen.restore();
            }
            pen.restore();
        }
    }

    private void dragon(boolean reverse) {
        pen.save();
        if (reverse) mirror();
        if (id.equals("primal_tempest")) {
            for (int i = 0; i < 6; i++) {
                double f = (F + i / 6d) % 1;
                pen.alpha = sin(f * PI) * .45;
                arc(696, 265, 119 + f * 162, 3.6, 5.9, full(B), 1.25);
            }
            pen.alpha = 1;
        }
        if (id.equals("roar_of_johto")) for (int j = 0; j < 4; j++) streak(20 + j * 53, 20 + j * 18, 342, -61, (F + j * .25) % 1, B);
        if (id.equals("treasures_of_ruin")) for (int j = 0; j < 15; j++) {
            double x = rand() * W, y = rand() * 110 + 16, r = 4 + 2 * cos(t + j), w = r * (.54 + .29 * sin(2 * t + j));
            line(1, j % 2 != 0 ? with(0xa1, A) : with(0xaa, B), x - w, y, x, y - r, x + w, y, x, y + r, x - w, y);
        }
        int left = reverse ? B : A, right = reverse ? A : B;
        clock(1, 125, 164, left, 1);
        clock(953, 119, 123, right, -1);
        fog(684, 174, 364, right, .8, .63);
        fog(509, 198, 196, 0xff5ab2, .57, .37);
        fog(296, 194, 240, left, .43, .52);
        for (int i = 0; i < 14; i++) {
            double a = i * .56 + t, b = sin(t * 2 + i * .63);
            ribbon(-22, 127 + i * 4, 242, 68 + i * 11 + 37 * cos(a), 343, 212 + 75 * b, 623, 161 + i * 3 + sin(a) * 22, 23,
                    grad(0, 0, 842, 0, with(0, left), with(0x83, left), 0x9bdc8dff, with(0xdd, right), 0xabffd395), i % 3 == 0 ? 0x54efdcff : 0);
        }
        for (int i = 0; i < 10; i++) {
            double a = i * .34 + t, x = 688 + i * 25 + 16 * sin(a), y = 134 - i * 15 + 18 * cos(a);
            ribbon(376, 194 + 22 * sin(a), 615, 182 + 34 * sin(a), x - 62, 145 + 28 * cos(a * 2), x, y, 15 + i * 2.8,
                    grad(531, 195, x, y, with(0, right), with(0xc6, right), 0xffffe7aa, with(0x28, right)), i % 3 != 0 ? 0x43ff9146 : 0);
        }
        for (int i = 0; i < 36; i++) {
            double f = (F * (i % 2 + 1) + rand()) % 1, x = 532 + f * 350, y = 212 - rand() * 175 * pow(f, 1.6);
            pen.alpha = sin(PI * f);
            circ(x, y, .7 + rand(), i % 2 != 0 ? 0xffffeaa6 : full(right));
        }
        pen.restore();
    }

    void stream(int n, double y, double amount, double v) {
        for (int i = 0; i < n; i++) {
            double k = i * .47 + v, dy = amount * sin(k + t), d = amount * cos(t - k);
            ribbon(-10, y + 32 * cos(k), 201, y + dy * 1.6, 646, y + d * 1.5, 967, y - 63 * sin(k), 11 + i * 1.4,
                    grad(0, 0, 952, 0, with(0x14, A), with(0x7a, A), 0x63fffdec, with(0x95, B), with(0x19, B)), i % 3 != 0 ? 0x24ffffff : 0x62ffffff);
        }
    }

    private void other() {
        double v = rand() * T;
        fog(465, 128, 543, style.equals("aurora") ? 0xffffff : B, .36, .34);
        if (List.of("arc", "forge", "leaf", "lake", "helix", "gates").contains(style)) {
            clock(-4, 109 + 18 * cos(v), 112 + 13 * sin(v), A, 1);
            clock(955, 112 + 17 * sin(v), 119 - 14 * cos(v), B, -1);
        }
        switch (style) {
            case "arc" -> {
                stream(11, 131, 68, v);
                for (int i = 0; i < 16; i++) {
                    double f = (F + i / 16d) % 1, r = sin(PI * f) * 4;
                    pen.save();
                    pen.translate(W * f, 120 + 41 * cos(f * T + v + t));
                    pen.rotate(t + f * T);
                    line(.8, full(i % 2 != 0 ? A : B), -r, 0, 0, -r, r, 0, 0, r, -r, 0);
                    pen.restore();
                }
            }
            case "eclipse" -> {
                clock(0, 95, 132, A, 1);
                stream(3, 103, 77, v);
                iceMoon(814, 102, 99, -1);
                for (int i = 0; i < 3; i++) streak(243 + i * 198, -4, -160, 109, (F + i / 3d) % 1, B);
            }
            case "compass" -> compass(v);
            case "helix" -> helix(v);
            case "gates" -> {
                for (int flip = 0; flip < 2; flip++) for (int j = 0; j < 6; j++) {
                    double f = (F + j / 6d) % 1;
                    pen.alpha = sin(f * PI) * .63;
                    arc(flip == 1 ? 955 : 0, 100, 50 + f * f * 212, 0, T, full(flip == 1 ? B : A), 1.2);
                }
                pen.alpha = 1;
                stream(6, 148, 72, v);
            }
            case "lake", "aurora" -> water(v);
            case "leaf", "forge" -> drift(v);
            case "solar" -> suns(v);
            case "iris" -> feathers(v);
            case "storm" -> lightning(v);
            default -> throw new IllegalStateException(style);
        }
    }

    private void compass(double v) {
        boolean seed = id.equals("cosmic_seed");
        double cx = seed ? 861 : 83, cy = 90;
        fog(seed ? 717 : 621, 136, 405, B, .86, .48);
        clock(cx, cy, 107, B, -1);
        clock(cx > 400 ? 0 : 955, 98, 135, A, 1);
        stream(4, 148, 50, v);
        pen.save();
        pen.translate(cx, cy);
        pen.rotate(t);
        for (int i = 0; i < 8; i++) {
            pen.rotate(PI / 4);
            double r = i % 2 != 0 ? 79 : 42;
            path(with(0xce, B), 0, 0, -13, -17, 0, -r);
            path(with(0xb8, L), 0, 0, 13, -17, 0, -r);
            line(.8, 0xfffff5c9, -13, -17, 0, -r, 13, -17);
        }
        pen.restore();
        star(cx, cy, 9, B);
    }

    private void helix(double v) {
        double phase = F * T * (id.equals("truth_ideals") ? 1 : -1);
        for (int j = 0; j < 90; j++) {
            double x = j * 11, a = phase + x * .012 + v, m = 40 * cos(a), y = 110 + 30 * cos(x * .006 + v);
            if (j % 2 == 0) line(1, 0x42ffffff, x, y - m, x, y + m);
            for (int dir = -1; dir <= 1; dir += 2) {
                double n = 2 + dir * sin(a);
                circ(x, y + m * dir, n, full(dir > 0 ? A : B));
                if (j % 11 == 0) star(x, y + m * dir, n * 1.5, dir > 0 ? A : B);
            }
        }
        stream(5, 128, 43, v);
    }

    private void water(double v) {
        boolean aurora = style.equals("aurora");
        if (aurora) {
            for (int j = 0; j < 104; j++) {
                double x = j * 5 + 442, y = 61 + 41 * sin(x * .014 + t);
                pen.alpha = Math.min(1, j / 32d) * (.76 + .21 * sin(j * .71 + t * 2));
                pen.rect(x, y - 98, 5, 100, grad(0, y - 98, 0, y, 0x0056faff, 0x4278ffff, 0x97cfffff));
            }
            pen.alpha = 1;
            for (int j = 0; j < 5; j++) streak(689 + rand() * 260, 0, -182, 114, (F + j * .2) % 1, 0xf0ffff);
        }
        fog(517, 135, 314, 0xfff4ac, .86, .43);
        for (int i = 0; i < 3; i++) ridge(117 + i * 17, 45 - i * 7, with(new int[] {0x46, 0x65, 0x80}[i], L), v + i);
        pen.rect(0, 147, W, 61, grad(0, 0, W, 0, full(L), full(M), full(R)));
        for (int j = 0; j < 116; j++) {
            double x = rand() * W, y = 150 + rand() * 58;
            pen.rect(x + 13 * sin(t + j), y, 5 + rand() * 58, 1, flat(0x68fff9d6));
        }
        if (aurora) for (double x : new double[] {82, 138, 834, 890}) {
            double y = rand() * 61 + 42;
            path(grad(x - 7, 0, x + 8, 0, 0xffffffff, full(x > 400 ? R : L)), x - 10, 148, x - 6, y, x, y - 39, x + 6, y, x + 10, 148);
        }
        stream(3, 156, 28, v);
    }

    private void drift(double v) {
        stream(6, 120, 58, v);
        for (int i = 0; i < 36; i++) {
            double f = (F + rand()) % 1, x = f * 1120 - 85, y = rand() * H + 28 * sin(t * 2 + i);
            pen.save();
            if (style.equals("forge")) {
                x = rand() * W + 19 * sin(t + i);
                y = H + 10 - f * 232;
                pen.alpha = sin(f * PI);
                line(1.4, full(B), x, y, x - 2, y + 6);
                star(x, y, 1.3, A);
            } else {
                pen.translate(x, y);
                pen.rotate(2 * t + i);
                pen.scale(.28 + .66 * rand(), sin(t + i) * .74);
                path(full(A), -13, 0, 0, -6, 14, 0);
                path(full(B), -13, 0, 0, 5, 14, 0);
            }
            pen.restore();
        }
    }

    private void suns(double v) {
        for (int k = 0; k < 2; k++) {
            double x = k == 1 ? 896 : 53, y = k == 1 ? -21 : -6;
            int color = k == 1 ? B : A;
            fog(x, y, 222, color, .82, 1);
            for (int j = 0; j < 48; j++) {
                double a = T * j / 48 + t * (k == 1 ? 1 : -1), r = 64 + rand() * 90, u = x + cos(a) * r, w = y + sin(a) * r;
                line(1.55, grad(x, y, u, w, full(color), with(0, color)), x, y, u, w);
            }
            circ(x, y, 55, full(color));
            arc(x, y, 58, 0, T, 0xffffffed, 2);
            if (id.equals("eclipse_of_light") && k == 1) circ(x + 14 * sin(t), -29, 52, 0xff170a39);
        }
        stream(6, 191, 39, v);
    }

    private void feathers(double v) {
        for (int side = 0; side < 2; side++) {
            pen.save();
            if (side == 1) {
                pen.translate(W, H);
                pen.rotate(PI);
            }
            int color = side == 1 ? B : A;
            for (int j = 0; j < 14; j++) {
                double b = .18 + j * .098 + sin(t + j * .29) * .108, h = 119 + rand() * 146;
                pen.save();
                pen.translate(-32, -26);
                pen.rotate(b);
                ribbon(0, 0, h * .46, 49, h * .7, 31, h, 0, 32, grad(0, 0, h, 0, full(L), full(color), with(0x20, color)), with(0x95, color));
                pen.restore();
            }
            pen.restore();
        }
        stream(3, 138, 56, v);
    }

    private void lightning(double v) {
        stream(7, 121, 44, v);
        for (int i = 0; i < 4; i++) {
            double start = (F + i / 4d) % 1, x = i % 2 != 0 ? W : 0, y = rand() * 63;
            double[] points = new double[64];
            points[0] = x;
            points[1] = y;
            for (int k = 1; k < 32; k++) {
                points[k * 2] = x += (i % 2 != 0 ? -1 : 1) * rand() * 14;
                points[k * 2 + 1] = y += rand() * 15 - 4;
            }
            int color = i % 2 != 0 ? B : A;
            pen.alpha = pow(1 - start, 9);
            line(4, full(color), points);
            line(1.6, 0xffffffff, points);
            fog(x, y, 91, color, .55, 1);
            pen.alpha = 1;
        }
    }

    private void scene() {
        pen.rect(0, 0, W, H, grad(0, 0, W, 0, full(L), full(M), full(R)));
        pen.rect(0, 0, W, H, grad(0, 0, 0, H, 0x73040425, 0x00000000, 0x52030625));
        fog(575 + 23 * sin(t), 110, 505, B, .126, .4);
        dust(100, false);
        place();
    }

    void place() {
        switch (style) {
            case "fold" -> fold();
            case "moon" -> tundra();
            case "shard" -> shards();
            case "wing" -> dragon(id.equals("roar_of_johto") || id.equals("treasures_of_ruin"));
            default -> other();
        }
    }
}
