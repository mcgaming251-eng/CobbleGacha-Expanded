package com.cobbleserverutils.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.TextureUtil;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.stb.STBTTFontinfo;
import org.lwjgl.stb.STBTruetype;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

/**
 * Text for the Celestial Resonance menu, drawn from its own fonts at exactly the size it has on the screen, so it is
 * as sharp as on a web page. Words with letters these fonts lack use Minecraft's font.
 */
final class ResonanceText {
    enum Face {
        BODY("body"), BOLD("bold"), TITLE("title");
        private final String file;
        private STBTTFontinfo info;
        /** Kept, as the reader points into it. */
        private ByteBuffer data;
        private boolean failed;
        Face(String file) { this.file = file; }

        private STBTTFontinfo info() {
            if (info != null || failed) return info;
            try (var stream = Minecraft.getInstance().getResourceManager().open(ResourceLocation.fromNamespaceAndPath("cobbleserverutils", "resonance/" + file + ".ttf"))) {
                byte[] bytes = stream.readAllBytes();
                data = MemoryUtil.memAlloc(bytes.length);
                data.put(bytes).flip();
                var made = STBTTFontinfo.create();
                if (!STBTruetype.stbtt_InitFont(made, data)) throw new IllegalStateException("not a font");
                info = made;
            } catch (Exception | LinkageError failure) {
                failed = true;
                System.err.println("[CobbleGacha] Menu font " + file + " is unavailable, using Minecraft's: " + failure);
            }
            return info;
        }
    }

    private record Key(Face face, int size, int code, int part) {}
    private record Glyph(int x, int y, int width, int height, int left, int top) {}
    private record Plain(Face face, int code) {}

    private static final int ATLAS = 2048, PARTS = 4;
    private static final Map<Key, Glyph> GLYPHS = new HashMap<>();
    /** Advance widths for a font one unit high, and whether the font has the letter at all. */
    private static final Map<Plain, Float> ADVANCE = new HashMap<>();
    private static int atlas, nextX, nextY, rowHeight;

    private ResonanceText() {}

    private static net.minecraft.client.gui.Font game() { return Minecraft.getInstance().font; }

    private static float unit(Face face) { return STBTruetype.stbtt_ScaleForMappingEmToPixels(face.info, 1); }

    private static float advance(Face face, int code) {
        return ADVANCE.computeIfAbsent(new Plain(face, code), key -> {
            if (STBTruetype.stbtt_FindGlyphIndex(face.info, code) == 0) return -1f;
            try (MemoryStack stack = MemoryStack.stackPush()) {
                var wide = stack.mallocInt(1);
                STBTruetype.stbtt_GetCodepointHMetrics(face.info, code, wide, null);
                return wide.get(0) * unit(face);
            }
        });
    }

    private static boolean covers(Face face, String text) {
        if (face.info() == null) return false;
        for (int i = 0; i < text.length(); i += Character.charCount(text.codePointAt(i))) if (advance(face, text.codePointAt(i)) < 0) return false;
        return true;
    }

    /** Text as the player reads it, without Minecraft's colour codes. */
    static String clean(String text) { return text == null ? "" : text.replaceAll("§.", "").replaceAll("\\p{Cntrl}", ""); }

    static float width(Face face, float size, String text) { return width(face, size, text, 0); }

    static float width(Face face, float size, String text, float spacing) {
        if (!covers(face, text)) return game().width(text) * size / 10;
        float wide = 0;
        for (int i = 0; i < text.length(); ) {
            int code = text.codePointAt(i);
            i += Character.charCount(code);
            wide += advance(face, code) * size + spacing;
            if (i < text.length()) wide += kern(face, code, text.codePointAt(i)) * size;
        }
        return Math.max(0, wide - spacing);
    }

    private static float kern(Face face, int code, int next) { return STBTruetype.stbtt_GetCodepointKernAdvance(face.info, code, next) * unit(face); }

