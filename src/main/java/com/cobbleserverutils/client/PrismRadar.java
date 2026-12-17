package com.cobbleserverutils.client;

import com.cobbleserverutils.mode.CompanionRewards;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** The IV or stats chart on a foil card: GPT's six-sided radar with its bars and numbers, in a panel of 144 x 59. */
final class PrismRadar {
    private static final int[] COLOR = {0xff75ffbe, 0xffff8872, 0xffffd368, 0xffff90dc, 0xffc5a3ff, 0xff6bebff};
    private static final String[] NAME = {"HP", "ATK", "DEF", "SPE", "SPD", "SPA"};
    private static final String[] COMPANION = {"HP", "ATK", "ARMOR", "SPEED", "KB RES", "SIZE"};
    /** What reaches the rim for each of a companion's stats, as on its stats page. */
    private static final double[] MOST = {100, 20, 30, .5, 1, 2};
    /** Where those are in a reward's own list of IVs. */
    private static final int[] IV = {0, 1, 2, 5, 4, 3};
    private static final double TAU = 2 * Math.PI, X = 72, Y = 29.5;

    private PrismRadar() {}

    private static double ease(double x) { return 1 - Math.pow(1 - Math.clamp(x, 0, 1), 3); }

    private static double[] spoke(double i, double r) { return new double[] {X + Math.sin(i * TAU / 6) * r, Y - Math.cos(i * TAU / 6) * r}; }

    private static double[][] ring(double r) {
        double[][] points = new double[6][];
        for (int i = 0; i < 6; i++) points[i] = spoke(i, r);
        return points;
    }

    /** A companion's own stats, with what its gear adds, spread the way its stats page spreads them. */
    static void draw(GuiGraphics g, float pixels, LivingEntity entity, double a, boolean still) {
        var attributes = List.of(Attributes.MAX_HEALTH, Attributes.ATTACK_DAMAGE, Attributes.ARMOR, Attributes.MOVEMENT_SPEED, Attributes.KNOCKBACK_RESISTANCE, Attributes.SCALE);
        double[] value = new double[6], shown = new double[6];
        for (int i = 0; i < 6; i++) {
            var attribute = attributes.get(i);
            var own = entity.getAttribute(attribute);
            double[] total = {own == null ? 0 : own.getBaseValue()};
            if (own != null) for (var slot : CompanionRewards.SLOTS) entity.getItemBySlot(slot).forEachModifier(slot, (changed, modifier) -> {
                if (changed.equals(attribute) && modifier.operation() == AttributeModifier.Operation.ADD_VALUE) total[0] += modifier.amount();
            });
            shown[i] = own == null ? Double.NaN : total[0];
            value[i] = 31 * Math.sqrt(Math.clamp(total[0] / MOST[i], 0, 1));
        }
        draw(g, pixels, value, COMPANION, a, still, (i, grown) -> Double.isNaN(shown[i]) ? "-" : i >= 4 ? Math.round(shown[i] * 100 * grown) + "%"
                : Math.abs(shown[i]) >= 10 ? String.valueOf(Math.round(shown[i] * grown)) : decimal(shown[i] * grown));
    }

    private static String decimal(double value) { return String.format(Locale.ROOT, "%.2f", value).replaceAll("\\.?0+$", ""); }

    /** ivs may be missing, which leaves the chart empty; a is how long it has been up, in seconds. */
    static void draw(GuiGraphics g, float pixels, int[] ivs, double a, boolean still) {
        double[] value = new double[6];
        for (int i = 0; i < 6; i++) value[i] = ivs == null || IV[i] >= ivs.length ? -1 : Math.clamp(ivs[IV[i]], 0, 31);
        draw(g, pixels, value, NAME, a, still, (i, grown) -> value[i] < 0 ? "-" : String.valueOf(Math.round(value[i] * grown)));
    }

    /** A species' own stats in the order of the bars' list of IVs, of which none goes over 255. Its best one sparkles. */
    static void base(GuiGraphics g, float pixels, int[] stats, double a, boolean still) {
        double[] value = new double[6];
        for (int i = 0; i < 6; i++) value[i] = 31 * Math.clamp(stats[IV[i]], 0, 255) / 255d;
        draw(g, pixels, value, NAME, a, still, (i, grown) -> String.valueOf(Math.round(stats[IV[i]] * grown)));
    }

    /** The panel without a chart. */
    static void plain(GuiGraphics g, float pixels) {
        PrismPen.begin(g, pixels, false);
        panel();
        PrismPen.end();
    }

    /** What to print for a stat, of which the given part has been counted up. */
    private interface Number { String at(int stat, double grown); }

