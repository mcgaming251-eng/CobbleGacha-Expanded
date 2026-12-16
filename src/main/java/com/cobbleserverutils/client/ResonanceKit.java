package com.cobbleserverutils.client;

import com.cobbleserverutils.client.ResonanceText.Face;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/** The controls of GPT's Celestial Resonance design, on a grid 900 units high and at least 1600 wide. */
final class ResonanceKit {
    static final int GOLD = 0xffffdfa0, INK = 0xfffafaff, SOFT = 0xffd0dfef, MUTED = 0xffabc4dc, CREAM = 0xfffff0ce, GREEN = 0xff9ff0b4;
    /** Colours, names and pictures by rank, 1 for common to 5 for legendary. */
    static final int[] TIER = {0xffbdd0e8, 0xffbdd0e8, 0xff7fe6ff, 0xffc2a4ff, 0xffffda87, 0xffff9684};
    static final String[] TIER_NAME = {"Common", "Common", "Rare", "Epic", "Ultra", "Legendary"};
    static final String[] TIER_KEY = {"common", "common", "rare", "epic", "ultra", "legendary"};

    /** Where the design sits in the window. Fit spreads it over the whole width, classic keeps it 16 by 9. */
    record Page(double scale, double x, double y, float width, boolean fit) {
        static Page of(int width, int height) {
            double scale = Math.min(width / 1600.0, height / 900.0);
            boolean fit = GachaOptions.aspect() == GachaOptions.Aspect.FIT;
            return new Page(scale, fit ? 0 : (width - 1600 * scale) / 2, (height - 900 * scale) / 2, fit ? (float) (width / scale) : 1600, fit);
        }
        /** The empty space kept at both sides. */
        float edge() { return fit ? 16 : 62; }
    }

    static GuiGraphics g;
    static List<WishHud30.Hit> hits;
    static float mx, my;
    /** Seconds, standing still when the player has turned menu motion off, and how long the last frame took. */
    static double time;
    static float step;
    private static long frame;
    private static List<Component> tip = List.of();
    private static final Map<String, Float> EASED = new HashMap<>();
    private static float pressX, pressY;
    private static long pressed;

    private ResonanceKit() {}

    static void begin(GuiGraphics graphics, List<WishHud30.Hit> targets, double mouseX, double mouseY) {
        g = graphics;
        hits = targets;
        mx = (float) mouseX;
        my = (float) mouseY;
        long now = System.nanoTime();
        step = Math.clamp((now - frame) / 1e9f, 0, .1f);
        frame = now;
        time = CelestialSkin31.clock() % 100_000;
        tip = List.of();
        ResonanceArt.fade = 1;
    }

    static boolean still() { return CosmicStage.still(); }
    static boolean over(float x, float y, float w, float h) { return mx >= x && mx < x + w && my >= y && my < y + h; }
    static void hit(float x, float y, float w, float h, Runnable run) { hits.add(new WishHud30.Hit(Math.round(x), Math.round(y), Math.round(w), Math.round(h), run)); }

    /** Where the mouse went down, for the ripple of the button under it. */
    static void press(double x, double y) {
        pressX = (float) x;
        pressY = (float) y;
        pressed = System.nanoTime();
    }

    /** A value that follows its target, reaching most of it in the given number of seconds. */
    static float eased(String id, float target, float seconds) {
        Float at = EASED.get(id);
        if (EASED.size() > 3000) EASED.clear();
        float next = at == null ? target : still() ? target : at + (target - at) * (1 - (float) Math.exp(-step * 3 / seconds));
        EASED.put(id, next);
        return next;
    }

    /** The same from a starting value the first time it is asked for. */
    static float eased(String id, float target, float seconds, float start) {
        EASED.putIfAbsent(id, start);
        return eased(id, target, seconds);
    }

    static float ease(double share) {
        double left = 1 - Math.clamp(share, 0, 1);
        return (float) (1 - left * left * left);
    }

    /** How far something that opened at a time (in milliseconds) has come in: 0 to 1. */
    static float entered(long opened, int after, int length) { return still() ? 1 : ease((net.minecraft.Util.getMillis() - opened - after) / (double) length); }

