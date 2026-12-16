package com.cobbleserverutils.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.DoubleConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/**
 * GPT's neon editor kit: nine-slice panels, cards, rows, buttons, fields and sliders for every editor and admin screen.
 * Ice is navigation, mint is a positive action or the chosen tab, violet is a secondary tool, red stops or deletes and
 * gold is special emphasis.
 */
public final class NeonSkin {
    private NeonSkin() {}

    public enum Tone {
        ICE(0xff62e4ff), MINT(0xff67ffcf), VIOLET(0xffcf9eff), RED(0xffff869f), GOLD(0xffffce76);
        public final int color;
        final String key = name().toLowerCase(Locale.ROOT);
        Tone(int color) { this.color = color; }
    }

    public static final int BODY = 0xffeaf8ff, LABEL = 0xffb1c9e2, HEADING = 0xff83e8ff, OFF = 0xff72859e, RULE = 0xff274263;
    private static final ResourceLocation SKY = ResourceLocation.fromNamespaceAndPath("cobblegacha_astral", "textures/gui/sky.png");
    private static final Map<String, ResourceLocation> TEXTURES = new HashMap<>();

    /** Source width, height and cap sizes from GPT's slices.json, per texture family. */
    private enum Family {
        PANEL(224, 144, 52, 40), BANNER(192, 100, 42, 32), CARD(160, 112, 34, 28), BUTTON(200, 64, 36, 28), ROW(192, 64, 26, 22),
        FIELD(156, 60, 20, 18), TRACK(112, 28, 14, 12), FILL(96, 20, 10, 9);
        final int w, h, cx, cy;
        Family(int w, int h, int cx, int cy) { this.w = w; this.h = h; this.cx = cx; this.cy = cy; }
    }

    /** GPT's page draws caps at half size on a 1440 wide page; the editors use a 960 wide canvas, so a third matches it. */
    private static final float CAP = 1 / 3f;

    // ------------------------------------------------------------------ where the kit applies

    /** Whether the open screen is an editor. Player screens share some helpers and keep their own look. */
    public static boolean on() {
        var screen = Minecraft.getInstance().screen;
        if (screen instanceof NeonEditor editor) return editor.neon();
        return screen instanceof com.cobbleserverutils.GachaScreen
                && (com.cobbleserverutils.banner.BannerEditorHooks.isOpen() || com.cobbleserverutils.banner.PokemonSettingsUi375.isOpen()
                || com.cobbleserverutils.quest.QuestClient67.editorModalOpen());
    }

    public static boolean still() { return !GachaOptions.menuMotion() || Minecraft.getInstance().options.screenEffectScale().get() <= 0; }
    /** Asked of the window itself: Minecraft only keeps track of a held button while no screen is open. */
    static boolean pressing() {
        return org.lwjgl.glfw.GLFW.glfwGetMouseButton(Minecraft.getInstance().getWindow().getWindow(), org.lwjgl.glfw.GLFW.GLFW_MOUSE_BUTTON_LEFT) == org.lwjgl.glfw.GLFW.GLFW_PRESS;
    }

    // ------------------------------------------------------------------ nine-slice

    private static ResourceLocation tex(String name) {
        return TEXTURES.computeIfAbsent(name, n -> ResourceLocation.fromNamespaceAndPath("cobblegacha_astral", "textures/neon/" + n + ".png"));
    }

    private static void nine(GuiGraphics g, Family f, String name, int x, int y, int w, int h, float alpha) {
        nine(g, tex(name), f.w, f.h, f.cx, f.cy, x, y, w, h, alpha);
    }