    static String fit(Face face, float size, String text, float width) {
        if (width(face, size, text) <= width) return text;
        int keep = text.length();
        while (keep > 0 && width(face, size, text.substring(0, keep).stripTrailing() + "...") > width) keep--;
        return keep == 0 ? "" : text.substring(0, keep).stripTrailing() + "...";
    }

    static List<String> wrap(Face face, float size, String text, float width) {
        var lines = new ArrayList<String>();
        var line = new StringBuilder();
        for (String word : text.split(" ")) {
            if (!line.isEmpty() && width(face, size, line + " " + word) > width) {
                lines.add(line.toString());
                line.setLength(0);
            }
            if (!line.isEmpty()) line.append(' ');
            line.append(word);
        }
        if (!line.isEmpty()) lines.add(line.toString());
        return lines;
    }

    static void draw(GuiGraphics g, Face face, String text, float x, float baseline, float size, int argb) { draw(g, face, text, x, baseline, size, argb, 0); }

    static void centred(GuiGraphics g, Face face, String text, float cx, float baseline, float size, int argb) { draw(g, face, text, cx - width(face, size, text) / 2, baseline, size, argb, 0); }

    static void right(GuiGraphics g, Face face, String text, float right, float baseline, float size, int argb) { draw(g, face, text, right - width(face, size, text), baseline, size, argb, 0); }

    /** spacing is extra room between letters. */
    static void draw(GuiGraphics g, Face face, String text, float x, float baseline, float size, int argb, float spacing) {
        if (text.isEmpty()) return;
        float strength = (argb >>> 24) / 255f;
        if (!covers(face, text)) {
            float alpha = strength * ResonanceArt.fade;
            if (alpha < .03f) return;
            var pose = g.pose();
            pose.pushPose();
            pose.translate(x, baseline - size * .7f, 0);
            pose.scale(size / 10, size / 10, 1);
            g.drawString(game(), text, 0, 0, Math.round(alpha * 255) << 24 | argb & 0xffffff, false);
            pose.popPose();
            g.flush();
            return;
        }
        // Screen pixels, where every letter is placed to a quarter of one.
        Matrix4f m = g.pose().last().pose();
        double gui = Minecraft.getInstance().getWindow().getGuiScale();
        float scaleX = (float) (m.m00() * gui), scaleY = (float) (m.m11() * gui);
        if (scaleX <= 0 || scaleY <= 0) return;
        int pixels = Math.max(5, Math.min(400, Math.round(size * scaleY)));
        float startX = (float) ((m.m00() * x + m.m30()) * gui), line = Math.round((m.m11() * baseline + m.m31()) * gui);
        // Any letter still missing from the atlas is drawn into it before the batch starts.
        for (int tries = 0; tries < 2 && !prepare(face, text, startX, scaleX, size, pixels, spacing); tries++) clear();
        if (atlas == 0) return;
        ResonanceArt.begin(g, atlas);
        float at = startX;
        for (int i = 0; i < text.length(); ) {
            int code = text.codePointAt(i);
            i += Character.charCount(code);
            int whole = (int) Math.floor(at), part = Math.min(PARTS - 1, (int) ((at - whole) * PARTS));
            Glyph glyph = GLYPHS.get(new Key(face, pixels, code, part));
            if (glyph != null && glyph.width > 0) {
                float left = (float) (((whole + glyph.left) / gui - m.m30()) / m.m00()), top = (float) (((line + glyph.top) / gui - m.m31()) / m.m11());
                float w = glyph.width / scaleX, h = glyph.height / scaleY, u0 = glyph.x / (float) ATLAS, v0 = glyph.y / (float) ATLAS, u1 = (glyph.x + glyph.width) / (float) ATLAS, v1 = (glyph.y + glyph.height) / (float) ATLAS;
                ResonanceArt.corner(left, top, u0, v0, argb, strength, false);
                ResonanceArt.corner(left, top + h, u0, v1, argb, strength, false);
                ResonanceArt.corner(left + w, top + h, u1, v1, argb, strength, false);
                ResonanceArt.corner(left + w, top, u1, v0, argb, strength, false);
            }
            at += (advance(face, code) * size + spacing) * scaleX;
            if (i < text.length()) at += kern(face, code, text.codePointAt(i)) * size * scaleX;
        }
        ResonanceArt.end();
    }