    /** Draws a part of a page that rises into place, each one a little after the last. */
    static void unfold(long opened, int at, Runnable draw) {
        float in = entered(opened, at * 45, 420), before = ResonanceArt.fade;
        if (in <= .01f) return;
        g.pose().pushPose();
        g.pose().translate(0, 9 * (1 - in), 0);
        ResonanceArt.fade = before * in;
        try {
            draw.run();
        } finally {
            g.flush();
            ResonanceArt.fade = before;
            g.pose().popPose();
        }
    }

    // ------------------------------------------------------------------ shapes

    static void shapes(boolean glow) {
        g.flush();
        RenderSystem.disableDepthTest();
        AstralGfx.begin(g, glow);
    }

    static void shapesEnd() {
        AstralGfx.end();
        RenderSystem.enableDepthTest();
    }

    static int alpha(int rgb, double strength) { return AstralGfx.argb(rgb, (float) Math.clamp(strength * ResonanceArt.fade, 0, 1)); }

    static void rect(float x, float y, float w, float h, int rgb, double strength) {
        shapes(false);
        AstralGfx.rect(x, y, x + w, y + h, alpha(rgb, strength));
        shapesEnd();
    }

    /** A dark band that fades out at both ends, behind a name. */
    static void band(float cx, float y, float w, float h, int rgb, double strength) {
        shapes(false);
        AstralGfx.hgrad(cx - w / 2, y, cx, y + h, alpha(rgb, 0), alpha(rgb, strength));
        AstralGfx.hgrad(cx, y, cx + w / 2, y + h, alpha(rgb, strength), alpha(rgb, 0));
        shapesEnd();
    }

    static void diamond(float cx, float cy, float r, int rgb) {
        shapes(false);
        int c = alpha(rgb, 1);
        AstralGfx.quad(cx, cy - r, c, cx - r, cy, c, cx, cy + r, c, cx + r, cy, c);
        shapesEnd();
    }

    // ------------------------------------------------------------------ text

    static void text(String text, float x, float baseline, float size, int argb) { ResonanceText.draw(g, Face.BODY, text, x, baseline, size, argb); }
    static void bold(String text, float x, float baseline, float size, int argb) { ResonanceText.draw(g, Face.BOLD, text, x, baseline, size, argb); }
    static void title(String text, float x, float baseline, float size, int argb) { ResonanceText.draw(g, Face.TITLE, text, x, baseline, size, argb); }
    static void right(String text, float right, float baseline, float size, int argb) { ResonanceText.right(g, Face.BODY, text, right, baseline, size, argb); }
    static void boldRight(String text, float right, float baseline, float size, int argb) { ResonanceText.right(g, Face.BOLD, text, right, baseline, size, argb); }
    static void centred(String text, float cx, float baseline, float size, int argb) { ResonanceText.centred(g, Face.BODY, text, cx, baseline, size, argb); }
    static float width(String text, float size) { return ResonanceText.width(Face.BODY, size, text); }
    static float boldWidth(String text, float size) { return ResonanceText.width(Face.BOLD, size, text); }
    static float titleWidth(String text, float size) { return ResonanceText.width(Face.TITLE, size, text); }
    static String fit(String text, float size, float width) { return ResonanceText.fit(Face.BODY, size, text, width); }
    static String boldFit(String text, float size, float width) { return ResonanceText.fit(Face.BOLD, size, text, width); }
    static String titleFit(String text, float size, float width) { return ResonanceText.fit(Face.TITLE, size, text, width); }

    /** A small heading in spaced gold capitals; returns where it ends. */
    static float heading(String text, float x, float baseline) { return heading(text, x, baseline, 16, GOLD); }
    static float heading(String text, float x, float baseline, float size, int argb) {
        String upper = text.toUpperCase(Locale.ROOT);
        ResonanceText.draw(g, Face.BOLD, upper, x, baseline, size, argb, size * .14f);
        return x + ResonanceText.width(Face.BOLD, size, upper, size * .14f);
    }