    /** A nine-slice from a texture of the given source size and caps, drawn as one mesh. */
    static void nine(GuiGraphics g, ResourceLocation texture, int tw, int th, int capX, int capY, int x, int y, int w, int h, float alpha) {
        if (w < 2 || h < 2 || alpha <= 0) return;
        float k = Math.min(CAP, Math.min(w / 2f / capX, h / 2f / capY));
        float cx = capX * k, cy = capY * k, u = capX / (float) tw, v = capY / (float) th;
        float[] xs = {x, x + cx, x + w - cx, x + w}, ys = {y, y + cy, y + h - cy, y + h}, us = {0, u, 1 - u, 1}, vs = {0, v, 1 - v, 1};
        begin(g, texture);
        var m = g.pose().last().pose();
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        int c = ((int) (Math.min(1, alpha) * 255) << 24) | 0xffffff;
        for (int i = 0; i < 3; i++) for (int j = 0; j < 3; j++) {
            if (xs[i + 1] - xs[i] < .01f || ys[j + 1] - ys[j] < .01f) continue;
            b.addVertex(m, xs[i], ys[j], 0).setUv(us[i], vs[j]).setColor(c);
            b.addVertex(m, xs[i], ys[j + 1], 0).setUv(us[i], vs[j + 1]).setColor(c);
            b.addVertex(m, xs[i + 1], ys[j + 1], 0).setUv(us[i + 1], vs[j + 1]).setColor(c);
            b.addVertex(m, xs[i + 1], ys[j], 0).setUv(us[i + 1], vs[j]).setColor(c);
        }
        end(b);
    }

    static void whole(GuiGraphics g, ResourceLocation texture, float x, float y, float w, float h, float u0, float v0, float u1, float v1) {
        begin(g, texture);
        var m = g.pose().last().pose();
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        b.addVertex(m, x, y, 0).setUv(u0, v0).setColor(-1);
        b.addVertex(m, x, y + h, 0).setUv(u0, v1).setColor(-1);
        b.addVertex(m, x + w, y + h, 0).setUv(u1, v1).setColor(-1);
        b.addVertex(m, x + w, y, 0).setUv(u1, v0).setColor(-1);
        end(b);
    }

    private static void begin(GuiGraphics g, ResourceLocation texture) {
        g.flush();
        RenderSystem.setShaderTexture(0, texture);
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
    }

    private static void end(BufferBuilder b) {
        MeshData data = b.build();
        if (data != null) BufferUploader.drawWithShader(data);
    }

    // ------------------------------------------------------------------ surfaces

    /** The dark starry page behind every editor. */
    public static void backdrop(GuiGraphics g, int w, int h) { sky(g, w, h, 0xd204091b, 0xe205091b); }

    static void sky(GuiGraphics g, int w, int h, int top, int bottom) {
        g.fill(0, 0, w, h, 0xff04091b);
        float wide = w / (float) Math.max(1, h) / (1920f / 1080f);
        float u = wide < 1 ? (1 - wide) / 2 : 0, v = wide > 1 ? (1 - 1 / wide) / 2 : 0;
        whole(g, SKY, 0, 0, w, h, u, v, 1 - u, 1 - v);
        g.fillGradient(0, 0, w, h, top, bottom);
    }

    public static void panel(GuiGraphics g, int x, int y, int w, int h) { nine(g, Family.PANEL, "panel", x, y, w, h, 1); }
    public static void card(GuiGraphics g, int x, int y, int w, int h, Tone tone) { nine(g, Family.CARD, "card_" + tone.key, x, y, w, h, 1); }
    /** The hollow hero frame; draw the banner art first. */
    public static void banner(GuiGraphics g, int x, int y, int w, int h) { nine(g, Family.BANNER, "banner", x, y, w, h, 1); }
    public static void row(GuiGraphics g, int x, int y, int w, int h, Tone tone, boolean lit) {
        nine(g, Family.ROW, "row_" + tone.key + (lit ? "_selected" : "_idle"), x, y, w, h, 1);
    }
    public static void well(GuiGraphics g, int x, int y, int w, int h, String state) { nine(g, Family.FIELD, "field_" + state, x, y, w, h, 1); }
    public static void rule(GuiGraphics g, int x, int y, int w) { g.fill(x, y, x + w, y + 1, RULE); }

    /** A popup or tooltip: the card over a solid base, so what is underneath does not show through. */
    public static void popup(GuiGraphics g, int x, int y, int w, int h, Tone tone) {
        g.fill(x + 3, y + 1, x + w - 3, y + h - 1, 0xff07101f);
        g.fill(x + 1, y + 3, x + w - 1, y + h - 3, 0xff07101f);
        card(g, x, y, w, h, tone);
    }

    /** A slim read-only or scrollbar handle. */
    public static void scrollbar(GuiGraphics g, int x, int y, int w, int h, int top, int thumb) {
        g.fill(x, y, x + w, y + h, 0xff0a1730);
        g.fill(x, top, x + w, top + thumb, 0xff3f8fb0);
        g.fill(x, top, x + 1, top + thumb, Tone.ICE.color);
    }

