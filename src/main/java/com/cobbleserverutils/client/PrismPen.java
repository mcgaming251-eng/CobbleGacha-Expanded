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
import org.joml.Matrix4f;

/** Smooth-edged shapes and gradients, the way a web canvas draws them. Colours are ARGB. */
final class PrismPen {
    private static BufferBuilder buffer;
    private static Matrix4f matrix;
    private static boolean screen;
    /** Half the width of a softened edge, in the units being drawn in. */
    private static float soft = .1f;
    static float alpha = 1;

    private PrismPen() {}

    /** pixels is how many pixels one unit covers. With light, colours brighten what is behind them instead of covering it. */
    static void begin(GuiGraphics g, float pixels, boolean light) {
        g.flush();
        matrix = new Matrix4f(g.pose().last().pose());
        soft = .6f / Math.max(.01f, pixels);
        screen = light;
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.enableBlend();
        if (light) RenderSystem.blendFunc(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE_MINUS_SRC_COLOR);
        else RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.disableDepthTest();
        buffer = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
    }

    static void end() {
        MeshData data = buffer.build();
        if (data != null) BufferUploader.drawWithShader(data);
        buffer = null;
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableCull();
        RenderSystem.enableDepthTest();
    }

    static int fade(int argb, double by) { return (int) Math.round((argb >>> 24) * Math.clamp(by, 0, 1)) << 24 | argb & 0xffffff; }

    static int mix(int a, int b, double t) {
        int result = 0;
        for (int shift = 0; shift < 32; shift += 8) result |= (int) Math.round((a >>> shift & 255) + ((b >>> shift & 255) - (a >>> shift & 255)) * t) << shift;
        return result;
    }

    /** The colour at t of evenly spaced stops. */
    static int at(double t, int... colors) {
        double place = Math.clamp(t, 0, 1) * (colors.length - 1);
        int i = Math.min(colors.length - 2, (int) place);
        return mix(colors[i], colors[i + 1], place - i);
    }

    private static void point(double x, double y, int argb) {
        double a = (argb >>> 24) / 255d * alpha;
        if (screen) buffer.addVertex(matrix, (float) x, (float) y, 0).setColor((int) ((argb >> 16 & 255) * a + .5), (int) ((argb >> 8 & 255) * a + .5), (int) ((argb & 255) * a + .5), 255);
        else buffer.addVertex(matrix, (float) x, (float) y, 0).setColor(argb >> 16 & 255, argb >> 8 & 255, argb & 255, (int) (255 * a + .5));
    }

    static void triangle(double ax, double ay, int a, double bx, double by, int b, double cx, double cy, int c) {
        point(ax, ay, a);
        point(bx, by, b);
        point(cx, cy, c);
    }

    private static void quad(double ax, double ay, int a, double bx, double by, int b, double cx, double cy, int c, double dx, double dy, int d) {
        triangle(ax, ay, a, bx, by, b, cx, cy, c);
        triangle(ax, ay, a, cx, cy, c, dx, dy, d);
    }

    /** A gradient running from the first point to the second, endlessly wide across that direction. */
    static void band(double x0, double y0, double x1, double y1, double[] stops, int... colors) {
        double dx = x1 - x0, dy = y1 - y0, length = Math.hypot(dx, dy), sx = -dy / length * 900, sy = dx / length * 900;
        for (int i = 0; i + 1 < colors.length; i++) {
            if ((colors[i] | colors[i + 1]) >>> 24 == 0) continue;
            double p = stops == null ? i / (colors.length - 1d) : stops[i], q = stops == null ? (i + 1) / (colors.length - 1d) : stops[i + 1];
            double ax = x0 + dx * p, ay = y0 + dy * p, bx = x0 + dx * q, by = y0 + dy * q;
            quad(ax - sx, ay - sy, colors[i], bx - sx, by - sy, colors[i + 1], bx + sx, by + sy, colors[i + 1], ax + sx, ay + sy, colors[i]);
        }
    }

    /** A rectangle with a gradient from left to right. */
    static void across(double x, double y, double w, double h, int... colors) {
        for (int i = 0; i + 1 < colors.length; i++) {
            double a = x + w * i / (colors.length - 1), b = x + w * (i + 1) / (colors.length - 1);
            quad(a, y, colors[i], b, y, colors[i + 1], b, y + h, colors[i + 1], a, y + h, colors[i]);
        }
    }

    /** A glow that fades to nothing at its edge. */
    static void glow(double x, double y, double rx, double ry, int argb) {
        int clear = argb & 0xffffff, steps = 40;
        for (int i = 0; i < steps; i++) {
            double a = i * 2 * Math.PI / steps, b = (i + 1) * 2 * Math.PI / steps;
            triangle(x, y, argb, x + rx * Math.cos(a), y + ry * Math.sin(a), clear, x + rx * Math.cos(b), y + ry * Math.sin(b), clear);
        }
    }

