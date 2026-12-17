package com.cobbleserverutils.client;

import static com.cobbleserverutils.client.BannerPen.flat;
import static com.cobbleserverutils.client.BannerPen.grad;
import static java.lang.Math.PI;
import static java.lang.Math.cos;
import static java.lang.Math.pow;
import static java.lang.Math.sin;

import com.cobbleserverutils.mode.BannerSetFile;
import java.util.Arrays;
import java.util.Set;

/** The places of the default banner sets: mines, seas, cities and more, each in the colours its banner names. */
final class BannerSetScenes extends BannerScenes {
    private static final Set<String> STYLES = Set.of("cave", "lava", "isles", "sea", "sculk", "arms", "runes", "field", "sands", "city", "arcade", "petals", "shrine",
            "hearts", "lab", "launch", "facets");

    static void addAll() {
        for (var set : BannerSetFile.all()) for (var banner : set.banners()) {
            int[] c = banner.colours();
            if (!banner.style().isEmpty()) add(banner.id(), banner.style(), c[0], c[1], c[2], c[3], c[4]);
        }
    }

    static boolean has(String style) { return STYLES.contains(style); }

    BannerSetScenes(BannerPen pen, String id, double time) { super(pen, id, time); }

    @Override void place() {
        switch (style) {
            case "cave" -> cave();
            case "lava" -> lava();
            case "isles" -> isles();
            case "sea" -> sea();
            case "sculk" -> sculk();
            case "arms" -> arms();
            case "runes" -> runes();
            case "field" -> field();
            case "sands" -> sands();
            case "city" -> city();
            case "arcade" -> arcade();
            case "petals" -> petals();
            case "shrine" -> shrine();
            case "hearts" -> hearts();
            case "lab" -> lab();
            case "launch" -> launch();
            case "facets" -> facets();
            default -> throw new IllegalStateException(style);
        }
    }

    // ------------------------------------------------------------------ shapes

    private static int blend(int one, int two, double part) {
        int red = (int) ((one >> 16 & 255) * (1 - part) + (two >> 16 & 255) * part), green = (int) ((one >> 8 & 255) * (1 - part) + (two >> 8 & 255) * part);
        return red << 16 | green << 8 | (int) ((one & 255) * (1 - part) + (two & 255) * part);
    }

    private static int dark(int rgb, double part) { return blend(rgb, 0x02030a, part); }
    private static int pale(int rgb, double part) { return blend(rgb, 0xffffff, part); }

    /** A hill line with the ground under it. */
    private void hill(double y, double high, double wide, double phase, BannerPen.Fill fill) {
        double[] top = new double[98], ground = new double[98];
        for (int i = 0; i <= 48; i++) {
            double x = i * 20;
            top[i * 2] = ground[i * 2] = x;
            top[i * 2 + 1] = y + high * (sin(x / wide + phase) * .65 + sin(x / wide * 2.3 + phase * 1.7) * .35);
            ground[i * 2 + 1] = H + 2;
        }
        pen.strip(top, ground, fill);
    }

    /** A crystal that grows upwards from where the pen stands. */
    private void crystal(double tall, double wide, int rgb, double lit) {
        double neck = -tall * .78, half = wide / 2;
        path(grad(0, 0, 0, -tall, full(dark(rgb, .72)), full(dark(rgb, .25)), full(rgb)), -half, 0, -half, neck, -half * .1, -tall, -half * .15, 0);
        path(grad(0, 0, 0, -tall, full(dark(rgb, .85)), full(dark(rgb, .5)), full(pale(rgb, .25))), -half * .15, 0, -half * .1, -tall, half, neck * .93, half, 0);
        path(with((int) (40 + 150 * lit), 0xffffff), -half * .62, -tall * .08, -half * .62, neck * .96, -half * .3, neck * 1.08, -half * .34, -tall * .08);
        line(.7, with(0x9a, pale(rgb, .6)), -half, 0, -half, neck, -half * .1, -tall, half, neck * .93, half, 0);
    }

    private void petal(double x, double y, double size, double turn, double lean, int rgb) {
        pen.save();
        pen.translate(x, y);
        pen.rotate(turn);
        pen.scale(size, size * lean);
        pen.fan(0, 0, new double[] {-1, 0, -.6, -.48, .1, -.62, .82, -.4, .62, 0, .82, .4, .1, .62, -.6, .48}, grad(-1, 0, 1, 0, full(pale(rgb, .55)), full(rgb)));
        pen.restore();
    }

    private void fallingPetals(int many) {
        for (int i = 0; i < many; i++) {
            double f = (F * (1 + i % 2) + rand()) % 1, depth = rand(), x = rand() * 1060 - 40 - 110 * f + 16 * sin(t * 2 + i), y = -14 + f * 236;
            pen.alpha = .45 + .55 * depth;
            petal(x, y, 3 + 5.5 * depth, t * (i % 2 == 0 ? 1 : -1) + i, .45 + .4 * sin(t * 2 + i), i % 3 == 0 ? B : A);
            pen.alpha = 1;
        }
    }

    private void embers(int many, boolean round) {
        for (int i = 0; i < many; i++) {
            double f = (F * (1 + i % 2) + rand()) % 1, x = rand() * W + 16 * sin(t + i), y = H + 8 - f * 226, r = rand();
            pen.alpha = sin(f * PI);
            if (round) circ(x, y, .8 + r * 1.5, i % 3 == 0 ? 0xffffffff : full(i % 2 == 0 ? A : B));
            else star(x, y, .8 + r * 1.3, i % 2 == 0 ? A : B);
            pen.alpha = 1;
        }
    }