    /** A square picture drawn whole, such as a mod's logo. */
    public static void picture(GuiGraphics g, ResourceLocation texture, int x, int y, int size) { whole(g, texture, x, y, size, size, 0, 0, 1, 1); }

    // ------------------------------------------------------------------ text

    static Component display(String text) { return AstralLoom.display(text); }

    /** A page or dialog title in GPT's font with the glowing slash. */
    public static void title(GuiGraphics g, String text, int x, int y, float scale) {
        float h = 11 * scale, w = 3.6f * scale, skew = 4.2f * scale;
        AstralGfx.begin(g, false);
        for (int glow = 3; glow >= 0; glow--) {
            int c = glow == 0 ? 0xff52e8ff : AstralGfx.argb(0x22ccff, .12f);
            float e = glow * 1.2f;
            AstralGfx.quad(x + skew - e, y - 1 - e, c, x + skew + w + e, y - 1 - e, c, x + w + e, y + h - 1 + e, c, x - e, y + h - 1 + e, c);
        }
        AstralGfx.end();
        AstralLoom.label(g, text, x + skew + w + 4 * scale, y, scale, BODY);
    }

    /** A section heading in GPT's font. */
    public static void heading(GuiGraphics g, String text, float x, float y) { AstralLoom.label(g, text, x, y, 1, HEADING); }
    public static void heading(GuiGraphics g, String text, float x, float y, int color) { AstralLoom.label(g, text, x, y, 1, color); }
    public static int headingWidth(String text) { return WishHud30.font().width(display(text)); }

    public static void bigHeading(GuiGraphics g, String text, float x, float y, float scale) { AstralLoom.label(g, text, x, y, scale, BODY); }

    /** The dark side behind a hero banner's name, fading into the artwork. */
    public static void heroShade(GuiGraphics g, int x, int y, int w, int h) {
        AstralGfx.begin(g, false);
        AstralGfx.hgrad(x, y, x + w * .5f, y + h, 0xf003091b, 0x9003091b);
        AstralGfx.hgrad(x + w * .5f, y, x + w, y + h, 0x9003091b, 0x0003091b);
        AstralGfx.end();
    }

    /** Moves an older label colour onto the kit's palette, keeping what it meant: gold, green, red, violet, quiet or bright. */
    public static int tint(int argb) {
        int r = argb >> 16 & 255, gr = argb >> 8 & 255, b = argb & 255, max = Math.max(r, Math.max(gr, b)), min = Math.min(r, Math.min(gr, b));
        int alpha = argb & 0xff000000;
        if (alpha == 0) alpha = 0xff000000;
        if (max < 125) return alpha | OFF & 0xffffff;
        float sat = max == 0 ? 0 : (max - min) / (float) max;
        if (sat < .2f) return alpha | (max > 205 ? BODY : LABEL) & 0xffffff;
        float d = max - min, hue = max == r ? ((gr - b) / d + 6) % 6 : max == gr ? (b - r) / d + 2 : (r - gr) / d + 4;
        hue *= 60;
        int to;
        if (hue >= 22 && hue < 68) to = Tone.GOLD.color;
        else if (hue >= 68 && hue < 174) to = Tone.MINT.color;
        else if (hue >= 174 && hue < 238) to = sat > .45f && max > 190 ? HEADING : LABEL;
        else if (hue >= 238 && hue < 312) to = Tone.VIOLET.color;
        else to = Tone.RED.color;
        return alpha | to & 0xffffff;
    }

    /** Old all-caps captions read as sentence case; white text is what the user typed and stays untouched. */
    public static String caption(String label, int argb) { return (argb & 0xffffff) == 0xffffff ? label : ScheduleSkin.display(label); }

    public static void text(GuiGraphics g, String label, int x, int y, int argb) {
        g.drawString(WishHud30.font(), caption(label, argb), x, y, tint(argb), false);
    }

    // ------------------------------------------------------------------ buttons

