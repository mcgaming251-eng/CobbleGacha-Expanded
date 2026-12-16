package com.cobbleserverutils.client;

import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL14;

/**
 * GPT's reward shader (live-model.js, render pass 0) for real Minecraft models. The reward is drawn into an offscreen
 * target, then composited onto the stage: the noisy formation front, the deck-coloured scan edge, the fine stripes,
 * the moving scan bands and the ring-light bounce, all masked by the model's own silhouette.
 */
final class AstralModelFx {
    private AstralModelFx() {}

    private static TextureTarget target;
    private static float originX, originY, perCanvas;

    /** Where the 960 x 540 canvas sits in GUI coordinates this frame. */
    static void canvas(double x, double y, double scale) {
        originX = (float) x;
        originY = (float) y;
        perCanvas = (float) scale;
    }

    /** Redirects drawing into the offscreen target. Returns false if it is unavailable. */
    static boolean begin(GuiGraphics g) {
        g.flush();
        var window = Minecraft.getInstance().getWindow();
        int w = window.getWidth(), h = window.getHeight();
        if (w <= 0 || h <= 0) return false;
        try {
            if (target == null) target = new TextureTarget(w, h, true, Minecraft.ON_OSX);
            else if (target.width != w || target.height != h) target.resize(w, h, Minecraft.ON_OSX);
            target.setClearColor(0, 0, 0, 0);
            target.clear(Minecraft.ON_OSX);
            target.bindWrite(true);
            return true;
        } catch (RuntimeException error) {
            Minecraft.getInstance().getMainRenderTarget().bindWrite(true);
            return false;
        }
    }

    static void end(GuiGraphics g) {
        g.flush();
        Minecraft.getInstance().getMainRenderTarget().bindWrite(true);
    }

    /** Settings for one composite. Heights are in model units above the deck; colours 0 to 1. */
    static final class Look {
        float groundX, groundY, unit, lift, formation = 1;
        float[] tint = {1, 1, 1};
        double time;
    }

    private record Rect(float x0, float y0, float x1, float y1) {}

    static void composite(GuiGraphics g, Look look) {
        if (target == null || look.formation <= 0) return;
        float u = look.unit, lift = Math.max(look.lift, .2f * u);
        float left = look.groundX - 2.4f * u, right = look.groundX + 2.4f * u;
        float top = look.groundY - 3.4f * u, bottom = look.groundY + 1.5f * u;
        boolean forming = look.formation < .999f;
        float front = -.34f + 3.44f * look.formation;
        // Rows fully formed (below the noisy band) and the band itself.
        float solidTop = forming ? Math.max(top, look.groundY - (front - .08f) * lift) : top;
        List<Rect> visible = new ArrayList<>();
        if (solidTop < bottom) visible.add(new Rect(left, solidTop, right, bottom));
        List<Rect> band = new ArrayList<>();
        if (forming) {
            float cell = Math.max(1.5f, .018f * u);
            float bandTop = look.groundY - (front + .07f) * lift;
            for (float y = Math.max(top, bandTop); y < solidTop; y += cell) {
                int j = (int) Math.floor((look.groundY - y) / cell);
                for (float x = left; x < right; x += cell) {
                    int i = (int) Math.floor((x - look.groundX) / cell);
                    double noise = fract(Math.sin(i * 12.9898 + j * 78.233) * 43758.5453);
                    float z = (look.groundY - (y + cell / 2)) / lift;
                    if (front - z >= .14 * (noise - .43)) band.add(new Rect(x, y, x + cell, Math.min(y + cell, solidTop)));
                }
            }
        }
        // The model as rendered.
        draw(g, visible, 1, 1, 1, 1, Blend.NORMAL);
        draw(g, band, 1, 1, 1, 1, Blend.NORMAL);

        float[] t = look.tint;
        float[] ring = {t[0] + (1 - t[0]) * .19f, t[1] + (1 - t[1]) * .19f, t[2] + (1 - t[2]) * .19f};
        float[] bounce = {ring[0] + (t[0] - ring[0]) * .22f, ring[1] + (t[1] - ring[1]) * .22f, ring[2] + (t[2] - ring[2]) * .22f};
        // Ring bounce, fine stripes and the rising scan bands, in quantised strips.
        float step = Math.max(1, lift * .018f);
        int levels = 20;
        List<List<Rect>> byLevel = new ArrayList<>();
        for (int i = 0; i <= levels; i++) byLevel.add(new ArrayList<>());
        float max = .40f;
        for (float y = solidTop; y < bottom; y += step) {
            float z = (look.groundY - (y + step / 2)) / lift;
            float spread = 2.1f / (2.24f + z * z);
            double stripe = Math.pow(.5 + .5 * Math.cos(z * 87), 12);
            double scan = Math.pow(.5 + .5 * Math.cos(z * 8.2 - look.time * 3.7), 14);
            double fade = Math.pow(Math.max(0, 1 - z * .36), 2);
            double intensity = .10 * spread + .10 * stripe * fade + .12 * scan;
            int level = (int) Math.round(Math.min(1, intensity / max) * levels);
            if (level > 0) byLevel.get(level).add(new Rect(left, y, right, Math.min(y + step, bottom)));
        }
        for (int i = 1; i <= levels; i++) {
            float k = max * i / levels;
            draw(g, byLevel.get(i), bounce[0] * k, bounce[1] * k, bounce[2] * k, 1, Blend.SILHOUETTE_ADD);
        }
        if (forming) {
            // The scan edge: the newest rows take on the deck colour.
            float[] edge = {t[0] + (1 - t[0]) * .38f, t[1] + (1 - t[1]) * .38f, t[2] + (1 - t[2]) * .38f};
            int edgeLevels = 10;
            float edgeStep = Math.max(1, .36f * lift / 14);
            List<List<Rect>> edgeRows = new ArrayList<>();
            for (int i = 0; i <= edgeLevels; i++) edgeRows.add(new ArrayList<>());
            for (float y = solidTop; y < bottom; y += edgeStep) {
                float z = (look.groundY - (y + edgeStep / 2)) / lift;
                float d = front - z;
                if (d > .36f) break;
                double k = (1 - smooth(.025, .36, d)) * .87;
                int level = (int) Math.round(k / .87 * edgeLevels);
                if (level > 0) edgeRows.get(level).add(new Rect(left, y, right, Math.min(y + edgeStep, bottom)));
            }
            edgeRows.get(edgeLevels).addAll(band);
            for (int i = 1; i <= edgeLevels; i++) {
                float k = .87f * i / edgeLevels;
                draw(g, edgeRows.get(i), 0, 0, 0, k, Blend.DARKEN);
                draw(g, edgeRows.get(i), edge[0] * k, edge[1] * k, edge[2] * k, 1, Blend.SILHOUETTE_ADD);
            }
        }
    }

