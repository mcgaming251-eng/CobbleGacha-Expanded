package com.cobbleserverutils.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.TextureUtil;
import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import org.lwjgl.opengl.GL11;
import org.lwjgl.stb.STBTTFontinfo;
import org.lwjgl.stb.STBTruetype;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

/** The heavy lettering on cards: Noto Sans Bold drawn fatter, with a gradient from top to bottom and an optional slant. */
final class PrismType {
    private record Glyph(int x, int y, int width, int height, int left, int top) {}

    private static final int EM = 72, ATLAS = 1024, PAD = 5;
    private static final double WEIGHT = 1.9;
    private static final Map<Integer, Glyph> GLYPHS = new HashMap<>();
    private static STBTTFontinfo font;
    /** Kept, as the reader points into it. */
    private static ByteBuffer data;
    private static boolean failed, changed;
    private static int atlas, nextX, nextY, rowHeight;

    private PrismType() {}

    private static boolean font() {
        if (font != null || failed) return font != null;
        try (var stream = Minecraft.getInstance().getResourceManager().open(PrismArt.file("notosans_bold.ttf"))) {
            byte[] bytes = stream.readAllBytes();
            data = MemoryUtil.memAlloc(bytes.length);
            data.put(bytes).flip();
            var made = STBTTFontinfo.create();
            if (!STBTruetype.stbtt_InitFont(made, data)) throw new IllegalStateException("not a font");
            font = made;
        } catch (Exception | LinkageError failure) {
            failed = true;
            System.err.println("[CobbleGacha] Card font is unavailable, using Minecraft's: " + failure);
        }
        return font != null;
    }

    private static boolean covers(String text) { return font() && text.codePoints().allMatch(code -> STBTruetype.stbtt_FindGlyphIndex(font, code) != 0); }