    static void line(double ax, double ay, double bx, double by, double width, int a, int b) {
        double dx = bx - ax, dy = by - ay, length = Math.hypot(dx, dy);
        if (length < 1e-6) return;
        // A line thinner than a pixel keeps a pixel's width and gets fainter.
        if (width < soft * 1.6) {
            a = fade(a, width / (soft * 1.6));
            b = fade(b, width / (soft * 1.6));
            width = soft * 1.6;
        }
        double nx = -dy / length, ny = dx / length, in = Math.max(0, width / 2 - soft), out = width / 2 + soft;
        int clearA = a & 0xffffff, clearB = b & 0xffffff;
        quad(ax - nx * out, ay - ny * out, clearA, bx - nx * out, by - ny * out, clearB, bx - nx * in, by - ny * in, b, ax - nx * in, ay - ny * in, a);
        if (in > 0) quad(ax - nx * in, ay - ny * in, a, bx - nx * in, by - ny * in, b, bx + nx * in, by + ny * in, b, ax + nx * in, ay + ny * in, a);
        quad(ax + nx * in, ay + ny * in, a, bx + nx * in, by + ny * in, b, bx + nx * out, by + ny * out, clearB, ax + nx * out, ay + ny * out, clearA);
    }

    static void path(double[][] points, boolean closed, double width, int argb) {
        for (int i = 0; i < points.length - (closed ? 0 : 1); i++) {
            double[] a = points[i], b = points[(i + 1) % points.length];
            line(a[0], a[1], b[0], b[1], width, argb, argb);
        }
    }

    /** A filled outline that can be seen whole from the given middle, with its edge softened. */
    static void shape(double cx, double cy, int middle, double[][] points, int... edge) {
        for (int i = 0; i < points.length; i++) {
            double[] a = points[i], b = points[(i + 1) % points.length];
            int from = edge[i % edge.length], to = edge[(i + 1) % points.length % edge.length];
            triangle(cx, cy, middle, a[0], a[1], from, b[0], b[1], to);
            double dx = b[0] - a[0], dy = b[1] - a[1], length = Math.hypot(dx, dy);
            if (length < 1e-6) continue;
            double nx = dy / length * 1.6 * soft, ny = -dx / length * 1.6 * soft;
            if (nx * (a[0] - cx) + ny * (a[1] - cy) < 0) {
                nx = -nx;
                ny = -ny;
            }
            quad(a[0], a[1], from, b[0], b[1], to, b[0] + nx, b[1] + ny, to & 0xffffff, a[0] + nx, a[1] + ny, from & 0xffffff);
        }
    }

    static double[][] oval(double x, double y, double rx, double ry, int steps) {
        double[][] points = new double[steps][];
        for (int i = 0; i < steps; i++) points[i] = new double[] {x + rx * Math.cos(i * 2 * Math.PI / steps), y + ry * Math.sin(i * 2 * Math.PI / steps)};
        return points;
    }

    static void dot(double x, double y, double r, int argb) { shape(x, y, argb, oval(x, y, r, r, r > 4 ? 48 : 20), argb); }

    /** A bar with round ends. */
    static void pill(double x, double y, double w, double h, int argb) {
        double r = h / 2, inner = Math.max(0, w - h);
        if (w < h) {
            dot(x + w / 2, y + r, w / 2, argb);
            return;
        }
        double[][] points = new double[20][];
        for (int i = 0; i < 20; i++) {
            double a = Math.PI / 2 + i % 10 * Math.PI / 9 + (i < 10 ? 0 : Math.PI);
            points[i] = new double[] {x + r + (i < 10 ? 0 : inner) + r * Math.cos(a), y + r + r * Math.sin(a)};
        }
        shape(x + w / 2, y + r, argb, points, argb);
    }

    /** A thin four-pointed star. */
    static void glint(double x, double y, double rx, double ry, int argb) {
        double[][] points = new double[48][];
        for (int i = 0; i < 48; i++) {
            // Each quarter follows a curve pulled in almost to the middle.
            int quarter = i / 12;
            double t = i % 12 / 12d, pull = .07, u = 1 - t;
            double ax = new double[] {0, 1, 0, -1}[quarter], ay = new double[] {-1, 0, 1, 0}[quarter], bx = new double[] {1, 0, -1, 0}[quarter], by = new double[] {0, 1, 0, -1}[quarter];
            double mx = (ax + bx) * pull, my = (ay + by) * pull;
            points[i] = new double[] {x + rx * (u * u * ax + 2 * u * t * mx + t * t * bx), y + ry * (u * u * ay + 2 * u * t * my + t * t * by)};
        }
        shape(x, y, argb, points, argb);
    }
}