    private void moon(double x, double y, double r, int rgb) {
        fog(x, y, r * 2.7, rgb, .6, 1);
        pen.circle(x, y, r, grad(x - r, y - r, x + r, y + r, full(pale(rgb, .75)), full(rgb), full(blend(rgb, M, .55))));
        for (int i = 0; i < 9; i++) {
            double a = rand() * T, d = rand() * r * .72;
            circ(x + d * cos(a), y + d * sin(a), r * (.04 + .12 * rand()), with(0x1e, dark(rgb, .5)));
        }
    }

    /** Buildings side by side, lower towards the middle. Their windows go on and off. */
    private void houses(double ground, double low, double high, int wall, double windows, double middle) {
        for (double x = -6; x < W; ) {
            double w = 20 + rand() * 34, far = Math.min(1, Math.abs(x + w / 2 - W / 2) / (W / 2)), h = low + (high - low) * rand() * (middle + (1 - middle) * far), y = ground - h;
            pen.rect(x, y, w, h + 4, grad(0, y, 0, ground, full(blend(wall, A, .1)), full(wall)));
            if (rand() < .3) line(.8, full(blend(wall, A, .25)), x + w / 2, y, x + w / 2, y - 14);
            for (double u = x + 4; u < x + w - 4; u += 6) for (double v = y + 5; v < ground - 4; v += 8) {
                double chance = rand(), kind = rand();
                if (chance > windows) continue;
                pen.alpha = .5 + .5 * pow(.5 + .5 * sin(t * (1 + (int) (kind * 3)) + kind * 40), .6);
                pen.rect(u, v, 2.6, 3.6, flat(full(kind < .55 ? B : kind < .85 ? A : 0xfff6dc)));
                pen.alpha = 1;
            }
            x += w + rand() * 5;
        }
    }

    // ------------------------------------------------------------------ places

    private void cave() {
        fog(130, 190, 330, A, .42, .7);
        fog(840, 190, 330, B, .38, .7);
        ridge(150, 60, full(dark(L, .35)), 1.3);
        for (int side = 0; side < 2; side++) {
            pen.save();
            if (side == 1) mirror();
            int rgb = side == 1 ? B : A;
            for (int i = 0; i < 13; i++) {
                double near = i / 12d, x = -12 + rand() * (300 - 120 * near), lean = (x - 60) / 330 + (rand() - .5) * .34, size = 46 + rand() * 78 * (1.1 - x / 420), wide = 11 + rand() * 15;
                pen.save();
                pen.translate(x, 214);
                pen.rotate(lean);
                crystal(size, wide, i % 4 == 3 ? side == 1 ? A : B : rgb, pow(.5 + .5 * cos(t * 2 - i * .9 + side * 2), 6));
                pen.restore();
            }
            // The roof of the cave.
            for (int i = 0; i < 11; i++) {
                double x = i * 34 - 10, w = 26 + rand() * 18, h = (58 + rand() * 36) * (1 - i / 14d);
                path(grad(0, 0, 0, h, full(dark(L, .72)), full(dark(M, .5))), x, -2, x + w * .5 + rand() * 6, h, x + w, -2);
            }
            pen.restore();
        }
        embers(34, false);
    }

    private void lava() {
        fog(476, 214, 620, A, .6, .32);
        ridge(112, 70, full(dark(M, .5)), 2.1);
        ridge(140, 52, full(dark(L, .4)), 4.4);
        for (int i = 0; i < 4; i++) {
            double x = new double[] {74, 196, 782, 889}[i], w = new double[] {26, 13, 15, 30}[i], top = new double[] {-4, 44, 36, -4}[i];
            fog(x, 150, 86, A, .5, 1.5);
            pen.rect(x - w / 2, top, w, 182 - top, grad(x - w / 2, 0, x + w / 2, 0, full(dark(A, .35)), full(B), full(A), full(dark(A, .4))));
            for (int j = 0; j < 6; j++) {
                double f = (F * 2 + j / 6d + rand()) % 1, u = x - w * .36 + rand() * w * .6, v = top + f * (170 - top);
                line(1.6, with((int) (220 * sin(PI * f)), 0xfff3c0), u, v, u, v + 16);
            }
        }
        for (int k = 0; k < 4; k++) hill(172 + k * 9, 3.4, 70 - k * 9, (k % 2 == 0 ? 1 : -1) * t + k * 2, grad(0, 168 + k * 9, 0, 212, with(0xe0 - k * 18, k % 2 == 0 ? B : A), with(0xe0, dark(A, .28))));
        for (int side = 0; side < 2; side++) {
            pen.save();
            if (side == 1) mirror();
            path(full(dark(R, .55)), -5, 212, -5, 118, 34, 112, 66, 146, 102, 152, 142, 188, 208, 212);
            line(1, with(0x90, A), -5, 118, 34, 112, 66, 146, 102, 152, 142, 188, 208, 212);
            pen.restore();
        }
        embers(58, true);
    }