    /** Wrapped text; returns the baseline of the line after the last. */
    static float lines(String text, float x, float baseline, float size, float width, float leading, int argb) {
        for (String line : ResonanceText.wrap(Face.BODY, size, text, width)) {
            text(line, x, baseline, size, argb);
            baseline += leading;
        }
        return baseline;
    }

    // ------------------------------------------------------------------ pictures and frames

    static void icon(String name, float cx, float cy, float size) { ResonanceArt.draw(g, name, cx - size / 2, cy - size / 2, size, size); }
    static void icon(String name, float cx, float cy, float size, float strength) { ResonanceArt.draw(g, name, cx - size / 2, cy - size / 2, size, size, 0xffffff, strength); }

    /** An icon that lifts, leans and grows a little while it is pointed at. */
    static void lively(String name, float cx, float cy, float size, float heat) { ResonanceArt.turned(g, name, cx, cy - 2 * heat, size * (1 + .09f * heat), size * (1 + .09f * heat), -5 * heat, 1); }

    /** A wide frame drawn at its own height, its ends keeping their shape. */
    static void wide(String name, float x, float y, float w, float h, float strength) {
        var tex = ResonanceArt.get(name);
        if (tex == null) return;
        float end = Math.min(w / 2, tex.height() * .95f * h / tex.height());
        ResonanceArt.ends(g, name, x, y, w, h, end, end * tex.height() / h, strength);
    }

    /** GPT's track holding one part per rarity, rarest first, each as wide as its share. odds is indexed by rank. */
    static void shares(float x, float y, float w, float h, double[] odds) {
        wide("track", x, y, w, h, 1);
        double total = 0;
        for (int rank = 1; rank <= 5; rank++) total += Math.max(0, odds[rank]);
        if (total <= 0) return;
        // Between the track's two arrowheads, inside its thin inner lines.
        float left = x + h * .5f, all = w - h, top = y + h * .27f, high = h * .46f, gap = 1.5f, least = 5, spare = all, at = left;
        double rest = 0;
        for (int rank = 1; rank <= 5; rank++) {
            if (odds[rank] <= 0) continue;
            spare -= gap;
            if (odds[rank] / total * all < least) spare -= least;
            else rest += odds[rank];
        }
        spare += gap;
        for (int rank = 5; rank >= 1; rank--) {
            if (odds[rank] <= 0) continue;
            // Even the rarest keeps a sliver that can be seen; the others share what is left.
            float part = odds[rank] / total * all < least ? least : (float) (spare * odds[rank] / rest);
            ResonanceArt.middle(g, "fill_" + TIER_KEY[rank], at, top, part, high);
            at += part + gap;
        }
    }

    static void frame(String name, float x, float y, float w, float h, float edge) { ResonanceArt.frame(g, name, x, y, w, h, edge, edge * 2, 1); }

    /** A pity counter or a chance: GPT's track with liquid light in it. */
    static void meter(String id, int rank, float x, float y, float w, float h, double share) {
        wide("track", x, y, w, h, 1);
        share = eased("meter" + id, (float) Math.clamp(share, 0, 1), .5f, 0);
        if (share <= .002) return;
        float left = x + w * .026f, all = w * .948f, top = y + h * .235f, high = h * .53f, filled = Math.max(high, (float) (all * share));
        String fill = "fill_" + TIER_KEY[rank];
        wide(fill, left - 2, top - 2.5f, filled + 4, high + 5, .22f);
        wide(fill, left, top, filled, high, 1);
        if (still()) return;
        double pass = time % 5 / 2.5;
        if (pass > 1) return;
        float centre = (float) (left + filled * (-.25 + 1.5 * pass)), half = Math.max(18, filled * .2f);
        shapes(false);
        float from = Math.max(left, centre - half), to = Math.min(left + filled, centre + half);
        int parts = 12;
        for (int i = 0; i < parts && to > from; i++) {
            float a = from + (to - from) * i / parts, b = from + (to - from) * (i + 1) / parts;
            AstralGfx.hgrad(a, top + 1, b, top + high - 1, alpha(0xffffff, .6 * (1 - Math.abs(a - centre) / half)), alpha(0xffffff, .6 * (1 - Math.abs(b - centre) / half)));
        }
        shapesEnd();
    }

