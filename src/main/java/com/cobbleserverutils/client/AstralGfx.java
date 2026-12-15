package com.cobbleserverutils.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

/**
 * Small immediate-mode drawing helpers for the Astral Loom: coloured triangles, gradients, glowing lines and
 * textured quads, in the current pose. "Screen" layers from GPT's page are drawn additively.
 */
final class AstralGfx {
    private AstralGfx() {}

    private static BufferBuilder buffer;
    private static Matrix4f matrix;
    private static float depth;

    /** Starts a batch of coloured triangles. */
    static void begin(GuiGraphics g, boolean additive) {
        g.flush();
        matrix = g.pose().last().pose();
        depth = 0;
        RenderSystem.enableBlend();
        if (additive) RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        else RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        buffer = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
    }

    private static boolean screen;

    /** CSS mix-blend-mode: screen, as GPT's energy orb uses: 1 - (1 - dst)(1 - src * alpha). */
    static void beginScreen(GuiGraphics g) {
        begin(g, false);
        screen = true;
        RenderSystem.blendFunc(GlStateManager.SourceFactor.ONE_MINUS_DST_COLOR, GlStateManager.DestFactor.ONE);
    }

    static void end() {
        MeshData data = buffer.build();
        if (data != null) BufferUploader.drawWithShader(data);
        buffer = null;
        screen = false;
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableCull();
    }

    static void at(float z) { depth = z; }

    static void v(float x, float y, int argb) {
        if (screen) {
            float a = (argb >>> 24) / 255f;
            argb = 0xff000000 | rgb(((argb >> 16) & 255) / 255f * a, ((argb >> 8) & 255) / 255f * a, (argb & 255) / 255f * a);
        }
        buffer.addVertex(matrix, x, y, depth).setColor(argb);
    }

    static void tri(float x0, float y0, int c0, float x1, float y1, int c1, float x2, float y2, int c2) {
        v(x0, y0, c0); v(x1, y1, c1); v(x2, y2, c2);
    }

    static void quad(float x0, float y0, int c0, float x1, float y1, int c1, float x2, float y2, int c2, float x3, float y3, int c3) {
        tri(x0, y0, c0, x1, y1, c1, x2, y2, c2);
        tri(x0, y0, c0, x2, y2, c2, x3, y3, c3);
    }

    static void rect(float x0, float y0, float x1, float y1, int argb) {
        quad(x0, y0, argb, x1, y0, argb, x1, y1, argb, x0, y1, argb);
    }

    /** A horizontal gradient from left colour to right colour. */
    static void hgrad(float x0, float y0, float x1, float y1, int left, int right) {
        quad(x0, y0, left, x1, y0, right, x1, y1, right, x0, y1, left);
    }

    /**
     * A radial gradient ellipse: stops are (position, alpha) pairs from the centre (0) to the edge (1), for the given
     * colour, rotated by the given angle.
     */
    static void radial(float cx, float cy, float rx, float ry, int rgb, float alpha, float[] stops, int segments) {
        for (int i = 0; i + 3 < stops.length; i += 2) {
            float r0 = stops[i], a0 = stops[i + 1] * alpha, r1 = stops[i + 2], a1 = stops[i + 3] * alpha;
            int c0 = argb(rgb, a0), c1 = argb(rgb, a1);
            for (int s = 0; s < segments; s++) {
                double t0 = s * Math.PI * 2 / segments, t1 = (s + 1) * Math.PI * 2 / segments;
                float cos0 = (float) Math.cos(t0), sin0 = (float) Math.sin(t0), cos1 = (float) Math.cos(t1), sin1 = (float) Math.sin(t1);
                quad(cx + cos0 * rx * r0, cy + sin0 * ry * r0, c0, cx + cos1 * rx * r0, cy + sin1 * ry * r0, c0,
                        cx + cos1 * rx * r1, cy + sin1 * ry * r1, c1, cx + cos0 * rx * r1, cy + sin0 * ry * r1, c1);
            }
        }
    }

    /** A filled disc. */
    static void disc(float cx, float cy, float r, int argb, int segments) {
        for (int s = 0; s < segments; s++) {
            double t0 = s * Math.PI * 2 / segments, t1 = (s + 1) * Math.PI * 2 / segments;
            tri(cx, cy, argb, cx + (float) Math.cos(t0) * r, cy + (float) Math.sin(t0) * r, argb,
                    cx + (float) Math.cos(t1) * r, cy + (float) Math.sin(t1) * r, argb);
        }
    }

    /** One thick line segment with soft edges, used for strokes; widths in canvas pixels. */
    static void segment(float x0, float y0, float x1, float y1, float width, int argb) {
        float dx = x1 - x0, dy = y1 - y0, len = (float) Math.sqrt(dx * dx + dy * dy);
        if (len < 1e-4f) return;
        float nx = -dy / len * width / 2, ny = dx / len * width / 2;
        int clear = argb & 0x00ffffff;
        quad(x0 + nx, y0 + ny, clear, x1 + nx, y1 + ny, clear, x1, y1, argb, x0, y0, argb);
        quad(x0, y0, argb, x1, y1, argb, x1 - nx, y1 - ny, clear, x0 - nx, y0 - ny, clear);
    }

    /** A glowing polyline: a wide faint halo, a medium glow and a solid core. */
    static void glowLine(float[] xs, float[] ys, int n, float core, float glow, int rgb, float alpha) {
        for (int pass = 0; pass < 3; pass++) {
            float w = pass == 0 ? glow * 2.2f : pass == 1 ? glow : core * 2.2f;
            float a = alpha * (pass == 0 ? .16f : pass == 1 ? .32f : 1f);
            int c = argb(rgb, a);
            for (int i = 0; i + 1 < n; i++) segment(xs[i], ys[i], xs[i + 1], ys[i + 1], w, c);
        }
    }