    private static boolean prepare(Face face, String text, float at, float scaleX, float size, int pixels, float spacing) {
        for (int i = 0; i < text.length(); ) {
            int code = text.codePointAt(i);
            i += Character.charCount(code);
            int part = Math.min(PARTS - 1, (int) ((at - Math.floor(at)) * PARTS));
            var key = new Key(face, pixels, code, part);
            if (!GLYPHS.containsKey(key)) {
                Glyph made = make(key);
                if (made == null) return false;
                GLYPHS.put(key, made);
            }
            at += (advance(face, code) * size + spacing) * scaleX;
            if (i < text.length()) at += kern(face, code, text.codePointAt(i)) * size * scaleX;
        }
        return true;
    }

    private static void clear() {
        GLYPHS.clear();
        nextX = nextY = 0;
        rowHeight = 0;
    }

    /** Draws one letter into the atlas; null when the atlas is full. */
    private static Glyph make(Key key) {
        if (atlas == 0) {
            atlas = TextureUtil.generateTextureId();
            TextureUtil.prepareImage(atlas, ATLAS, ATLAS);
            GlStateManager._bindTexture(atlas);
            GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
            GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
            clear();
        }
        try (MemoryStack stack = MemoryStack.stackPush()) {
            var x0 = stack.mallocInt(1);
            var y0 = stack.mallocInt(1);
            var x1 = stack.mallocInt(1);
            var y1 = stack.mallocInt(1);
            float scale = STBTruetype.stbtt_ScaleForMappingEmToPixels(key.face.info, key.size), shift = key.part / (float) PARTS;
            STBTruetype.stbtt_GetCodepointBitmapBoxSubpixel(key.face.info, key.code, scale, scale, shift, 0, x0, y0, x1, y1);
            int w = x1.get(0) - x0.get(0), h = y1.get(0) - y0.get(0);
            if (w <= 0 || h <= 0) return new Glyph(0, 0, 0, 0, 0, 0);
            if (nextX + w + 2 > ATLAS) {
                nextX = 0;
                nextY += rowHeight;
                rowHeight = 0;
            }
            if (nextY + h + 2 > ATLAS) return null;
            // One empty pixel all round, so that smoothing never picks up a neighbour.
            ByteBuffer shape = MemoryUtil.memCalloc(w * h), colour = MemoryUtil.memCalloc((w + 2) * (h + 2) * 4);
            try {
                STBTruetype.stbtt_MakeCodepointBitmapSubpixel(key.face.info, shape, w, h, w, scale, scale, shift, 0, key.code);
                for (int i = 0; i < w * h; i++) {
                    int a = shape.get(i) & 255;
                    colour.putInt(((i / w + 1) * (w + 2) + i % w + 1) * 4, a << 24 | a << 16 | a << 8 | a);
                }
                GlStateManager._bindTexture(atlas);
                GlStateManager._pixelStore(GL11.GL_UNPACK_ROW_LENGTH, 0);
                GlStateManager._pixelStore(GL11.GL_UNPACK_SKIP_PIXELS, 0);
                GlStateManager._pixelStore(GL11.GL_UNPACK_SKIP_ROWS, 0);
                GlStateManager._pixelStore(GL11.GL_UNPACK_ALIGNMENT, 4);
                GL11.glTexSubImage2D(GL11.GL_TEXTURE_2D, 0, nextX, nextY, w + 2, h + 2, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, colour);
            } finally {
                MemoryUtil.memFree(shape);
                MemoryUtil.memFree(colour);
            }
            var made = new Glyph(nextX + 1, nextY + 1, w, h, x0.get(0), y0.get(0));
            nextX += w + 2;
            rowHeight = Math.max(rowHeight, h + 2);
            return made;
        }
    }
}