    // ------------------------------------------------------------------ buttons

    /** The outline of a surface: how far down its top edge and its bottom edge are at a point along it, from 0 to 1. */
    enum Shape {
        SLAB(.07f, .22f), TILE(.0825f, .11f), WISH(0, 0);
        private static final float[] AT = {0, .105f, .33f, .37f, .63f, .67f, .895f, 1}, TOP = {.5f, .06f, .06f, .01f, .01f, .06f, .06f, .5f};
        private final float cut, drop;
        Shape(float cut, float drop) { this.cut = cut; this.drop = drop; }
        float top(float x) {
            if (this != WISH) return x < cut ? drop * (1 - x / cut) : 0;
            for (int i = 1; i < AT.length; i++) if (x <= AT[i]) return TOP[i - 1] + (TOP[i] - TOP[i - 1]) * (x - AT[i - 1]) / (AT[i] - AT[i - 1]);
            return .5f;
        }
        float bottom(float x) { return this == WISH ? 1 - top(x) : x > 1 - cut ? 1 - drop * (x - 1 + cut) / cut : 1; }
    }

    /** GPT's drifting lights, faint waves and the ripple of a press, kept inside the surface's outline. */
    static void currents(String id, Shape shape, float x, float y, float w, float h, boolean gold, int count, float heat) {
        double age = (System.nanoTime() - pressed) / 560e6;
        boolean rippling = age < 1 && pressX >= x && pressX < x + w && pressY >= y && pressY < y + h;
        if (still()) return;
        int seed = Math.floorMod(id.hashCode(), 997);
        double t = time;
        shapes(false);
        int parts = 24;
        for (int n = 0; n < 2; n++) {
            double q = n * 2.2 + seed;
            int color = alpha(gold ? 0xfffcdf : 0x6fdfff, .043 + heat * .066);
            for (int i = 0; i < parts; i++) {
                float a = i / (float) parts, b = (i + 1) / (float) parts;
                float ya = (float) (.68 + wave(a, q, t) + .088 * n), yb = (float) (.68 + wave(b, q, t) + .088 * n);
                float ba = shape.bottom(a), bb = shape.bottom(b);
                AstralGfx.quad(x + a * w, y + h * Math.min(ya, ba), color, x + b * w, y + h * Math.min(yb, bb), color, x + b * w, y + h * bb, color, x + a * w, y + h * ba, color);
            }
        }
        for (int j = 0; j < count; j++) {
            double phase = seed * 19 + j * 7.37, size = .47 + .75 * Math.pow(Math.sin(phase), 2), u = (j * .618 + seed * .37) % 1;
            double f = (u + t * (.029 + .019 * size)) % 1;
            float dx = (float) (f + .029 * Math.sin(phase + t * 1.4)), dy = (float) (.5 + .33 * Math.sin(phase + .69 * t) + wave(f, phase, t));
            if (dx < .01 || dx > .99 || dy < shape.top(dx) + .06 || dy > shape.bottom(dx) - .06) continue;
            double seen = Math.clamp(Math.min(f * 12, (1 - f) * 12), 0, 1) * (.42 + .23 * Math.sin(phase * 4 + t * 1.7) + heat * .23) * (shape == Shape.TILE ? .78 : 1);
            float r = (float) (size * (1 + heat * .34) * (shape == Shape.TILE ? 1.18 : 1));
            AstralGfx.disc(x + dx * w, y + dy * h, r * 2.35f, alpha(gold ? 0x99551a : 0x9aeaff, seen * .19), 10);
            AstralGfx.disc(x + dx * w, y + dy * h, r, alpha(gold ? size > 1 ? 0xfffef1 : 0xa66526 : 0xdcfaff, seen), 10);
        }
        if (rippling) {
            double reach = Math.max(1, w * (1 - Math.pow(1 - age, 3)));
            int rows = 5, columns = 40;
            for (int i = 0; i < columns; i++) {
                float a = i / (float) columns, b = (i + 1) / (float) columns;
                for (int row = 0; row < rows; row++) {
                    float r0 = row / (float) rows, r1 = (row + 1) / (float) rows;
                    float ay0 = between(shape, a, r0), ay1 = between(shape, a, r1), by0 = between(shape, b, r0), by1 = between(shape, b, r1);
                    AstralGfx.quad(x + a * w, y + ay0 * h, ripple(x + a * w, y + ay0 * h, reach, age), x + b * w, y + by0 * h, ripple(x + b * w, y + by0 * h, reach, age),
                            x + b * w, y + by1 * h, ripple(x + b * w, y + by1 * h, reach, age), x + a * w, y + ay1 * h, ripple(x + a * w, y + ay1 * h, reach, age));
                }
            }
        }
        shapesEnd();
    }