    private void isle(double x, double y, double size, int rgb, int kind) {
        pen.save();
        pen.translate(x, y + 5 * sin(t + x));
        pen.scale(size, size);
        fog(0, 12, 58, rgb, .3, .7);
        pen.fan(0, 12, new double[] {-46, 0, -20, -5, 18, -6, 46, 0, 30, 13, 19, 18, 12, 37, 3, 52, -6, 34, -17, 24, -30, 14},
                grad(0, -6, 0, 52, full(pale(rgb, .3)), full(blend(M, rgb, .25)), full(dark(M, .55))));
        path(with(0x70, 0xffffff), -46, 0, -20, -5, 18, -6, 46, 0, 18, -2.6, -20, -1.6);
        if (kind == 0) {
            path(full(dark(R, .25)), -9, -4, -9, -36, 0, -50, 9, -36, 9, -4);
            path(full(B), -2, -20, -2, -29, 2, -29, 2, -20);
            line(.9, with(0xc0, rgb), -9, -4, -9, -36, 0, -50, 9, -36, 9, -4);
        } else if (kind == 1) {
            line(3, full(dark(rgb, .5)), 0, -4, 1, -22, -4, -34);
            line(2.4, full(dark(rgb, .5)), 1, -20, 11, -30);
            circ(-5, -36, 7, full(blend(rgb, B, .4)));
            circ(12, -32, 5.4, full(rgb));
        } else {
            pen.translate(-6, -3);
            crystal(27, 9, rgb, .5 + .5 * sin(t * 2));
            pen.translate(14, 1);
            crystal(18, 7, B, .5 + .5 * cos(t * 2));
        }
        pen.restore();
    }

    private void isles() {
        moon(610, 60, 30, B);
        clock(610, 60, 92, A, 1);
        stream(5, 150, 44, 1.4);
        isle(262, 134, .55, A, 2);
        isle(716, 140, .6, B, 1);
        isle(104, 92, 1.28, A, 0);
        isle(846, 98, 1.34, A, 2);
        isle(20, 182, .8, B, 1);
        isle(934, 190, .85, B, 0);
        streak(420, -6, -190, 90, F, A);
        streak(900, -6, -190, 90, (F + .5) % 1, B);
        for (int i = 0; i < 24; i++) {
            double a = rand() * T + t * (i % 2 == 0 ? 1 : -1), d = 60 + rand() * 330;
            star(476 + d * cos(a) * 1.3, 108 + d * sin(a) * .26, .8 + rand(), i % 2 == 0 ? A : B);
        }
    }

    private void sea() {
        for (int i = 0; i < 12; i++) {
            double x = i * 92 - 60 + rand() * 40, w = 22 + rand() * 46, sway = 16 * sin(t + i);
            pen.alpha = .3 + .26 * sin(t * (1 + i % 2) + i * 1.7);
            path(grad(0, 0, 0, 190, with(0x88, pale(A, .5)), with(0, A)), x, -4, x + w, -4, x + w * 1.9 - 74 + sway, 196, x - 96 + sway, 196);
            pen.alpha = 1;
        }
        hill(168, 13, 120, 1, flat(full(dark(L, .3))));
        hill(188, 8, 80, 3, grad(0, 180, 0, 210, full(blend(dark(M, .3), B, .18)), full(dark(L, .4))));
        for (int side = 0; side < 2; side++) {
            pen.save();
            if (side == 1) mirror();
            for (int i = 0; i < 15; i++) {
                double x = rand() * 250 - 8, h = (58 + rand() * 94) * (1.12 - x / 320), bend = 13 * sin(t + i * .8), w = 5 + rand() * 4;
                int rgb = blend(i % 3 == 0 ? B : A, L, .5 - .32 * rand());
                // A blade of kelp, with its leaves on both sides.
                double[] left = new double[26], right = new double[26];
                for (int k = 0; k < 13; k++) {
                    double up = k / 12d, at = x + bend * up * up * 1.5 + 4 * sin(up * 7 + i) * up, half = w * (1 - up * up) * (.75 + .45 * Math.abs(sin(up * 15 + i)));
                    left[k * 2] = at - half;
                    right[k * 2] = at + half;
                    left[k * 2 + 1] = right[k * 2 + 1] = 212 - h * up;
                }
                pen.strip(left, right, flat(full(rgb)));
                line(.9, with(0x80, pale(rgb, .45)), left);
            }
            pen.restore();
        }
        for (int i = 0; i < 15; i++) {
            boolean back = i % 2 == 1;
            double f = (F + rand()) % 1, x = (back ? 1 - f : f) * 1080 - 60, y = 46 + rand() * 96 + 6 * sin(t * 2 + i), r = 3.5 + rand() * 4.5, tail = .62 - .25 * sin(t * 6 + i);
            int rgb = full(i % 3 == 0 ? B : blend(A, L, .35));
            pen.save();
            pen.translate(x, y);
            pen.scale(back ? -r : r, r);
            pen.alpha = .8;
            path(rgb, -1.4, 0, -.2, -.58, 1.2, 0, -.2, .58);
            path(rgb, -1.1, 0, -2.1, -tail, -2.1, tail);
            pen.restore();
        }
        for (int i = 0; i < 44; i++) {
            double f = (F * (1 + i % 2) + rand()) % 1, x = rand() * W + 7 * sin(t * 2 + i), y = 214 - f * 232, r = 1 + rand() * 4.4;
            pen.alpha = .85 * sin(PI * f);
            arc(x, y, r, 0, T, full(pale(A, .5)), .8);
            circ(x - r * .34, y - r * .34, r * .22, 0xffffffff);
            pen.alpha = 1;
        }
    }

