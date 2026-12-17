package com.cobbleserverutils.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.TextureUtil;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

/**
 * GPT's Celestial Resonance textures. They are read away from the game's own thread, smoothed at every size with
 * mipmaps, and stored with their colour already multiplied by their alpha so that edges stay clean.
 */
final class ResonanceArt {
    /** A loaded texture and its size in pixels. */
    record Tex(int id, int width, int height) {}

    private static final Map<String, Tex> LOADED = new HashMap<>();
    private static final Set<String> ASKED = new HashSet<>();
    /** Multiplies everything drawn, for pages that fade in. */
    static float fade = 1;

    private ResonanceArt() {}

    /** The texture, or null until it has been read. */
    static Tex get(String name) {
        Tex ready = LOADED.get(name);
        if (ready == null && ASKED.add(name)) read(name);
        return ready;
    }

    /** The large backgrounds are kept as JPEG, which is a tenth of the size. The game itself only reads PNG. */
    private static final Set<String> PHOTOS = Set.of("city", "lake", "sakura");

    private static NativeImage photo(java.io.InputStream stream) throws java.io.IOException {
        byte[] bytes = stream.readAllBytes();
        var raw = org.lwjgl.system.MemoryUtil.memAlloc(bytes.length);
        try (var stack = org.lwjgl.system.MemoryStack.stackPush()) {
            raw.put(bytes).flip();
            var w = stack.mallocInt(1);
            var h = stack.mallocInt(1);
            var pixels = org.lwjgl.stb.STBImage.stbi_load_from_memory(raw, w, h, stack.mallocInt(1), 4);
            if (pixels == null) throw new java.io.IOException(org.lwjgl.stb.STBImage.stbi_failure_reason());
            try {
                var image = new NativeImage(w.get(0), h.get(0), false);
                var colours = pixels.order(java.nio.ByteOrder.LITTLE_ENDIAN).asIntBuffer();
                for (int y = 0, at = 0; y < image.getHeight(); y++) for (int x = 0; x < image.getWidth(); x++) image.setPixelRGBA(x, y, colours.get(at++));
                return image;
            } finally {
                org.lwjgl.stb.STBImage.stbi_image_free(pixels);
            }
        } finally {
            org.lwjgl.system.MemoryUtil.memFree(raw);
        }
    }

    static void preload(String... names) { for (String name : names) get(name); }

    private static void read(String name) {
        var client = Minecraft.getInstance();
        var file = ResourceLocation.fromNamespaceAndPath("cobbleserverutils", "resonance/" + name + (PHOTOS.contains(name) ? ".jpg" : ".png"));
        Util.backgroundExecutor().execute(() -> {
            try (var stream = client.getResourceManager().open(file)) {
                NativeImage image = PHOTOS.contains(name) ? photo(stream) : NativeImage.read(NativeImage.Format.RGBA, stream);
                multiply(image);
                client.execute(() -> {
                    try {
                        LOADED.put(name, upload(image));
                    } catch (RuntimeException failure) {
                        image.close();
                        System.err.println("[CobbleGacha] Could not prepare " + file + ": " + failure);
                    }
                });
            } catch (Exception failure) {
                System.err.println("[CobbleGacha] Could not read " + file + ": " + failure);
            }
        });
    }

    private static void multiply(NativeImage image) {
        for (int y = 0; y < image.getHeight(); y++) for (int x = 0; x < image.getWidth(); x++) {
            int c = image.getPixelRGBA(x, y), a = c >>> 24;
            if (a == 255) continue;
            image.setPixelRGBA(x, y, a << 24 | ((c >> 16 & 255) * a + 127) / 255 << 16 | ((c >> 8 & 255) * a + 127) / 255 << 8 | ((c & 255) * a + 127) / 255);
        }
    }