    private enum Blend { NORMAL, DARKEN, SILHOUETTE_ADD }

    /** Draws the offscreen model over the given canvas rectangles. */
    private static void draw(GuiGraphics g, List<Rect> rects, float r, float gr, float b, float a, Blend blend) {
        if (rects.isEmpty()) return;
        g.flush();
        var window = Minecraft.getInstance().getWindow();
        float scale = (float) window.getGuiScale();
        float fw = target.width, fh = target.height;
        Matrix4f m = g.pose().last().pose();
        RenderSystem.setShaderTexture(0, target.getColorTextureId());
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.enableBlend();
        RenderSystem.disableDepthTest();
        RenderSystem.disableCull();
        switch (blend) {
            case NORMAL -> {
                RenderSystem.defaultBlendFunc();
                RenderSystem.setShaderColor(r, gr, b, a);
            }
            case DARKEN -> {
                RenderSystem.defaultBlendFunc();
                RenderSystem.setShaderColor(0, 0, 0, a);
            }
            case SILHOUETTE_ADD -> {
                // Any lit pixel of the model saturates to white, which the blend constant then colours.
                GL14.glBlendColor(r, gr, b, 1);
                RenderSystem.blendFunc(GlStateManager.SourceFactor.CONSTANT_COLOR, GlStateManager.DestFactor.ONE);
                RenderSystem.setShaderColor(1000, 1000, 1000, 1);
            }
        }
        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        for (Rect rect : rects) {
            float u0 = (originX + rect.x0 * perCanvas) * scale / fw, u1 = (originX + rect.x1 * perCanvas) * scale / fw;
            float v0 = 1 - (originY + rect.y0 * perCanvas) * scale / fh, v1 = 1 - (originY + rect.y1 * perCanvas) * scale / fh;
            buffer.addVertex(m, rect.x0, rect.y0, 0).setUv(u0, v0).setColor(-1);
            buffer.addVertex(m, rect.x0, rect.y1, 0).setUv(u0, v1).setColor(-1);
            buffer.addVertex(m, rect.x1, rect.y1, 0).setUv(u1, v1).setColor(-1);
            buffer.addVertex(m, rect.x1, rect.y0, 0).setUv(u1, v0).setColor(-1);
        }
        MeshData data = buffer.build();
        if (data != null) BufferUploader.drawWithShader(data);
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.defaultBlendFunc();
        GL14.glBlendColor(0, 0, 0, 0);
        RenderSystem.enableCull();
    }

    private static double fract(double v) { return v - Math.floor(v); }

    private static double smooth(double a, double b, double x) {
        double t = Math.max(0, Math.min(1, (x - a) / (b - a)));
        return t * t * (3 - 2 * t);
    }
}