    /** The values run from 0 to 31, or are negative when they are not known. */
    private static void draw(GuiGraphics g, float pixels, double[] value, String[] names, double a, boolean still, Number print) {
        double[] grown = new double[6];
        for (int i = 0; i < 6; i++) grown[i] = ease((a - .15 - i * .074) * 1.75);
        PrismPen.begin(g, pixels, false);
        panel();
        for (int i = 0; i < 96; i++) {
            double[] p = spoke(i / 16d, 26), q = spoke(i / 16d, i % 4 != 0 ? 25.5 : 24.8);
            int color = i % 4 != 0 ? 0xff6697ad : 0xffffe0a9;
            PrismPen.line(p[0], p[1], q[0], q[1], .22, color, color);
        }
        for (int k = 1; k <= 5; k++) {
            double r = k * 4.7 * ease(a * 2.8);
            PrismPen.shape(X, Y, 0x2706152a, ring(r), 0x2706152a);
            PrismPen.path(ring(r), true, k == 5 ? .42 : .21, k == 5 ? 0xff91ddff : 0xff648fb7);
        }
        for (int i = 0; i < 6; i++) {
            double[] p = spoke(i, 23.5);
            PrismPen.line(X, Y, p[0], p[1], .24, 0xff7db0dc, 0xff7db0dc);
        }
        if (Arrays.stream(value).allMatch(v -> v >= 0)) chart(value, grown, a, still);
        for (int i = 0; i < 6; i++) gauge(value[i], gaugeX(i), gaugeY(i) + (1 - grown[i]) * 1.25, grown[i], COLOR[i], a, i, still);
        PrismPen.end();
        for (int i = 0; i < 6; i++) {
            double x = gaugeX(i), y = gaugeY(i) + (1 - grown[i]) * 1.25;
            String number = print.at(i, grown[i]);
            double size = 8.7 * Math.min(1, (36 - PrismType.width(names[i], 6.1, .33)) / PrismType.width(number, 8.7, -.18));
            PrismType.draw(g, names[i], x, y + 2, 6.1, .33, -.2, (float) grown[i], 0xffffffff, COLOR[i], COLOR[i]);
            PrismType.draw(g, number, x + 38 - PrismType.width(number, size, -.18), y + 2, size, -.18, 0, (float) grown[i], 0xffffffff, 0xffffffff, COLOR[i]);
        }
    }

    private static void panel() {
        double[][] points = new double[40][];
        int[] dark = new int[40];
        for (int i = 0; i < 40; i++) {
            int corner = i / 10;
            double turn = (corner + i % 10 / 9d) * Math.PI / 2, cx = corner == 1 || corner == 2 ? 2.6 : 141.4, cy = corner < 2 ? 56.4 : 2.6;
            points[i] = new double[] {cx + 2.6 * Math.cos(turn), cy + 2.6 * Math.sin(turn)};
            dark[i] = PrismPen.at(Math.hypot(points[i][0] - X, points[i][1] - 30) / 72, 0xff132a4c, 0xff0b1630, 0xff060f20);
        }
        PrismPen.shape(X, 30, 0xff0f1c37, points, dark);
        PrismPen.glow(X, 30, 46, 29, 0xff214975);
    }

    private static void chart(double[] value, double[] grown, double a, boolean still) {
        double[][] at = new double[6][];
        for (int i = 0; i < 6; i++) at[i] = spoke(i, 23.5 * value[i] / 31 * grown[i]);
        double sweep = 40 + 66 * (a * .42 % 1), best = Math.max(1, Arrays.stream(value).max().orElse(31));
        for (int i = 0; i < 6; i++) {
            double[] p = at[i], q = at[(i + 1) % 6];
            int from = PrismPen.fade(COLOR[i], .5), to = PrismPen.fade(COLOR[(i + 1) % 6], .5);
            PrismPen.triangle(X, Y, PrismPen.mix(from, to, .5), p[0], p[1], from, q[0], q[1], to);
            for (int k = -20; k < 132; k += 4) hatch(k, p, q);
            if (!still) shine(p, q, sweep);
        }
        for (int i = 0; i < 6; i++) {
            double[] p = at[i], q = at[(i + 1) % 6];
            int from = COLOR[i], to = COLOR[(i + 1) % 6];
            PrismPen.line(p[0], p[1], q[0], q[1], 2.6, PrismPen.fade(from, .16), PrismPen.fade(to, .16));
            PrismPen.line(p[0], p[1], q[0], q[1], 1.5, PrismPen.fade(from, .25), PrismPen.fade(to, .25));
            PrismPen.line(p[0], p[1], q[0], q[1], .72, from, to);
        }
        for (int i = 0; i < 6; i++) {
            double x = at[i][0], y = at[i][1];
            PrismPen.glow(x, y, 3.4, 3.4, PrismPen.fade(COLOR[i], .6 * grown[i]));
            PrismPen.dot(x, y, 1.3, PrismPen.fade(COLOR[i], grown[i]));
            PrismPen.dot(x, y, .75, PrismPen.fade(0xffffffff, grown[i]));
            if (value[i] < best) continue;
            double s = 2.5 + (still ? 0 : Math.sin(a * 4 + i));
            PrismPen.glint(x, y, s * .85, s, PrismPen.fade(0xffffffff, grown[i]));
        }
    }