    private static float between(Shape shape, float x, float row) { return shape.top(x) + (shape.bottom(x) - shape.top(x)) * row; }
    private static double wave(double x, double q, double t) { return Math.sin(6 * x + t * .93 + q) * .085 + Math.sin(12 * x - t * 1.17 + q) * .04; }
    private static int ripple(float x, float y, double reach, double age) {
        double d = Math.hypot(x - pressX, y - pressY) / reach;
        double a = d < .77 ? .145 + (.333 - .145) * d / .77 : d < 1 ? .333 * (1 - (d - .77) / .23) : 0;
        return alpha(0xf4ffff, a * (1 - age));
    }

    /** A button made of one of GPT's plates. on keeps it gold; icon and run may be null. */
    static void button(String id, float x, float y, float w, float h, String icon, String label, boolean on, boolean enabled, Runnable run) {
        plate(id, "navlink", "tab_gold", x, y, w, h, icon, label, on ? GOLD : INK, on, enabled, run);
    }

    /** One of a row of choices. */
    static void tab(String id, float x, float y, float w, float h, String label, boolean on, Runnable run) {
        plate(id, "tab", "tab_gold", x, y, w, h, null, label, on ? GOLD : 0xffb1cde7, on, true, run);
    }

    static void plate(String id, String face, String lit, float x, float y, float w, float h, String icon, String label, int color, boolean on, boolean enabled, Runnable run) {
        boolean hover = enabled && over(x, y, w, h);
        float heat = eased("heat" + id, hover ? 1 : 0, .18f), gold = eased("gold" + id, on ? 1 : 0, .2f), before = ResonanceArt.fade;
        if (!enabled) ResonanceArt.fade = before * .45f;
        y -= 2 * heat;
        wide(face, x, y, w, h, 1);
        float shown = Math.max(gold, heat);
        if (shown > .01f && !lit.equals(face)) wide(lit, x, y, w, h, shown);
        if (enabled) currents(id, Shape.SLAB, x, y, w, h, false, 11, heat);
        float size = h >= 44 ? 19 : 17, glyph = icon == null ? 0 : Math.min(33, h * .72f), gap = icon == null || label.isEmpty() ? 0 : Math.min(11, h * .22f);
        label = fit(label, size, w - glyph - gap - 14);
        float wide = glyph + gap + width(label, size), at = x + (w - wide) / 2;
        if (icon != null) lively(icon, at + glyph / 2, y + h / 2, glyph, heat);
        int ink = StatRadar.mix(color, GOLD, heat);
        text(label, at + glyph + gap, y + h / 2 + size * .36f, size, ink);
        ResonanceArt.fade = before;
        if (enabled && run != null) hit(x, y, w, h, run);
    }

    static float buttonWidth(String icon, String label, float least) { return Math.max(least, width(label, 19) + (icon == null ? 0 : 44) + 34); }

    /** Previous and next below a page of a list; both stay quiet at the ends. */
    static void pager(String id, float cx, float y, int page, int pages, java.util.function.IntConsumer go) {
        String label = "Page " + (page + 1) + " / " + pages;
        float half = width(label, 16) / 2;
        centred(label, cx, y + 23, 16, 0xffc2d9ef);
        button(id + "<", cx - half - 88, y, 58, 35, "prev", "", false, page > 0, () -> go.accept(page - 1));
        button(id + ">", cx + half + 30, y, 58, 35, "next", "", false, page + 1 < pages, () -> go.accept(page + 1));
    }

    // ------------------------------------------------------------------ pages