    private static Tex upload(NativeImage image) {
        int width = image.getWidth(), height = image.getHeight(), id = TextureUtil.generateTextureId();
        int levels = 31 - Integer.numberOfLeadingZeros(Math.max(width, height));
        TextureUtil.prepareImage(id, levels, width, height);
        image.upload(0, 0, 0, 0, 0, width, height, true, true, false, true);
        GlStateManager._bindTexture(id);
        GL30.glGenerateMipmap(GL11.GL_TEXTURE_2D);
        GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR_MIPMAP_LINEAR);
        GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        return new Tex(id, width, height);
    }

    // ------------------------------------------------------------------ batches of textured shapes

    private static BufferBuilder buffer;
    private static Matrix4f matrix;

    /** Starts a batch of four-cornered shapes from one texture whose colour is already multiplied by its alpha. */
    static void begin(GuiGraphics g, int texture) {
        g.flush();
        matrix = g.pose().last().pose();
        RenderSystem.setShaderTexture(0, texture);
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        RenderSystem.disableCull();
        RenderSystem.disableDepthTest();
        buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
    }

    /** One corner. strength is its opacity; with glow the colour is added to what is behind instead of covering it. */
    static void corner(float x, float y, float u, float v, int rgb, float strength, boolean glow) {
        float a = Math.clamp(strength * fade, 0, 1);
        int red = Math.round((rgb >> 16 & 255) * a), green = Math.round((rgb >> 8 & 255) * a), blue = Math.round((rgb & 255) * a);
        buffer.addVertex(matrix, x, y, 0).setUv(u, v).setColor(red, green, blue, glow ? 0 : Math.round(255 * a));
    }

    static void end() {
        MeshData data = buffer.build();
        if (data != null) BufferUploader.drawWithShader(data);
        buffer = null;
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableCull();
        RenderSystem.enableDepthTest();
    }

    private static void box(float x, float y, float w, float h, float u0, float v0, float u1, float v1, int rgb, float strength) {
        corner(x, y, u0, v0, rgb, strength, false);
        corner(x, y + h, u0, v1, rgb, strength, false);
        corner(x + w, y + h, u1, v1, rgb, strength, false);
        corner(x + w, y, u1, v0, rgb, strength, false);
    }

    // ------------------------------------------------------------------ single pictures

    static void draw(GuiGraphics g, String name, float x, float y, float w, float h) { draw(g, name, x, y, w, h, 0xffffff, 1); }

    static void draw(GuiGraphics g, String name, float x, float y, float w, float h, int rgb, float strength) {
        Tex tex = get(name);
        if (tex == null || strength <= 0 || w <= 0 || h <= 0) return;
        begin(g, tex.id);
        box(x, y, w, h, 0, 0, 1, 1, rgb, strength);
        end();
    }

    /** Turned around its own middle, in degrees. */
    static void turned(GuiGraphics g, String name, float cx, float cy, float w, float h, float degrees, float strength) {
        Tex tex = get(name);
        if (tex == null || strength <= 0) return;
        float cos = (float) Math.cos(Math.toRadians(degrees)), sin = (float) Math.sin(Math.toRadians(degrees));
        begin(g, tex.id);
        for (int i = 0; i < 4; i++) {
            float sx = i < 2 ? -.5f : .5f, sy = i == 0 || i == 3 ? -.5f : .5f, px = sx * w, py = sy * h;
            corner(cx + px * cos - py * sin, cy + px * sin + py * cos, sx + .5f, sy + .5f, 0xffffff, strength, false);
        }
        end();
    }

    /** A frame whose corners keep their shape; edge is the corner's size on the page and cut its size in texture pixels. */
    static void frame(GuiGraphics g, String name, float x, float y, float w, float h, float edge, float cut, float strength) {
        Tex tex = get(name);
        if (tex == null || strength <= 0) return;
        edge = Math.min(edge, Math.min(w, h) / 2);
        float u = Math.min(.5f, cut / tex.width), v = Math.min(.5f, cut / tex.height);
        float[] xs = {x, x + edge, x + w - edge, x + w}, ys = {y, y + edge, y + h - edge, y + h}, us = {0, u, 1 - u, 1}, vs = {0, v, 1 - v, 1};
        begin(g, tex.id);
        for (int row = 0; row < 3; row++) for (int column = 0; column < 3; column++)
            box(xs[column], ys[row], xs[column + 1] - xs[column], ys[row + 1] - ys[row], us[column], vs[row], us[column + 1], vs[row + 1], 0xffffff, strength);
        end();
    }

    /** Only the even middle of a bar, without its rounded ends. */
    static void middle(GuiGraphics g, String name, float x, float y, float w, float h) {
        Tex tex = get(name);
        if (tex == null) return;
        begin(g, tex.id);
        float part = Math.min(.1f, w / h * tex.height / tex.width) / 2;
        box(x, y, w, h, .5f - part, 0, .5f + part, 1, 0xffffff, 1);
        end();
    }

    /** A wide piece with fixed ends, such as a banner tab that has been drawn out. */
    static void ends(GuiGraphics g, String name, float x, float y, float w, float h, float end, float cut, float strength) {
        Tex tex = get(name);
        if (tex == null || strength <= 0) return;
        float u = cut / tex.width;
        begin(g, tex.id);
        box(x, y, end, h, 0, 0, u, 1, 0xffffff, strength);
        box(x + end, y, w - 2 * end, h, u, 0, 1 - u, 1, 0xffffff, strength);
        box(x + w - end, y, end, h, 1 - u, 0, 1, 1, 0xffffff, strength);
        end();
    }

    /**
     * A bar of light with round ends, at any length. Only as much of its picture is used as fits at its own scale: a
     * picture squeezed lengthwise would be drawn from its smallest, blurred copy. With a shine, light passes over it,
     * brightest at centre and gone half away from there; it brightens the picture itself, so it keeps to the round ends.
     */
    static void bar(GuiGraphics g, String name, float x, float y, float w, float h, float centre, float half, float shine) {
        Tex tex = get(name);
        if (tex == null || w <= 0) return;
        float scale = tex.height / h / tex.width, end = Math.min(w / 2, .95f * h), cut = end * scale, middle = Math.min(1 - 2 * cut, (w - 2 * end) * scale);
        float[][] parts = {{x, x + end, 0, cut}, {x + end, x + w - end, cut, cut + middle}, {x + w - end, x + w, 1 - cut, 1}};
        begin(g, tex.id);
        for (float[] part : parts) box(part[0], y, part[1] - part[0], h, part[2], 0, part[3], 1, 0xffffff, 1);
        if (shine > 0) for (float[] part : parts) for (int i = 0, steps = part == parts[1] ? 24 : 4; i < steps; i++) {
            float s = i / (float) steps, t = (i + 1f) / steps, a = part[0] + (part[1] - part[0]) * s, b = part[0] + (part[1] - part[0]) * t;
            float p = light(a, centre, half) * shine, q = light(b, centre, half) * shine, u = part[2] + (part[3] - part[2]) * s, v = part[2] + (part[3] - part[2]) * t;
            if (b <= a || p + q <= 0) continue;
            corner(a, y, u, 0, 0xffffff, p, true);
            corner(a, y + h, u, 1, 0xffffff, p, true);
            corner(b, y + h, v, 1, 0xffffff, q, true);
            corner(b, y, v, 0, 0xffffff, q, true);
        }
        end();
    }

    private static float light(float at, float centre, float half) {
        float near = Math.max(0, 1 - Math.abs(at - centre) / half);
        return near * near * (3 - 2 * near);
    }

    /**
     * A picture cut into columns at the given texture positions. The columns before the last two keep their shape at
     * the given scale, the last keeps its own, and the one between them takes what is left.
     */
    static void columns(GuiGraphics g, String name, float x, float y, float w, float h, float[] cuts, float scale, float strength) {
        Tex tex = get(name);
        if (tex == null || strength <= 0) return;
        begin(g, tex.id);
        int last = cuts.length - 1;
        float at = x, end = (cuts[last] - cuts[last - 1]) * scale;
        for (int i = 0; i < last; i++) {
            float wide = i == last - 1 ? end : i == last - 2 ? x + w - end - at : (cuts[i + 1] - cuts[i]) * scale;
            box(at, y, wide, h, cuts[i] / tex.width, 0, cuts[i + 1] / tex.width, 1, 0xffffff, strength);
            at += wide;
        }
        end();
    }

    /** A picture in five parts, of which the two thin ones between the ends and the middle stretch to fill the width. */
    static void spread(GuiGraphics g, String name, float x, float y, float w, float h, float[] cuts, float scale, float strength) {
        Tex tex = get(name);
        if (tex == null || strength <= 0) return;
        float kept = (cuts[1] - cuts[0] + cuts[3] - cuts[2] + cuts[5] - cuts[4]) * scale, grown = Math.max(0, (w - kept) / 2), at = x;
        begin(g, tex.id);
        for (int i = 0; i < 5; i++) {
            float wide = i % 2 == 1 ? grown : (cuts[i + 1] - cuts[i]) * scale;
            box(at, y, wide, h, cuts[i] / tex.width, 0, cuts[i + 1] / tex.width, 1, 0xffffff, strength);
            at += wide;
        }
        end();
    }

    /**
     * Any picture of the game, filling a slanted tab without being stretched: its top edge starts slant to the right
     * of its bottom edge.
     */
    static void slanted(GuiGraphics g, ResourceLocation picture, int pictureWidth, int pictureHeight, float x, float y, float w, float h, float slant, int rgb) {
        float scale = Math.max(w / pictureWidth, h / pictureHeight), uw = w / (pictureWidth * scale), vh = h / (pictureHeight * scale);
        slanted(g, picture, new float[] {(1 - uw) / 2, (1 - vh) / 2, uw, vh}, x, y, w, h, slant, rgb);
    }

    /** The same with a chosen part of the picture: left, top, width and height from 0 to 1. */
    static void slanted(GuiGraphics g, ResourceLocation picture, float[] part, float x, float y, float w, float h, float slant, int rgb) {
        var texture = Minecraft.getInstance().getTextureManager().getTexture(picture);
        float u = part[0], v = part[1], uw = part[2], vh = part[3], lean = slant / w * uw;
        g.flush();
        texture.setFilter(true, false);
        begin(g, texture.getId());
        corner(x + slant, y, u + lean, v, rgb, 1, false);
        corner(x, y + h, u, v + vh, rgb, 1, false);
        corner(x + w - slant, y + h, u + uw - lean, v + vh, rgb, 1, false);
        corner(x + w, y, u + uw, v, rgb, 1, false);
        end();
        texture.setFilter(false, false);
    }

    /** Frees a picture; asking for it again reads it anew. */
    static void drop(String name) {
        Tex tex = LOADED.remove(name);
        ASKED.remove(name);
        if (tex != null) TextureUtil.releaseTextureId(tex.id);
    }
}