    private static boolean right(int i) { return i >= 1 && i <= 3; }

    private static double gaugeX(int i) { return right(i) ? 102.5 : 3.5; }

    private static double gaugeY(int i) { return 12 + (right(i) ? i - 1 : (6 - i) % 6) * 17.5; }

    private static void gauge(double value, double x, double y, double k, int color, double a, int i, boolean still) {
        double w = 38, h = 1.98, top = y + 4.7, fill = value < 0 ? 0 : w * k * value / 31;
        PrismPen.alpha = (float) k;
        PrismPen.pill(x, top, w, h, 0xff233554);
        if (fill > .1) {
            PrismPen.pill(x, top, fill, h, color);
            if (fill > 2) {
                PrismPen.across(x + .6, top, fill * .5, h, 0x70101c34, 0x00101c34);
                PrismPen.across(x + .7, top + .2, fill - 1.4, .55, 0x58ffffff, 0x58ffffff);
                double phase = (a * .63 - i * .104 + 2) % 1, q = x - 8 + phase * (fill + 16), from = Math.max(x + .5, q - 6), to = Math.min(x + fill - .5, q + 6), middle = (from + to) / 2;
                if (!still && to > from) PrismPen.across(from, top, to - from, h, lit(from, q), lit(middle, q), lit(to, q));
                for (int j = 1; j < 10; j++) if (w * j / 10 < fill) PrismPen.line(x + w * j / 10 + .3, top, x + w * j / 10 - .3, top + h, .18, 0x7d0a1234, 0x7d0a1234);
            }
            PrismPen.glow(x + fill - .65, top + 1, 2.4, 2.4, PrismPen.fade(color, .7));
            PrismPen.dot(x + fill - .65, top + 1, .6, 0xffffffff);
        }
        PrismPen.alpha = 1;
    }

    private static int lit(double x, double at) { return PrismPen.fade(0xbbffffff, 1 - Math.abs(x - at) / 6); }

    /** The part of one slanted line that lies in the slice between the middle and two neighbouring corners. */
    private static void hatch(double k, double[] p, double[] q) {
        double area = (p[0] - X) * (q[1] - Y) - (p[1] - Y) * (q[0] - X);
        if (Math.abs(area) < .01) return;
        double low = 0, high = 59;
        double[][] slice = {{X, Y}, p, q};
        for (int i = 0; i < 3; i++) {
            double[] a = slice[i], b = slice[(i + 1) % 3];
            // Inside where this is positive, along the points (k + s, s).
            double ex = b[0] - a[0], ey = b[1] - a[1], sign = Math.signum(area), slope = sign * (ex - ey), start = sign * (-ex * a[1] - ey * (k - a[0]));
            if (Math.abs(slope) < 1e-9) {
                if (start < 0) return;
            } else if (slope > 0) low = Math.max(low, -start / slope);
            else high = Math.min(high, -start / slope);
        }
        if (high > low) PrismPen.line(k + low, low, k + high, high, .16, 0x33ffffff, 0x33ffffff);
    }

    /** A soft upright light crossing one slice, which is cut small so that each corner is lit by how near the light is. */
    private static void shine(double[] p, double[] q, double at) {
        int parts = 9;
        for (int i = 0; i < parts; i++) for (int j = 0; j < parts - i; j++) {
            double[] a = inside(p, q, i, j, parts), b = inside(p, q, i + 1, j, parts), c = inside(p, q, i, j + 1, parts);
            PrismPen.triangle(a[0], a[1], beam(a, at), b[0], b[1], beam(b, at), c[0], c[1], beam(c, at));
            if (i + j + 1 >= parts) continue;
            double[] d = inside(p, q, i + 1, j + 1, parts);
            PrismPen.triangle(b[0], b[1], beam(b, at), d[0], d[1], beam(d, at), c[0], c[1], beam(c, at));
        }
    }

    private static double[] inside(double[] p, double[] q, int i, int j, int parts) {
        return new double[] {X + (p[0] - X) * i / parts + (q[0] - X) * j / parts, Y + (p[1] - Y) * i / parts + (q[1] - Y) * j / parts};
    }

    private static int beam(double[] p, double at) { return PrismPen.fade(0xffffffff, .55 * Math.exp(-Math.pow((p[0] - at) / 66, 2) * 180)); }
}