    private void sculk() {
        for (int k = 0; k < 2; k++) {
            double x = k == 0 ? 92 : 872, y = k == 0 ? 152 : 70;
            int rgb = k == 0 ? A : B;
            fog(x, y, 240, rgb, .5, .8);
            for (int j = 0; j < 7; j++) {
                double f = (F + j / 7d) % 1;
                pen.alpha = pow(1 - f, 1.4);
                arc(x, y, 12 + f * 250, 0, T, full(rgb), 2.2 - 1.7 * f);
            }
            pen.alpha = 1;
            for (int i = 0; i < 18; i++) {
                double a = T * i / 18 + rand() * .3, far = 60 + rand() * 120;
                double[] vein = new double[26];
                for (int s = 0; s < 13; s++) {
                    double d = far * s / 12, turn = a + .5 * sin(s * .7 + i) * s / 12 + .07 * sin(t * 2 + i + s * .4);
                    vein[s * 2] = x + d * cos(turn);
                    vein[s * 2 + 1] = y + d * sin(turn) * .82;
                }
                line(2.6, with(0xd0, dark(rgb, .72)), vein);
                line(.9, with(0xc8, rgb), vein);
                int at = (int) ((F * 2 + i * .13) % 1 * 12) * 2;
                star(vein[at], vein[at + 1], 2.2, rgb);
                circ(vein[24], vein[25], 1.8, 0xffeafffb);
            }
            circ(x, y, 11, full(dark(rgb, .82)));
            circ(x, y, 6 + 2 * sin(t * 3), full(pale(rgb, .35)));
        }
        for (int i = 0; i < 70; i++) {
            double x = rand() * W, y = rand() * H, r = rand();
            pen.alpha = pow(.5 + .5 * sin(t * (1 + i % 3) + i), 3);
            circ(x, y, 1 + r * 1.6, full(i % 3 == 0 ? B : A));
            pen.alpha = 1;
        }
    }

    private void sword(int rgb, double lit) {
        int gold = full(blend(M, 0xffe0a0, .5));
        path(grad(-7, 0, 7, 0, full(pale(rgb, .65)), full(blend(rgb, 0x20242c, .35))), -7, 34, -6, -82, 0, -100, 0, 34);
        path(grad(0, 0, 7, 0, full(blend(rgb, 0x10141c, .5)), full(blend(rgb, 0x10141c, .25))), 0, 34, 0, -100, 6, -82, 7, 34);
        path(with((int) (210 * lit), 0xffffff), -4, 20, -3.6, -78, -1.5, -84, -1.5, 20);
        path(gold, -23, 34, 23, 34, 18, 42, -18, 42);
        path(full(dark(M, .45)), -3.6, 42, 3.6, 42, 3.6, 66, -3.6, 66);
        circ(0, 70, 6, gold);
        circ(0, 38, 4, full(B));
    }

    private void arms() {
        for (int side = 0; side < 2; side++) {
            double x = side == 0 ? 112 : 840, y = 112;
            int rgb = side == 0 ? A : B;
            fog(x, y, 220, rgb, .55, .9);
            clock(x, y, 126, rgb, side == 0 ? 1 : -1);
            for (int k = -1; k <= 1; k += 2) {
                pen.save();
                pen.translate(x, y + 12);
                pen.rotate(k * (.74 + .025 * sin(t + side)));
                sword(rgb, pow(.5 + .5 * cos(t * 2 + k + side), 8));
                pen.restore();
            }
            pen.save();
            pen.translate(x, y + 6);
            double[] shield = {-30, -32, 0, -40, 30, -32, 28, 8, 17, 28, 0, 42, -17, 28, -28, 8};
            pen.fan(0, 0, shield, grad(-30, -40, 30, 42, full(pale(M, .3)), full(M), full(dark(M, .5))));
            line(2.4, full(pale(rgb, .35)), -30, -32, 0, -40, 30, -32, 28, 8, 17, 28, 0, 42, -17, 28, -28, 8, -30, -32);
            path(full(rgb), 0, -20, 6, -6, 17, 0, 6, 6, 0, 20, -6, 6, -17, 0, -6, -6);
            pen.restore();
        }
        stream(4, 138, 42, 2.2);
        embers(46, false);
    }

    private void runes() {
        clock(58, 112, 178, A, 1);
        clock(58, 112, 104, B, -1);
        clock(902, 98, 186, B, -1);
        clock(902, 98, 108, A, 1);
        fog(58, 112, 150, A, .5, 1);
        fog(902, 98, 150, B, .5, 1);
        stream(5, 122, 52, .8);
        for (int i = 0; i < 46; i++) {
            boolean right = i % 2 == 1;
            double f = (F + rand()) % 1, start = right ? 902 : 58, x = start + (right ? -1 : 1) * f * 400, y = 105 + (rand() - .5) * 190 * (1 - .55 * f) + 8 * sin(t * 2 + i), r = 3.4 + rand() * 3.4;
            int rgb = full(pale(right ? B : A, .45));
            pen.save();
            pen.translate(x, y);
            pen.rotate(.25 * sin(t + i));
            pen.alpha = sin(PI * f);
            // A letter nobody can read.
            double[] mark = new double[2 * (3 + i % 3)];
            for (int k = 0; k < mark.length; k++) mark[k] = ((int) (rand() * 3) - 1) * r;
            line(1.5, rgb, mark);
            double dot = ((int) (rand() * 3) - 1) * r;
            if (i % 3 == 0) circ(dot, -r * 1.6, 1.1, rgb);
            pen.restore();
        }
    }