    /** The tone for a button, read from its label. */
    public static Tone tone(String label) {
        String l = label == null ? "" : label.trim().toUpperCase(Locale.ROOT);
        if (l.startsWith("> ")) return Tone.MINT;
        switch (l) {
            case "LEGENDARY", "X", "CLOSE", "STOP": return Tone.RED;
            case "ULTRA", "RATE-UP", "RND ON": return Tone.GOLD;
            case "EPIC", "ADMIN TOOLS", "IV SETTINGS", "BACKGROUNDS", "BACKGROUND SETTINGS", "POKEMON EDITOR", "COPY MAIN HAND", "COPY OFF HAND", "EDIT COPY": return Tone.VIOLET;
            case "COMMON", "DONE", "START", "START NOW", "ON", "AVAILABLE": return Tone.MINT;
            default:
        }
        if (l.contains("DELETE") || l.startsWith("REMOVE") || l.startsWith("CLEAR") || l.startsWith("DISCARD") || l.contains("DISABLE") || l.contains("RESET") || l.startsWith("ZERO ")
                || l.startsWith("PAUSE") || l.startsWith("STOP ") || l.startsWith("END AND") || l.startsWith("CANCEL SCHEDULED") || l.endsWith(": OFF")) return Tone.RED;
        if (l.equals("CANCEL") || l.startsWith("CANCEL ")) return Tone.RED;
        if (l.startsWith("DUPLICATE") || l.contains("RANDOM") || l.contains("MANAGE")) return Tone.VIOLET;
        if (l.startsWith("+ ") || l.startsWith("SAVE") || l.startsWith("APPLY") || l.startsWith("CONFIRM") || l.startsWith("CREATE") || l.startsWith("PUBLISH") || l.startsWith("ADD") || l.startsWith("USE ")
                || l.startsWith("INCLUDED") || l.startsWith("RUN ") || l.startsWith("GENERATE") || l.startsWith("NEW ") || l.startsWith("UPLOAD") || l.startsWith("✓ ")
                || l.contains("ENABLE") || l.endsWith(": ON") || l.startsWith("SCHEDULE ")) return Tone.MINT;
        return Tone.ICE;
    }

    private static final Map<String, Long> HOVERED = new LinkedHashMap<>(16, .75f, true) {
        @Override protected boolean removeEldestEntry(Map.Entry<String, Long> eldest) { return size() > 64; }
    };
    private static final Map<String, Long> LAST = new HashMap<>();

    public static void button(GuiGraphics g, int x, int y, int w, int h, String label, boolean enabled, boolean hover) {
        button(g, x, y, w, h, label, tone(label), enabled, hover);
    }

    /** A button with its label. A leading "> " is the old selected marker: it is dropped and the button stays lit. */
    public static void button(GuiGraphics g, int x, int y, int w, int h, String label, Tone tone, boolean enabled, boolean hover) {
        String text = label == null ? "" : label;
        boolean chosen = text.startsWith("> ");
        if (chosen) { text = text.substring(2); tone = Tone.MINT; }
        frame(g, x, y, w, h, tone, enabled, hover, chosen);
        Font font = WishHud30.font();
        String shown = fit(font, ScheduleSkin.display(text), w - (w < 40 ? 4 : 14));
        g.drawString(font, shown, x + (w - font.width(shown)) / 2, y + (h - 7) / 2, enabled ? BODY : OFF, enabled);
    }

    private static long pointed;
    /** Notes that the pointer is on something that can be clicked, drawn just now. */
    static void point() { pointed = System.nanoTime(); }
    /** The click sound for editors that find their own buttons: only when the pointer was on one in the last frame or two. */
    public static void clicked() {
        if (System.nanoTime() - pointed > 250_000_000L) return;
        pointed = System.nanoTime() - 1_000_000_000L;
        GachaOptions.click();
    }

    /** Only the button, for callers that draw their own content on top. */
    public static void frame(GuiGraphics g, int x, int y, int w, int h, Tone tone, boolean enabled, boolean hover, boolean chosen) {
        String state = !enabled ? "disabled" : hover && pressing() ? "pressed" : hover || chosen ? "hover" : "idle";
        nine(g, Family.BUTTON, "button_" + tone.key + "_" + state, x, y, w, h, 1);
        sheen(g, x, y, w, h, enabled && hover);
        if (enabled && hover) point();
    }