    private static double advance(int code) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            var wide = stack.mallocInt(1);
            STBTruetype.stbtt_GetCodepointHMetrics(font, code, wide, null);
            return wide.get(0) * STBTruetype.stbtt_ScaleForMappingEmToPixels(font, 1) + .012;
        }
    }

    static double width(String text, double size, double spacing) {
        if (!covers(text)) return Minecraft.getInstance().font.width(text) * size / 9;
        return text.codePoints().mapToDouble(code -> advance(code) * size + spacing).sum();
    }

    /** colors run evenly from the top of the letters to the baseline. */
    static void draw(GuiGraphics g, String text, double x, double baseline, double size, double spacing, double slant, float strength, int... colors) {
        if (text.isEmpty() || strength <= 0) return;
        if (!covers(text)) {
            if (strength < .04) return;
            var pose = g.pose();
            pose.pushPose();
            pose.translate(x, baseline - size * .78, 0);
            pose.scale((float) size / 9, (float) size / 9, 1);
            g.drawString(Minecraft.getInstance().font, text, 0, 0, PrismPen.fade(PrismPen.at(.4, colors), strength), false);
            pose.popPose();
            g.flush();
            return;
        }
        int[] codes = text.codePoints().toArray();
        for (int tries = 0; tries < 2; tries++) {
            boolean fits = true;
            for (int code : codes) fits &= GLYPHS.containsKey(code) || make(code);
            if (fits) break;
            GLYPHS.clear();
            nextX = nextY = rowHeight = 0;
        }
        if (atlas == 0) return;
        if (changed) {
            changed = false;
            GlStateManager._bindTexture(atlas);
            PrismArt.smooth();
        }
        g.flush();
        ResonanceArt.begin(g, atlas);
        double at = x, unit = size / EM;
        for (int code : codes) {
            Glyph glyph = GLYPHS.get(code);
            if (glyph != null && glyph.width > 0) {
                double top = glyph.top * unit, bottom = top + glyph.height * unit, left = at + glyph.left * unit, wide = glyph.width * unit;
                // Cut where the gradient bends, so that each part is one straight blend.
                for (int part = -1; part < colors.length; part++) {
                    double from = part < 0 ? top : Math.max(top, -size + size * part / (colors.length - 1));
                    double to = part == colors.length - 1 ? bottom : Math.min(bottom, -size + size * (part + 1) / (colors.length - 1));
                    if (to - from < 1e-6) continue;
                    corner(left, from, 0, glyph, top, bottom, baseline, size, slant, strength, colors);
                    corner(left, to, 0, glyph, top, bottom, baseline, size, slant, strength, colors);
                    corner(left + wide, to, 1, glyph, top, bottom, baseline, size, slant, strength, colors);
                    corner(left + wide, from, 1, glyph, top, bottom, baseline, size, slant, strength, colors);
                }
            }
            at += advance(code) * size + spacing;
        }
        ResonanceArt.end();
    }

    private static void corner(double x, double y, int side, Glyph glyph, double top, double bottom, double baseline, double size, double slant, float strength, int[] colors) {
        int color = colors.length == 1 ? colors[0] : PrismPen.at(1 + y / size, colors);
        ResonanceArt.corner((float) (x + y * slant), (float) (baseline + y), (glyph.x + side * glyph.width) / (float) ATLAS,
                (float) ((glyph.y + glyph.height * (y - top) / (bottom - top)) / ATLAS), color, strength * (color >>> 24) / 255f, false);
    }

    /** Draws one letter into the atlas; false when the atlas is full. */
    private static boolean make(int code) {
        if (atlas == 0) {
            atlas = TextureUtil.generateTextureId();
            TextureUtil.prepareImage(atlas, 3, ATLAS, ATLAS);
        }
        try (MemoryStack stack = MemoryStack.stackPush()) {
            var x0 = stack.mallocInt(1);
            var y0 = stack.mallocInt(1);
            var x1 = stack.mallocInt(1);
            var y1 = stack.mallocInt(1);
            float scale = STBTruetype.stbtt_ScaleForMappingEmToPixels(font, EM);
            STBTruetype.stbtt_GetCodepointBitmapBox(font, code, scale, scale, x0, y0, x1, y1);
            int w = x1.get(0) - x0.get(0), h = y1.get(0) - y0.get(0);
            if (w <= 0 || h <= 0) {
                GLYPHS.put(code, new Glyph(0, 0, 0, 0, 0, 0));
                return true;
            }
            int wide = w + 2 * PAD, high = h + 2 * PAD;
            if (nextX + wide > ATLAS) {
                nextX = 0;
                nextY += rowHeight;
                rowHeight = 0;
            }
            if (nextY + high > ATLAS) return false;
            ByteBuffer shape = MemoryUtil.memCalloc(w * h), colour = MemoryUtil.memCalloc(wide * high * 4);
            try {
                STBTruetype.stbtt_MakeCodepointBitmap(font, shape, w, h, w, scale, scale, code);
                int reach = (int) Math.ceil(WEIGHT + .5);
                for (int y = 0; y < high; y++) for (int x = 0; x < wide; x++) {
                    double best = 0;
                    for (int dy = -reach; dy <= reach; dy++) for (int dx = -reach; dx <= reach; dx++) {
                        int sx = x - PAD + dx, sy = y - PAD + dy;
                        double near = Math.min(1, WEIGHT + .5 - Math.hypot(dx, dy));
                        if (near > 0 && sx >= 0 && sy >= 0 && sx < w && sy < h) best = Math.max(best, near * (shape.get(sy * w + sx) & 255));
                    }
                    int a = (int) Math.round(best);
                    colour.putInt((y * wide + x) * 4, a << 24 | a << 16 | a << 8 | a);
                }
                GlStateManager._bindTexture(atlas);
                PrismArt.plainUnpack();
                GL11.glTexSubImage2D(GL11.GL_TEXTURE_2D, 0, nextX, nextY, wide, high, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, colour);
            } finally {
                MemoryUtil.memFree(shape);
                MemoryUtil.memFree(colour);
            }
            GLYPHS.put(code, new Glyph(nextX, nextY, wide, high, x0.get(0) - PAD, y0.get(0) - PAD));
            nextX += wide;
            rowHeight = Math.max(rowHeight, high);
            changed = true;
            return true;
        }
    }
}