    private void field() {
        double x = 742, y = 78;
        for (int j = 0; j < 20; j++) {
            double a = T * (j + F) / 20, w = .055;
            path(grad(x, y, x + 320 * cos(a), y + 320 * sin(a), with(0x50, B), with(0, B)), x, y, x + 340 * cos(a - w), y + 340 * sin(a - w), x + 340 * cos(a + w), y + 340 * sin(a + w));
        }
        moon(x, y, 46, B);
        for (int i = 0; i < 5; i++) {
            double u = (rand() + F) % 1 * 1140 - 90, v = 26 + rand() * 46, s = 11 + rand() * 12;
            int rgb = pale(M, .6);
            for (int k = 0; k < 3; k++) fog(u + k * s * 1.5, v - (k == 1 ? s * .35 : 0), s * 3, rgb, .4, .34);
        }
        hill(126, 17, 150, .6, grad(0, 110, 0, 190, full(blend(R, M, .5)), full(R)));
        hill(148, 13, 105, 2.4, grad(0, 136, 0, 208, full(blend(R, A, .3)), full(dark(R, .2))));
        hill(172, 9, 90, 4.1, grad(0, 162, 0, 208, full(blend(R, A, .18)), full(dark(R, .45))));
        for (int i = 0; i < 120; i++) {
            double u = rand() * W, side = Math.abs(u - 476) / 476, h = 18 + 52 * side * (.5 + rand() * .7), bend = 7 * sin(t + u * .013) + (rand() - .5) * 7;
            int rgb = blend(A, R, rand() * .45);
            line(1.4, full(dark(rgb, .3)), u, 212, u + bend * .4, 212 - h * .55, u + bend, 212 - h);
            for (int k = 0; k < 5; k++) {
                double v = 212 - h - 3 + k * 3.6, at = u + bend * (1 - k * .06);
                path(full(rgb), at, v + 3, at - 3.2, v, at - 1, v - 2.4);
                path(full(pale(rgb, .3)), at, v + 3, at + 3.2, v, at + 1, v - 2.4);
            }
        }
        embers(22, true);
    }

    private void column(double x, double y, double h, double w) {
        BannerPen.Fill stone = grad(x - w / 2, 0, x + w / 2, 0, full(dark(M, .15)), full(pale(M, .28)), full(dark(M, .5)));
        pen.rect(x - w / 2, y - h, w, h, stone);
        for (int i = 1; i < 4; i++) line(1, with(0x60, dark(M, .7)), x - w / 2 + w * i / 4, y - h, x - w / 2 + w * i / 4, y);
        pen.rect(x - w * .72, y - h - 7, w * 1.44, 7, stone);
        pen.rect(x - w * .62, y - 6, w * 1.24, 6, stone);
    }

    private void sands() {
        moon(676, 62, 34, A);
        path(grad(0, 70, 0, 170, full(blend(M, A, .25)), full(dark(M, .25))), 688, 168, 806, 58, 820, 168);
        path(grad(0, 70, 0, 170, full(dark(M, .3)), full(dark(M, .55))), 820, 168, 806, 58, 914, 168);
        path(full(blend(M, A, .15)), 600, 168, 676, 104, 684, 168);
        path(full(dark(M, .4)), 684, 168, 676, 104, 742, 168);
        hill(150, 12, 130, 1.1, grad(0, 138, 0, 208, full(blend(M, A, .22)), full(dark(M, .2))));
        column(62, 190, 118, 25);
        column(128, 186, 84, 22);
        column(192, 188, 112, 23);
        pen.rect(42, 58, 168, 9, grad(0, 58, 0, 68, full(pale(M, .25)), full(dark(M, .3))));
        column(906, 196, 92, 24);
        pen.save();
        pen.translate(806, 186);
        pen.rotate(1.2);
        column(0, 0, 66, 18);
        pen.restore();
        hill(184, 10, 84, 3.2, grad(0, 174, 0, 208, full(blend(M, A, .4)), full(dark(M, .1))));
        // Somebody left the good things half in the sand.
        for (int i = 0; i < 6; i++) {
            double lean = (rand() - .5) * .8, size = 15 + rand() * 9;
            pen.save();
            pen.translate(new double[] {246, 300, 356, 640, 702, 758}[i], 193);
            pen.rotate(lean);
            crystal(size, 8, B, pow(.5 + .5 * sin(t * 2 + i * 1.3), 5));
            pen.restore();
        }
        for (int i = 0; i < 80; i++) {
            double f = (F * (1 + i % 2) + rand()) % 1, u = f * 1100 - 70, v = 100 + rand() * 104 + 8 * sin(t * 2 + i), w = 3 + rand() * 15;
            pen.alpha = .5 * sin(PI * f);
            line(.9, full(pale(A, .4)), u, v, u + w, v - 1);
            pen.alpha = 1;
        }
    }

    private void city() {
        moon(214, 52, 25, A);
        fog(476, 200, 620, A, .42, .34);
        houses(196, 34, 124, blend(dark(M, .3), L, .3), .2, .35);
        // The one tower every night city has.
        double x = 742;
        path(full(dark(M, .35)), x - 24, 200, x - 5, 70, x, 22, x + 5, 70, x + 24, 200);
        line(1.1, full(A), x - 24, 200, x - 5, 70, x, 22, x + 5, 70, x + 24, 200);
        for (int i = 0; i < 8; i++) line(.9, with(0xb0, B), x - 22 + i * 2.2, 190 - i * 16, x + 22 - i * 2.2, 190 - i * 16);
        star(x, 22, 4 + 1.5 * sin(t * 2), B);
        pen.alpha = .42;
        for (int k = -1; k <= 1; k += 2) {
            double a = -PI / 2 + k * (.75 + .4 * sin(t));
            path(grad(x, 24, x + 230 * cos(a), 24 + 230 * sin(a), with(0xb0, B), with(0, B)), x, 24, x + 250 * cos(a - .07), 24 + 250 * sin(a - .07), x + 250 * cos(a + .07), 24 + 250 * sin(a + .07));
        }
        pen.alpha = 1;
        houses(214, 22, 108, dark(L, .35), .36, .12);
        pen.rect(0, 196, W, 14, grad(0, 196, 0, 210, with(0xd0, dark(R, .4)), full(dark(R, .6))));
        for (int i = 0; i < 18; i++) {
            boolean back = i % 2 == 0;
            double f = (F * (1 + i % 3) + rand()) % 1, u = (back ? 1 - f : f) * 1120 - 84, v = back ? 200 : 205;
            line(1.8, back ? grad(u, 0, u + 48, 0, 0xffffffff, full(A), with(0, A)) : grad(u, 0, u + 48, 0, with(0, B), full(B), 0xffffffff), u, v, u + 48, v);
        }
    }