    /** A textured quad, optionally mirrored, tinted, normal or additive. */
    static void texture(GuiGraphics g, ResourceLocation tex, float x, float y, float w, float h, float u0, float v0, float u1, float v1,
                        int rgb, float alpha, boolean additive) {
        if (alpha <= 0) return;
        g.flush();
        Matrix4f m = g.pose().last().pose();
        RenderSystem.setShaderTexture(0, tex);
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.enableBlend();
        if (additive) RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        else RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        int c = argb(rgb, alpha);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        b.addVertex(m, x, y, 0).setUv(u0, v0).setColor(c);
        b.addVertex(m, x, y + h, 0).setUv(u0, v1).setColor(c);
        b.addVertex(m, x + w, y + h, 0).setUv(u1, v1).setColor(c);
        b.addVertex(m, x + w, y, 0).setUv(u1, v0).setColor(c);
        MeshData data = b.build();
        if (data != null) BufferUploader.drawWithShader(data);
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableCull();
    }

    /**
     * A raw OpenGL texture: light added to the stage (additive), or premultiplied colour over it, where the colour is
     * added and the background darkened by alpha.
     */
    static void textureRaw(GuiGraphics g, int id, float x, float y, float w, float h, boolean additive) {
        g.flush();
        Matrix4f m = g.pose().last().pose();
        RenderSystem.setShaderTexture(0, id);
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.ONE,
                additive ? GlStateManager.DestFactor.ONE : GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        RenderSystem.disableCull();
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        b.addVertex(m, x, y, 0).setUv(0, 0).setColor(-1);
        b.addVertex(m, x, y + h, 0).setUv(0, 1).setColor(-1);
        b.addVertex(m, x + w, y + h, 0).setUv(1, 1).setColor(-1);
        b.addVertex(m, x + w, y, 0).setUv(1, 0).setColor(-1);
        MeshData data = b.build();
        if (data != null) BufferUploader.drawWithShader(data);
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableCull();
    }

    /**
     * The shape of a texture, filled with one colour and added to the stage. The shader colour saturates every lit
     * pixel to white, and the blend constant then colours it: a CSS drop-shadow's silhouette.
     */
    static void silhouette(GuiGraphics g, ResourceLocation tex, float x, float y, float w, float h, int rgb, float strength) {
        if (strength <= 0) return;
        g.flush();
        Matrix4f m = g.pose().last().pose();
        RenderSystem.setShaderTexture(0, tex);
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.enableBlend();
        org.lwjgl.opengl.GL14.glBlendColor(((rgb >> 16) & 255) / 255f * strength, ((rgb >> 8) & 255) / 255f * strength,
                (rgb & 255) / 255f * strength, 1);
        RenderSystem.blendFunc(GlStateManager.SourceFactor.CONSTANT_COLOR, GlStateManager.DestFactor.ONE);
        RenderSystem.setShaderColor(1000, 1000, 1000, 1);
        RenderSystem.disableCull();
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        b.addVertex(m, x, y, 0).setUv(0, 0).setColor(-1);
        b.addVertex(m, x, y + h, 0).setUv(0, 1).setColor(-1);
        b.addVertex(m, x + w, y + h, 0).setUv(1, 1).setColor(-1);
        b.addVertex(m, x + w, y, 0).setUv(1, 0).setColor(-1);
        MeshData data = b.build();
        if (data != null) BufferUploader.drawWithShader(data);
        RenderSystem.setShaderColor(1, 1, 1, 1);
        org.lwjgl.opengl.GL14.glBlendColor(0, 0, 0, 0);
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableCull();
    }

    /** A texture captured on black, screen-blended (CSS mix-blend-mode: screen) at the given opacity. */
    static void textureScreen(GuiGraphics g, ResourceLocation tex, float x, float y, float w, float h, float alpha) {
        if (alpha <= 0) return;
        g.flush();
        Matrix4f m = g.pose().last().pose();
        RenderSystem.setShaderTexture(0, tex);
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.ONE_MINUS_DST_COLOR, GlStateManager.DestFactor.ONE);
        RenderSystem.disableCull();
        int c = 0xff000000 | rgb(alpha, alpha, alpha);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        b.addVertex(m, x, y, 0).setUv(0, 0).setColor(c);
        b.addVertex(m, x, y + h, 0).setUv(0, 1).setColor(c);
        b.addVertex(m, x + w, y + h, 0).setUv(1, 1).setColor(c);
        b.addVertex(m, x + w, y, 0).setUv(1, 0).setColor(c);
        MeshData data = b.build();
        if (data != null) BufferUploader.drawWithShader(data);
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableCull();
    }

    static void texture(GuiGraphics g, ResourceLocation tex, float x, float y, float w, float h, int rgb, float alpha, boolean additive) {
        texture(g, tex, x, y, w, h, 0, 0, 1, 1, rgb, alpha, additive);
    }

    static int argb(int rgb, float alpha) {
        return ((int) (Math.max(0, Math.min(1, alpha)) * 255 + .5f) << 24) | (rgb & 0xffffff);
    }

    static int rgb(float r, float g, float b) {
        return clamp(r) << 16 | clamp(g) << 8 | clamp(b);
    }

    private static int clamp(float v) { return Math.max(0, Math.min(255, (int) (v * 255 + .5f))); }

    /** CSS color-mix(in srgb, a p, b). */
    static int mix(int a, int b, double p) { return AstralLoom.mix(b, a, p); }

    /** Brightness filter: multiplies the colour, clamping each channel. */
    static int bright(int rgb, float k) {
        return rgb(((rgb >> 16) & 255) / 255f * k, ((rgb >> 8) & 255) / 255f * k, (rgb & 255) / 255f * k);
    }
}