    /** The heading line of a page panel; returns where its content may start. */
    static void bar(String name, String hint, float left, float right, float end, Runnable back) {
        float heat = eased("back" + name, over(left - 4, 146, 44, 44) ? 1 : 0, .18f);
        ResonanceArt.draw(g, "back", left + 5 - 3 * heat, 152, 30, 30);
        hit(left - 4, 146, 44, 44, back);
        title(titleFit(name, 32, end - left - 70), left + 56, 178, 32, CREAM);
        if (!hint.isEmpty()) right(fit(hint, 16, end - left - 80 - titleWidth(name, 32)), end, 174, 16, MUTED);
        rect(left, 202, right - left, 1, 0x9ac8ff, .22);
    }

    /** One fact: its name on the left and its value on the right. */
    static void fact(String label, String value, float x, float y, float w, int color, List<Component> help) {
        boolean hover = over(x, y, w, 48);
        float heat = eased("fact" + label + (int) x + (int) y, hover && help != null ? 1 : 0, .18f);
        frame("fact", x, y, w, 48, 14);
        if (heat > .01f) rect(x + 3, y + 11, 3, 26, color, heat);
        text(label, x + 15, y + 30, 17, 0xffabc4dc);
        boldRight(boldFit(value, 17, w - 46 - width(label, 17)), x + w - 15, y + 30, 17, StatRadar.mix(0xffcdeaff, color, heat));
        if (hover && help != null) tip(help);
    }

    /** Explains what is under the pointer, over everything else. */
    static void tip(List<Component> lines) { tip = lines; }
    static Component line(String text, int color) { return Component.literal(text).withStyle(style -> style.withColor(color & 0xffffff)); }

    /** Draws the explanation asked for during this frame, staying inside the page. */
    static void finish(float pageWidth) {
        if (tip.isEmpty()) return;
        float wide = 0, size = 16;
        for (Component line : tip) wide = Math.max(wide, width(line.getString(), size));
        float w = wide + 36, h = tip.size() * 23 + 22, x = Math.min(mx + 18, pageWidth - w - 8), y = my + 20 + h > 892 ? my - h - 10 : my + 20;
        g.pose().pushPose();
        g.pose().translate(0, 0, 350);
        rect(x + 3, y + 3, w - 6, h - 6, 0x050c1c, .9);
        frame("slot", x, y, w, h, 18);
        float at = y + 30;
        for (Component line : tip) {
            var color = line.getStyle().getColor();
            text(line.getString(), x + 18, at, size, color == null ? INK : 0xff000000 | color.getValue());
            at += 23;
        }
        g.pose().popPose();
    }

    /** Lights drifting over the scene: gold near the water and pale in the sky. */
    static void motes(float width) {
        if (!GachaOptions.Switch.FIREFLIES.on()) return;
        shapes(false);
        for (int i = 0; i < 96; i++) {
            double a = Math.sin(i * 127.1 + 1.7) * 43758.5453, b = Math.sin(i * 311.7 + 4.1) * 24634.6345, c = Math.sin(i * 74.7 + 2.3) * 15731.743;
            a -= Math.floor(a);
            b -= Math.floor(b);
            c -= Math.floor(c);
            double f = c * 6.28, r = .5 + c * 1.6, t = still() ? 0 : time;
            float x = (float) (a * width + Math.sin(t * .45 + f) * 11), y = (float) (b * 730 + Math.sin(t * .6 + f) * 15);
            double seen = .45 + .38 * Math.sin(f + t * r);
            int color = b * 730 > 400 ? 0xffde91 : 0xd0faff;
            AstralGfx.radial(x, y, (float) r + 4.5f, (float) r + 4.5f, color, (float) (seen * .5) * ResonanceArt.fade, new float[] {0, .9f, .35f, .4f, 1, 0}, 10);
            AstralGfx.disc(x, y, (float) r, alpha(color, seen), 10);
        }
        shapesEnd();
    }

    static String number(long value) { return String.format(Locale.ROOT, "%,d", value); }
    static int rank(Object entry) { return Math.clamp((Integer) WishHud30.get(entry, "rank"), 1, 5); }
}