    private void arcade() {
        double horizon = 128, x = 476, r = 74, sunk = 22;
        fog(x, horizon, 520, A, .62, .42);
        for (double v = -r; v < sunk; v++) {
            // Dark stripes run through its lower half.
            if (v > -14 && (v + 14) % 6 < 1.5 + (v + 14) * .05) continue;
            double w = Math.sqrt(Math.max(0, r * r - v * v));
            pen.rect(x - w, horizon - sunk + v, w * 2, 1.05, flat(full(blend(B, A, (v + r) / (r + sunk)))));
        }
        for (int side = 0; side < 2; side++) {
            pen.save();
            if (side == 1) mirror();
            int rgb = side == 1 ? B : A;
            for (int i = 0; i < 17; i++) {
                double loud = .25 + .75 * pow(.5 + .5 * sin(t * (1 + i % 3) + i * 1.3 + side), 1.5), h = (112 - i * 4) * loud, u = 6 + i * 17;
                pen.rect(u, horizon - h, 11, h, grad(0, horizon - h, 0, horizon, full(rgb), with(0x50, rgb)));
                pen.rect(u, horizon - h - 5, 11, 2.2, flat(0xffffffff));
            }
            pen.restore();
        }
        pen.rect(0, horizon, W, H - horizon, grad(0, horizon, 0, H, full(dark(M, .25)), full(dark(L, .4))));
        for (int i = -16; i <= 16; i++) line(1, grad(0, horizon, 0, H, with(0x40, A), with(0xd0, A)), x + i * 15, horizon, x + i * 112, H);
        for (int i = 0; i < 9; i++) {
            double f = (i + F * 3 % 1) / 9, y = horizon + (H - horizon) * f * f;
            line(.8 + f, with((int) (70 + 160 * f), A), 0, y, W, y);
        }
        line(1.6, full(pale(B, .5)), 0, horizon, W, horizon);
        streak(250, -5, -130, 76, F, B);
        streak(860, -5, -130, 76, (F + .5) % 1, A);
        embers(20, false);
    }

    private void branch(double phase) {
        int wood = full(dark(L, .45));
        double sway = 3 * sin(t + phase);
        line(9, wood, -10, 12, 70, 26, 128, 22 + sway * .4);
        line(5, wood, 70, 26, 150, 48, 214, 44 + sway);
        line(3.4, wood, 128, 22 + sway * .4, 196, 12, 262, 20 + sway);
        line(3, wood, 150, 48, 178, 70, 222, 78 + sway);
        double[][] tips = {{40, 20}, {92, 30}, {128, 22}, {166, 18}, {214, 44}, {262, 20}, {222, 78}, {178, 68}, {150, 46}, {236, 26}, {14, 16}};
        for (double[] tip : tips) for (int i = 0; i < 9; i++) {
            double a = rand() * T, d = rand() * 21, size = 4 + rand() * 4, kind = rand();
            petal(tip[0] + d * cos(a), tip[1] + d * sin(a) * .8 + sway * .6, size, a, .9, kind < .25 ? pale(A, .5) : blend(A, M, (int) (kind * 4) * .09));
        }
    }

    private void petals() {
        moon(476, 92, 58, B);
        hill(168, 16, 160, .4, grad(0, 150, 0, 208, with(0xb0, blend(M, L, .4)), with(0xe8, dark(L, .2))));
        hill(188, 9, 100, 2.2, grad(0, 178, 0, 208, full(blend(R, A, .12)), full(dark(R, .4))));
        fog(120, 60, 230, A, .5, .7);
        fog(832, 60, 230, A, .5, .7);
        branch(0);
        pen.save();
        mirror();
        branch(2);
        pen.restore();
        stream(3, 156, 34, 2);
        fallingPetals(58);
    }

    private void gate(double x, double y, double size, int rgb) {
        pen.save();
        pen.translate(x, y);
        pen.scale(size, size);
        int shade = full(dark(rgb, .45));
        path(grad(-40, 0, -28, 0, full(rgb), shade), -39, 0, -34, -88, -27, -88, -29, 0);
        path(grad(28, 0, 40, 0, full(rgb), shade), 29, 0, 27, -88, 34, -88, 39, 0);
        path(full(dark(rgb, .2)), -44, -66, 44, -66, 44, -59, -44, -59);
        path(full(dark(rgb, .3)), -5, -84, 5, -84, 5, -66, -5, -66);
        path(grad(0, -104, 0, -84, full(dark(L, .5)), full(rgb)), -62, -104, 0, -97, 62, -104, 55, -86, 0, -83, -55, -86);
        line(1.2, with(0xc0, pale(rgb, .6)), -62, -104, 0, -97, 62, -104);
        pen.restore();
    }

    private void lantern(double x, double y, double size, double phase) {
        int wood = full(dark(L, .5));
        pen.save();
        pen.translate(x, y);
        pen.rotate(.1 * sin(t + phase));
        pen.scale(size, size);
        fog(0, 16, 46, B, .75 + .12 * sin(t * 3 + phase), 1);
        line(1, wood, 0, -20, 0, 4);
        pen.circle(0, 16, 11, grad(0, 4, 0, 28, full(pale(B, .6)), full(A)));
        for (int i = -1; i <= 1; i++) line(.8, with(0x90, dark(A, .5)), -10, 16 + i * 5, 10, 16 + i * 5);
        pen.rect(-5, 4, 10, 3, flat(wood));
        pen.rect(-5, 25, 10, 3, flat(wood));
        pen.restore();
    }