    /** One faint diagonal sweep each time the pointer arrives. */
    static void sheen(GuiGraphics g, int x, int y, int w, int h, boolean hover) {
        String key = x + ":" + y + ":" + w;
        long now = net.minecraft.Util.getMillis();
        if (!hover) { if (!LAST.isEmpty()) LAST.remove(key); return; }
        // A button that was not hovered a moment ago starts a fresh sweep, also after the screen changed.
        Long seen = LAST.put(key, now);
        if (seen == null || now - seen > 250) HOVERED.put(key, now);
        if (LAST.size() > 64) LAST.clear();
        Long start = HOVERED.get(key);
        if (start == null || now - start >= 1200 || still()) return;
        double t = (now - start) / 1200.0, eased = 1 - Math.pow(1 - t, 3);
        float lean = h * .36f, band = Math.max(14, w * .15f), left = x + 4, right = x + w - 4, cx = (float) (x + w * (-.4 + 1.8 * eased));
        int clear = 0x00bfefff, lit = 0x30bfefff;
        AstralGfx.begin(g, false);
        // Thin rows keep the slanted band inside the button.
        for (int i = 2; i < h - 2; i++) {
            float c = cx + lean * (1 - 2f * i / h);
            strip(c - band, c, left, right, y + i, clear, lit);
            strip(c, c + band, left, right, y + i, lit, clear);
        }
        AstralGfx.end();
    }

    private static void strip(float x0, float x1, float left, float right, float y, int c0, int c1) {
        float a = Math.max(x0, left), b = Math.min(x1, right);
        if (b <= a) return;
        AstralGfx.hgrad(a, y, b, y + 1, mix(c0, c1, (a - x0) / (x1 - x0)), mix(c0, c1, (b - x0) / (x1 - x0)));
    }

    private static int mix(int a, int b, float p) {
        int alpha = Math.round((a >>> 24) + ((b >>> 24) - (a >>> 24)) * p);
        return alpha << 24 | a & 0xffffff;
    }

    public static String fit(Font font, String text, int width) {
        if (font.width(text) <= width) return text;
        return font.plainSubstrByWidth(text, Math.max(1, width - 5)).stripTrailing() + (width > 24 ? ".." : "");
    }

    /** A list entry: coloured edge, name on the left and an optional state on the right. */
    public static void entry(GuiGraphics g, int x, int y, int w, int h, String name, String state, Tone tone, boolean selected, boolean hover) {
        row(g, x, y, w, h, tone, selected || hover);
        if (hover) point();
        Font font = WishHud30.font();
        int stateWidth = 0;
        if (!state.isEmpty()) {
            var pose = g.pose();
            stateWidth = (int) (font.width(state) * .8f) + 10;
            pose.pushPose();
            pose.translate(x + w - stateWidth + 3, y + (h - 6) / 2f, 0);
            pose.scale(.8f, .8f, 1);
            g.drawString(font, state, 0, 0, tone.color, false);
            pose.popPose();
        }
        g.drawString(font, fit(font, name, w - 14 - stateWidth), x + 9, y + (h - 7) / 2, BODY, selected);
    }

    // ------------------------------------------------------------------ sliders

    private static final int TRACK = 8, THUMB_W = 12, THUMB_H = 16;
    private static String grabbed = "";
    private static boolean press;
    private static int pressAge;
    private static double pressX, pressY;

    /** Call at the start of a frame that draws sliders: a click that no slider took is forgotten. */
    public static void beginSliders() {
        if (press && ++pressAge > 1) press = false;
        if (!pressing() && !press) grabbed = "";
    }

    /** Hands a click to the sliders, in the same coordinates they are drawn in. */
    public static void press(double x, double y) { press = true; pressAge = 0; pressX = x; pressY = y; }

    /** A slider that follows the mouse. Value is 0 to 1; the caller rounds to its own steps. */
    public static void slider(GuiGraphics g, String id, int x, int centre, int w, double value, Tone tone, boolean enabled, int mx, int my, DoubleConsumer set) {
        boolean over = enabled && mx >= x - 2 && mx < x + w + 2 && my >= centre - 10 && my < centre + 10;
        if (enabled && press && pressX >= x - 2 && pressX < x + w + 2 && pressY >= centre - 10 && pressY < centre + 10) {
            press = false;
            grabbed = id;
            set.accept(at(pressX, x, w));
        } else if (enabled && grabbed.equals(id) && pressing()) set.accept(at(mx, x, w));
        boolean held = grabbed.equals(id) && pressing();
        drawSlider(g, x, centre, w, value, tone, !enabled ? "disabled" : held ? "pressed" : over ? "hover" : "idle");
    }