    private void shrine() {
        moon(786, 80, 62, B);
        ridge(128, 64, full(blend(dark(M, .45), L, .4)), 1.2);
        hill(158, 10, 140, .9, grad(0, 146, 0, 208, full(dark(R, .1)), full(dark(R, .5))));
        gate(604, 162, .32, blend(A, M, .5));
        gate(664, 166, .5, blend(A, M, .35));
        gate(786, 176, 1.3, A);
        hill(192, 7, 100, 3, flat(full(dark(L, .5))));
        fog(110, 50, 220, A, .4, .7);
        branch(1);
        line(1.2, full(dark(L, .5)), 268, -2, 300, 6, 362, 10, 424, 12, 486, 8, 548, 4, 584, -2);
        for (int i = 0; i < 5; i++) lantern(300 + i * 62, 20 + 9 * sin(i * 1.3), .8, i);
        lantern(926, 70, 1.1, 2);
        fallingPetals(46);
    }

    private void heart(double x, double y, double size, double turn, int rgb, boolean filled) {
        double[] edge = new double[58];
        for (int i = 0; i <= 28; i++) {
            double a = T * i / 28;
            edge[i * 2] = pow(sin(a), 3);
            edge[i * 2 + 1] = -(13 * cos(a) - 5 * cos(2 * a) - 2 * cos(3 * a) - cos(4 * a)) / 16;
        }
        if (filled) {
            pen.save();
            pen.translate(x, y);
            pen.rotate(turn);
            pen.scale(size, size);
            pen.fan(0, -.1, Arrays.copyOf(edge, 56), grad(-.8, -.9, .7, 1, full(pale(rgb, .6)), full(rgb), full(blend(rgb, M, .35))));
            pen.circle(-.48, -.42, .17, flat(0xb0ffffff));
            pen.restore();
            return;
        }
        for (int i = 0; i < edge.length; i += 2) {
            double u = edge[i] * size, v = edge[i + 1] * size;
            edge[i] = x + u * cos(turn) - v * sin(turn);
            edge[i + 1] = y + u * sin(turn) + v * cos(turn);
        }
        line(1.3, full(pale(rgb, .3)), edge);
    }

    private void hearts() {
        for (int i = 0; i < 16; i++) {
            double x = rand() * W, y = rand() * H, r = 18 + rand() * 46;
            pen.alpha = .12 + .1 * sin(t + i);
            circ(x + 12 * sin(t + i), y, r, full(i % 2 == 0 ? A : B));
            pen.alpha = 1;
        }
        stream(9, 132, 62, 1);
        double[][] large = {{64, 78, 46, -.3}, {160, 152, 27, .25}, {888, 84, 50, .28}, {796, 158, 26, -.2}, {232, 48, 15, .3}};
        for (int i = 0; i < large.length; i++) {
            double beat = 1 + .07 * pow(.5 + .5 * sin(t * 3 + i), 4);
            double[] at = large[i];
            fog(at[0], at[1], at[2] * 2.4, i % 2 == 0 ? A : B, .5, 1);
            heart(at[0], at[1] + 4 * sin(t + i), at[2] * beat, at[3], i % 2 == 0 ? A : B, true);
        }
        for (int i = 0; i < 40; i++) {
            double f = (F * (1 + i % 2) + rand()) % 1, x = rand() * W + 15 * sin(t + i), y = 220 - f * 240, size = 3 + rand() * 7;
            pen.alpha = sin(PI * f);
            heart(x, y, size, .35 * sin(t + i), i % 2 == 0 ? A : B, i % 3 != 0);
            pen.alpha = 1;
        }
    }

    private void lab() {
        double size = 19;
        for (int row = 0; row < 8; row++) for (int col = 0; col < 30; col++) {
            double x = col * size * 1.74 + row % 2 * size * .87, y = row * size * 1.5 - 4, side = Math.abs(x - 476) / 476;
            double lit = pow(.5 + .5 * sin(t * (1 + (row + col) % 2) + rand() * T), 5);
            double[] cell = new double[14];
            for (int k = 0; k < 7; k++) {
                cell[k * 2] = x + size * .93 * sin(k * PI / 3);
                cell[k * 2 + 1] = y + size * .93 * cos(k * PI / 3);
            }
            int rgb = col < 15 ? A : B;
            pen.alpha = .15 + .85 * side;
            pen.fan(x, y, Arrays.copyOf(cell, 12), flat(with((int) (14 + 120 * lit), rgb)));
            line(.8, with(0x66, rgb), cell);
            pen.alpha = 1;
        }
        for (int i = 0; i < 4; i++) {
            double x = new double[] {60, 148, 806, 894}[i], w = 27, top = 34 + i % 2 * 18, beat = 1 + .06 * sin(t * 4 + i), y = top + 84 + 4 * sin(t + i);
            int rgb = i % 2 == 0 ? A : B;
            fog(x, 120, 110, rgb, .6, 1.1);
            pen.rect(x - w, top, w * 2, 160, grad(x - w, 0, x + w, 0, with(0xcc, dark(rgb, .5)), with(0x99, rgb), with(0xdd, dark(rgb, .65))));
            for (int k = 0; k < 12; k++) {
                double f = (F * (1 + k % 2) + rand()) % 1, u = (rand() - .5) * w * 1.5, r = 1.4 + rand() * 3.6;
                arc(x + u, top + 154 - f * 148, r, 0, T, with((int) (230 * sin(PI * f)), 0xffffff), .9);
            }
            // Whatever is growing in there.
            circ(x, y, 15 * beat, with(0x70, dark(rgb, .2)));
            circ(x, y - 4, 9 * beat, with(0xb0, dark(rgb, .72)));
            circ(x + 2, y + 9, 7 * beat, with(0xb0, dark(rgb, .72)));
            star(x, y - 4, 2.4, 0xffffff);
            pen.rect(x - w + 5, top + 6, 4, 146, flat(0x70ffffff));
            pen.rect(x - w - 5, top - 9, w * 2 + 10, 11, grad(0, top - 9, 0, top + 2, 0xffd6dcec, 0xff4a5268));
            pen.rect(x - w - 7, top + 158, w * 2 + 14, 22, grad(0, top + 158, 0, top + 180, 0xff8088a0, 0xff20263a));
            circ(x, top + 168, 2.6, full(sin(t * 4 + i) > 0 ? rgb : dark(rgb, .6)));
        }
        stream(4, 118, 36, 2.6);
    }

    private void launch() {
        pen.circle(476, 640, 478, flat(full(dark(R, .25))));
        for (int i = 0; i < 4; i++) arc(476, 640, 479 + i * 5, PI * 1.05, PI * 1.95, with(0xb0 - i * 40, B), 4);
        fog(476, 176, 560, B, .4, .22);
        for (int k = 0; k < 2; k++) {
            double cx = k == 0 ? 130 : 828, rise = (F + k * .5) % 1, y = 232 - 300 * rise * rise, size = 1.15 - .25 * rise;
            int rgb = k == 0 ? A : B;
            for (int j = 0; j < 3; j++) arc(cx, 92, 46 + j * 19, t * (j % 2 == 0 ? 1 : -1), t * (j % 2 == 0 ? 1 : -1) + T * .72, with(0x70, rgb), 1.4);
            for (int j = 0; j < 20; j++) {
                double a = T * j / 20;
                line(1.8, with(j < rise * 20 ? 250 : 60, rgb), cx + 34 * cos(a), 92 + 34 * sin(a), cx + 40 * cos(a), 92 + 40 * sin(a));
            }
            for (int j = 0; j < 22; j++) {
                double f = (F * 4 + rand()) % 1, u = cx + (rand() - .5) * 26 * (.3 + f), v = y + 34 + f * 92;
                pen.alpha = .6 * (1 - f);
                circ(u, v, 3 + 9 * f, full(blend(0xffffff, M, f)));
                pen.alpha = 1;
            }
            pen.save();
            pen.translate(cx, y);
            pen.scale(size, size);
            fog(0, 44, 62, A, .9, 1.2);
            path(grad(0, 28, 0, 76, 0xffffffff, 0xffffe08a, with(0, A)), -9, 28, 0, 82 + 13 * sin(t * 12), 9, 28);
            path(full(dark(rgb, .2)), -11, 8, -24, 32, -10, 28);
            path(full(dark(rgb, .35)), 11, 8, 24, 32, 10, 28);
            pen.fan(0, 0, new double[] {0, -42, 8, -27, 12, -8, 12, 14, 9, 30, -9, 30, -12, 14, -12, -8, -8, -27}, grad(-12, 0, 12, 0, 0xffffffff, 0xffdfe6f4, 0xff7f8aa6));
            path(full(rgb), 0, -42, 8, -27, -8, -27);
            circ(0, -8, 5.6, full(dark(L, .2)));
            arc(0, -8, 5.6, 0, T, full(rgb), 1.6);
            pen.restore();
        }
        streak(660, -5, -170, 92, (F + .25) % 1, B);
        embers(16, false);
    }

    private void facets() {
        int across = 22, down = 6;
        double[][] px = new double[down + 1][across + 1], py = new double[down + 1][across + 1];
        for (int r = 0; r <= down; r++) for (int c = 0; c <= across; c++) {
            double jx = rand() - .5, jy = rand() - .5, k = rand() * T;
            px[r][c] = (c + (c == 0 || c == across ? 0 : jx * .75)) * W / across + (c == 0 || c == across ? 0 : 4 * sin(t + k));
            py[r][c] = (r + (r == 0 || r == down ? 0 : jy * .75)) * H / down + (r == 0 || r == down ? 0 : 3 * cos(t + k));
        }
        for (int r = 0; r < down; r++) for (int c = 0; c < across; c++) for (int half = 0; half < 2; half++) {
            double side = Math.abs(c + .5 - across / 2d) / (across / 2d), tone = (int) (rand() * 6) / 6d, lit = pow(.5 + .5 * sin(t * 2 - c * .55 + r * .5 + tone * 2), 6);
            int rgb = blend(c < across / 2 ? A : B, tone < .5 ? M : L, .25 + .5 * tone);
            double[] p = half == 0 ? new double[] {px[r][c], py[r][c], px[r][c + 1], py[r][c + 1], px[r + 1][c], py[r + 1][c]}
                    : new double[] {px[r][c + 1], py[r][c + 1], px[r + 1][c + 1], py[r + 1][c + 1], px[r + 1][c], py[r + 1][c]};
            pen.alpha = .16 + .84 * pow(side, 1.3);
            path(grad(p[0], p[1], p[4], p[5], full(rgb), full(dark(rgb, .45))), p);
            path(with((int) (150 * lit), 0xffffff), p);
            line(.6, with(0x5c, pale(rgb, .6)), p[0], p[1], p[2], p[3], p[4], p[5], p[0], p[1]);
            pen.alpha = 1;
        }
        fog(476, 104, 250, B, .3, .5);
        stream(3, 120, 40, 1.9);
        embers(30, false);
    }
}