    public static double at(double mouse, int x, int w) { return Math.max(0, Math.min(1, (mouse - x - THUMB_W / 2.0) / Math.max(1, w - THUMB_W))); }

    public static void drawSlider(GuiGraphics g, int x, int centre, int w, double value, Tone tone, String state) {
        double t = Math.max(0, Math.min(1, value));
        int thumb = x + (int) Math.round(t * (w - THUMB_W));
        bar(g, x, centre, w, t >= 1 ? w - 2 : t <= 0 ? 0 : thumb + THUMB_W / 2 - x - 1, tone, state.equals("disabled"));
        whole(g, tex("thumb_" + tone.key + "_" + state), thumb, centre - THUMB_H / 2, THUMB_W, THUMB_H, 0, 0, 1, 1);
    }

    /** A read-only bar in the slider's style, without the handle. */
    public static void meter(GuiGraphics g, int x, int centre, int w, double value, Tone tone) {
        double t = Math.max(0, Math.min(1, value));
        bar(g, x, centre, w, (int) Math.round(t * (w - 2)), tone, false);
    }

    /** The track with its fill cut off at the given inner width, so the fill's own ends are never squeezed. */
    private static void bar(GuiGraphics g, int x, int centre, int w, int filled, Tone tone, boolean dim) {
        int y = centre - TRACK / 2;
        nine(g, Family.TRACK, "track", x, y, w, TRACK, 1);
        if (filled <= 0) return;
        int[] clip = EditorBounds44.clip(g.pose().last().pose(), x + 1, y, Math.min(filled, w - 2), TRACK);
        g.enableScissor(clip[0], clip[1], clip[2], clip[3]);
        try { nine(g, Family.FILL, "fill_" + tone.key, x + 1, y + 1, w - 2, TRACK - 2, dim ? .35f : 1); }
        finally { g.disableScissor(); }
    }

    // ------------------------------------------------------------------ text boxes

    interface Frame { void draw(GuiGraphics g, int[] box, String state); }
    private static final Frame WELL = (g, box, state) -> well(g, box[0], box[1], box[2], box[3], state);

    /** A text box in the kit's field. The text sits centred; the whole frame takes the click. */
    public static EditBox field(Font font, int x, int y, int w, int h, Component label) { return new Field(font, x, y, w, h, 6, label, WELL); }
    static EditBox framed(Font font, int x, int y, int w, int h, int pad, Component label, Frame frame) { return new Field(font, x, y, w, h, pad, label, frame); }

    /** The same box, shown red while it does not hold a number in the given range. */
    public static EditBox number(Font font, int x, int y, int w, int h, Component label, double min, double max) {
        var field = new Field(font, x, y, w, h, 6, label, WELL);
        field.check = value -> {
            try { double n = Double.parseDouble(value.trim()); return n >= min && n <= max; } catch (NumberFormatException e) { return false; }
        };
        return field;
    }

    private static final class Field extends EditBox {
        java.util.function.Predicate<String> check = value -> true;

        private final int pad;
        private final Frame frame;

        Field(Font font, int x, int y, int w, int h, int pad, Component label, Frame frame) {
            super(font, x + pad, y, w - pad * 2, h, label);
            this.pad = pad;
            this.frame = frame;
            setBordered(false);
            setTextColor(BODY);
            setTextColorUneditable(OFF);
        }

        private boolean inFrame(double mx, double my) {
            return active && visible && mx >= getX() - pad && mx < getX() + getWidth() + pad && my >= getY() && my < getY() + getHeight();
        }
        @Override protected boolean clicked(double mx, double my) { return inFrame(mx, my); }
        @Override public boolean isMouseOver(double mx, double my) { return inFrame(mx, my); }

        @Override public void renderWidget(GuiGraphics g, int mx, int my, float dt) {
            frame.draw(g, new int[]{getX() - pad, getY(), getWidth() + pad * 2, getHeight()}, !active ? "disabled" : !check.test(getValue()) ? "invalid" : isFocused() ? "focus" : "idle");
            // A box without vanilla's border puts its text at the top edge, so it is moved down to the middle.
            g.pose().pushPose();
            g.pose().translate(0, (getHeight() - 8) / 2f, 0);
            try { super.renderWidget(g, mx, my, dt); } finally { g.pose().popPose(); }
        }
    }
}
