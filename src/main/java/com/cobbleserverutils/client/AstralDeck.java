package com.cobbleserverutils.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;

/**
 * GPT's live reward deck (live-deck.js and live-model.js): the ceramic tile floor, the hologram ring with its glow,
 * the six armoured rim segments with emissive strips, the shock wave and echo rings, and the 24 rising ring sparks.
 * Same geometry, materials, camera and lighting maths as the WebGL page, transformed on the CPU.
 */
final class AstralDeck {
    static final float RING = 1.29f;
    /** Canvas pixels per world unit at zoom 1: GPT's viewportScale .395 of half the 540 px stage height. */
    static final float UNIT = .395f * 270;

    private AstralDeck() {}

    // ------------------------------------------------------------------ camera

    /** GPT's camera: a fixed slightly yawed right vector, elevation 20 degrees plus tilt, zoom about (0, 0, .7). */
    static final class View {
        float angle, elevation = (float) Math.toRadians(20), zoom = 1;
        float cos, sin, rx = .981f, ry = .194f, ux, uy, uz, ex, ey, ez, offset;

        View set(double angleDegrees, double pitchDegrees, double zoom) {
            angle = (float) Math.toRadians(angleDegrees);
            elevation = (float) Math.toRadians(20 + pitchDegrees);
            this.zoom = (float) zoom;
            cos = (float) Math.cos(angle);
            sin = (float) Math.sin(angle);
            float s = (float) Math.sin(elevation), c = (float) Math.cos(elevation);
            ux = -.194f * s; uy = .981f * s; uz = c;
            ex = .194f * c; ey = -.981f * c; ez = s;
            float t = Math.max(0, Math.min(1, (Math.abs(s) - .42f) / (.93f - .42f)));
            offset = -.18f + (.05f + .18f) * t * t * (3 - 2 * t);
            return this;
        }

        /** Local deck coordinates to canvas x, y and depth (larger is nearer). */
        void project(float x, float y, float z, float[] out) {
            float sx = cos * x - sin * y, sy = sin * x + cos * y;
            float fx = sx * zoom, fy = sy * zoom, fz = (z - .70f) * zoom;
            out[0] = 480 + (fx * rx + fy * ry) * UNIT;
            out[1] = 270 - (fx * ux + fy * uy + fz * uz) * UNIT - offset * 270;
            out[2] = fx * ex + fy * ey + fz * ez;
        }

        /** Rotated (world) position, for lighting and particle sides. */
        float rotX(float x, float y) { return cos * x - sin * y; }
        float rotY(float x, float y) { return sin * x + cos * y; }
    }

    // ------------------------------------------------------------------ geometry

    /** Quads in local coordinates: 12 floats (4 corners) and a material. */
    private static final List<float[]> QUADS = new ArrayList<>();
    private static final List<Integer> MATS = new ArrayList<>();

    private static void band(double start, double end, double[][] profile, int resolution) {
        for (int step = 0; step < resolution; step++) {
            double a = start + (end - start) * step / resolution, b = start + (end - start) * (step + 1) / resolution;
            for (int side = 0; side < profile.length - 1; side++) {
                double r = profile[side][0], h = profile[side][1], nr = profile[side + 1][0], nh = profile[side + 1][1];
                int material = (int) profile[side][2];
                double[][] corners = {{a, r, h}, {b, r, h}, {b, nr, nh}, {a, nr, nh}};
                float[] q = new float[12];
                for (int k = 0; k < 4; k++) {
                    q[k * 3] = (float) (corners[k][1] * Math.cos(corners[k][0]));
                    q[k * 3 + 1] = (float) (corners[k][1] * Math.sin(corners[k][0]));
                    q[k * 3 + 2] = (float) corners[k][2];
                }
                QUADS.add(q);
                MATS.add(material);
            }
        }
    }

    static {
        double tau = Math.PI * 2;
        // The broad ceramic top (material 0) is drawn separately with its baked tile texture.
        band(0, tau, new double[][] {{1.62, 0, 4}, {1.68, -.026, 1}, {1.73, -.10, 1}, {1.73, -.26, 2}, {1.54, -.32, 1}, {0, -.32, 1}}, 72);
        band(0, tau, new double[][] {{RING - .012, .004, 5}, {RING + .012, .004, 0}}, 96);
        for (int i = 0; i < 6; i++) {
            double a = i * tau / 6 + .026, b = (i + 1) * tau / 6 - .026;
            band(a, b, new double[][] {{1.68, .025, 2}, {1.83, .025, 2}, {1.91, -.032, 1}, {1.94, -.15, 2}, {1.89, -.23, 1}, {1.78, -.27, 1}, {1.66, -.2, 1}, {1.68, .025, 2}}, 13);
            band(a + .032, b - .045, new double[][] {{1.753, .028, 3}, {1.787, .028, 3}}, 13);
            band(a + .032, b - .045, new double[][] {{1.915, -.068, 3}, {1.923, -.097, 3}}, 13);
            for (int tick = 0; tick < 3; tick++) {
                double mark = a + .11 + tick * .035;
                band(mark, mark + .012, new double[][] {{1.48, .004, 2}, {1.56, .004, 2}}, 1);
            }
        }
        // The orientation marks deliberately break six-fold symmetry.
        band(-1.79, -1.35, new double[][] {{1.37, .004, 4}, {1.426, .004, 4}}, 16);
        band(-1.59, -1.55, new double[][] {{1.34, .005, 3}, {1.46, .005, 3}}, 3);
    }

    // ------------------------------------------------------------------ drawing

    /** Everything that changes per frame. Colours are 0 to 1. */
    static final class State {
        float[] tint = {1, 1, 1};
        float surge, waveRadius = -2, echoRadius = -2, alpha = 1, dim = 1;
    }

    private static final float[] P = new float[3];
    private static final float LIGHT_X, LIGHT_Y, LIGHT_Z, REF_X, REF_Y, REF_Z;
    static {
        float l = (float) Math.sqrt(.62 * .62 + .31 * .31 + 1);
        LIGHT_X = -.62f / l; LIGHT_Y = -.31f / l; LIGHT_Z = 1 / l;
        float r = (float) Math.sqrt(.24 * .24 + .62 * .62 + .63 * .63);
        REF_X = -.24f / r; REF_Y = -.62f / r; REF_Z = .63f / r;
    }

    /** Draws the deck with depth, then clears depth so the reward model draws on top. */
    static void draw(GuiGraphics g, View view, State st) {
        if (st.alpha <= 0) return;
        g.flush();
        Matrix4f pose = g.pose().last().pose();
        RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
        RenderSystem.enableDepthTest();
        RenderSystem.depthFunc(GL11.GL_LEQUAL);
        RenderSystem.depthMask(true);
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        try {
            float[] t = st.tint;
            float[] ring = {t[0] + (1 - t[0]) * .19f, t[1] + (1 - t[1]) * .19f, t[2] + (1 - t[2]) * .19f};
            // The tile floor, from the baked texture.
            floor(pose, view, st);
            // Rim, segments, strips, the hologram band and the marks.
            RenderSystem.setShader(GameRenderer::getPositionColorShader);
            BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
            float[][] pts = new float[4][3];
            float[][] world = new float[4][3];
            for (int i = 0; i < QUADS.size(); i++) {
                float[] q = QUADS.get(i);
                int mat = MATS.get(i);
                for (int k = 0; k < 4; k++) {
                    float x = q[k * 3], y = q[k * 3 + 1], z = q[k * 3 + 2];
                    view.project(x, y, z, pts[k]);
                    world[k][0] = view.rotX(x, y); world[k][1] = view.rotY(x, y); world[k][2] = z;
                }
                float r, gr, bl;
                if (mat == 3) {
                    r = Math.min(1, t[0] * 1.14f + .11f); gr = Math.min(1, t[1] * 1.14f + .11f); bl = Math.min(1, t[2] * 1.14f + .11f);
                } else if (mat == 5) {
                    float k = .06f + .19f * Math.abs(st.surge);
                    r = ring[0] + (1 - ring[0]) * k; gr = ring[1] + (1 - ring[1]) * k; bl = ring[2] + (1 - ring[2]) * k;
                } else {
                    // Flat face normal, turned toward the camera as the page's screen-space derivative normal is.
                    float[] n = normal(world, view);
                    float lighting = .61f + .33f * Math.max(0, n[0] * LIGHT_X + n[1] * LIGHT_Y + n[2] * LIGHT_Z);
                    if (mat == 1) {
                        float grain = .83f + .075f * (Math.floorMod((int) Math.floor(q[2] * 75) + (int) Math.floor(q[1] * 30), 3));
                        r = .15f * grain; gr = .20f * grain; bl = .29f * grain;
                    } else if (mat == 2) {
                        float reflected = (float) Math.pow(Math.max(0, n[0] * REF_X + n[1] * REF_Y + n[2] * REF_Z), 5);
                        r = .33f + reflected * .25f; gr = .41f + reflected * .32f; bl = .52f + reflected * .38f;
                    } else if (mat == 4) {
                        r = .49f; gr = .35f; bl = .17f;
                    } else {
                        r = .15f; gr = .20f; bl = .29f;
                    }
                    r *= lighting; gr *= lighting; bl *= lighting;
                }
                int c = AstralGfx.argb(AstralGfx.rgb(r * st.dim, gr * st.dim, bl * st.dim), st.alpha);
                for (int k : new int[] {0, 1, 2, 0, 2, 3}) b.addVertex(pose, pts[k][0], pts[k][1], 400 + pts[k][2] * 60).setColor(c);
            }
            MeshData data = b.build();
            if (data != null) BufferUploader.drawWithShader(data);
            // The light on the floor: centre glow, ring halo, shock wave and echo ring, added on top.
            glow(pose, view, st, ring);
        } finally {
            RenderSystem.depthMask(true);
            RenderSystem.disableDepthTest();
            RenderSystem.defaultBlendFunc();
            RenderSystem.enableCull();
            RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
        }
    }

    private static float[] normal(float[][] w, View view) {
        float ax = w[1][0] - w[0][0], ay = w[1][1] - w[0][1], az = w[1][2] - w[0][2];
        float bx = w[3][0] - w[0][0], by = w[3][1] - w[0][1], bz = w[3][2] - w[0][2];
        if (ax * ax + ay * ay + az * az < 1e-12f) { ax = w[2][0] - w[1][0]; ay = w[2][1] - w[1][1]; az = w[2][2] - w[1][2]; }
        if (bx * bx + by * by + bz * bz < 1e-12f) { bx = w[2][0] - w[3][0]; by = w[2][1] - w[3][1]; bz = w[2][2] - w[3][2]; }
        float nx = ay * bz - az * by, ny = az * bx - ax * bz, nz = ax * by - ay * bx;
        float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (len < 1e-9f) return new float[] {0, 0, 1};
        nx /= len; ny /= len; nz /= len;
        if (nx * view.ex + ny * view.ey + nz * view.ez < 0) { nx = -nx; ny = -ny; nz = -nz; }
        return new float[] {nx, ny, nz};
    }

    private static void floor(Matrix4f pose, View view, State st) {
        RenderSystem.setShaderTexture(0, AstralLoom.tex("deck_top"));
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_TEX_COLOR);
        int c = AstralGfx.argb(AstralGfx.rgb(st.dim, st.dim, st.dim), st.alpha);
        int segments = 96, rings = 6;
        float[] p = new float[3];
        for (int ring = 0; ring < rings; ring++) {
            float r0 = 1.62f * ring / rings, r1 = 1.62f * (ring + 1) / rings;
            for (int s = 0; s < segments; s++) {
                double a0 = s * Math.PI * 2 / segments, a1 = (s + 1) * Math.PI * 2 / segments;
                float[][] corner = {
                    {(float) (r0 * Math.cos(a0)), (float) (r0 * Math.sin(a0))}, {(float) (r1 * Math.cos(a0)), (float) (r1 * Math.sin(a0))},
                    {(float) (r1 * Math.cos(a1)), (float) (r1 * Math.sin(a1))}, {(float) (r0 * Math.cos(a1)), (float) (r0 * Math.sin(a1))}};
                for (int k : new int[] {0, 1, 2, 0, 2, 3}) {
                    view.project(corner[k][0], corner[k][1], 0, p);
                    b.addVertex(pose, p[0], p[1], 400 + p[2] * 60).setUv(corner[k][0] / 3.24f + .5f, .5f - corner[k][1] / 3.24f).setColor(c);
                }
            }
        }
        MeshData data = b.build();
        if (data != null) BufferUploader.drawWithShader(data);
    }

    private static void glow(Matrix4f pose, View view, State st, float[] ring) {
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        RenderSystem.depthMask(false);
        float surge = Math.abs(st.surge);
        // Sample the radius finely where the light bands are.
        List<Float> radii = new ArrayList<>();
        for (float r = 0; r < 1.62f; r += .04f) radii.add(r);
        for (float centre : new float[] {RING, st.waveRadius, st.echoRadius}) {
            if (centre < -.2f || centre > 1.8f) continue;
            for (float r = centre - .14f; r <= centre + .14f; r += .006f) if (r > 0 && r < 1.62f) radii.add(r);
        }
        radii.add(1.62f);
        float[] rs = new float[radii.size()];
        for (int i = 0; i < rs.length; i++) rs[i] = radii.get(i);
        Arrays.sort(rs);
        float lighting = .61f + .33f * LIGHT_Z;
        int[] colors = new int[rs.length];
        float[] t = st.tint;
        for (int i = 0; i < rs.length; i++) {
            float r = rs[i];
            float d = r - RING, w = r - st.waveRadius, e = r - st.echoRadius;
            float centre = .12f * (float) Math.exp(-r * .75f);
            float halo = .28f * (float) Math.exp(-d * d * 315) + .10f * (float) Math.exp(-d * d * 28);
            float wave = surge * (.60f * (float) Math.exp(-w * w * 320) + .17f * (float) Math.exp(-w * w * 48));
            float echo = .64f * (float) Math.exp(-e * e * 520);
            float k = lighting * st.dim;
            float cr = (t[0] * (centre + echo) + ring[0] * (halo + wave)) * k;
            float cg = (t[1] * (centre + echo) + ring[1] * (halo + wave)) * k;
            float cb = (t[2] * (centre + echo) + ring[2] * (halo + wave)) * k;
            colors[i] = AstralGfx.argb(AstralGfx.rgb(cr, cg, cb), st.alpha);
        }
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
        int segments = 80;
        float[] p = new float[3];
        float[][] cosSin = new float[segments + 1][2];
        for (int s = 0; s <= segments; s++) {
            double a = s * Math.PI * 2 / segments;
            cosSin[s][0] = (float) Math.cos(a); cosSin[s][1] = (float) Math.sin(a);
        }
        float[][] row0 = new float[segments + 1][3], row1 = new float[segments + 1][3];
        for (int s = 0; s <= segments; s++) { view.project(rs[0] * cosSin[s][0], rs[0] * cosSin[s][1], .0005f, p); row0[s] = p.clone(); }
        for (int i = 1; i < rs.length; i++) {
            if (rs[i] - rs[i - 1] < 1e-5f) continue;
            for (int s = 0; s <= segments; s++) { view.project(rs[i] * cosSin[s][0], rs[i] * cosSin[s][1], .0005f, p); row1[s] = p.clone(); }
            int c0 = colors[i - 1], c1 = colors[i];
            if (((c0 | c1) & 0xffffff) != 0) {
                for (int s = 0; s < segments; s++) {
                    vertex(b, pose, row0[s], c0); vertex(b, pose, row1[s], c1); vertex(b, pose, row1[s + 1], c1);
                    vertex(b, pose, row0[s], c0); vertex(b, pose, row1[s + 1], c1); vertex(b, pose, row0[s + 1], c0);
                }
            }
            float[][] swap = row0; row0 = row1; row1 = swap;
        }
        MeshData data = b.build();
        if (data != null) BufferUploader.drawWithShader(data);
        RenderSystem.depthMask(true);
        RenderSystem.defaultBlendFunc();
    }

    private static void vertex(BufferBuilder b, Matrix4f pose, float[] p, int c) {
        b.addVertex(pose, p[0], p[1], 400 + p[2] * 60).setColor(c);
    }

    // ------------------------------------------------------------------ ring sparks

    private static final float[][] EMITTERS = new float[24][3];
    static {
        for (int i = 0; i < 24; i++) {
            double angle = (i + .25 * Math.sin(i * 5.41)) * Math.PI * 2 / 24;
            EMITTERS[i][0] = (float) (Math.cos(angle) * RING);
            EMITTERS[i][1] = (float) (Math.sin(angle) * RING);
            EMITTERS[i][2] = (float) ((i * .61803399 + .13) % 1);
        }
    }

    /**
     * The 24 sparks rising from the hologram ring. Those behind the reward (front = false) draw before it and those in
     * front after it, standing in for the page's depth test.
     */
    static void sparks(GuiGraphics g, View view, State st, double time, boolean front) {
        if (st.alpha <= 0) return;
        float surge = Math.abs(st.surge);
        float[] t = st.tint;
        float[] ring = {t[0] + (1 - t[0]) * .19f, t[1] + (1 - t[1]) * .19f, t[2] + (1 - t[2]) * .19f};
        int tail = AstralGfx.rgb(t[0] * st.dim, t[1] * st.dim, t[2] * st.dim);
        float hr = ring[0] + (1 - ring[0]) * .22f, hg = ring[1] + (1 - ring[1]) * .22f, hb = ring[2] + (1 - ring[2]) * .22f;
        int head = AstralGfx.rgb(hr * st.dim, hg * st.dim, hb * st.dim);
        float[] p = new float[3];
        for (float[] emitter : EMITTERS) {
            float seed = emitter[2];
            double raw = seed + time * (.34 + .145 * seed);
            float age = (float) (raw - Math.floor(raw));
            float ox = emitter[0], oy = emitter[1];
            float len = (float) Math.sqrt(ox * ox + oy * oy);
            float nx = ox / len, ny = oy / len, tx = -ny, ty = nx;
            float out = .055f * age + .16f * surge * age, side = (float) Math.sin(age * 3.3) * (.12f * seed - .045f);
            float x = ox + nx * out + tx * side, y = oy + ny * out + ty * side;
            float z = .005f + age * (.94f + .69f * seed + .64f * surge);
            if (z < .004f) continue;
            boolean near = view.rotX(x, y) * view.ex + view.rotY(x, y) * view.ey > 0;
            if (near != front) continue;
            float life = smooth(.006f, .086f, age) * (1 - smooth(.59f, 1, age)) * (1 + .34f * surge);
            if (life <= 0) continue;
            view.project(x, y, z, p);
            float w = (.054f + seed * .046f) * UNIT * view.zoom, h = (.14f + seed * .15f) * UNIT * view.zoom;
            float left = p[0] - w / 2, top = p[1] - h * .24f;
            float alpha = life * st.alpha;
            AstralGfx.texture(g, AstralLoom.tex("particle_tail"), left, top, w, h, tail, alpha, false);
            AstralGfx.texture(g, AstralLoom.tex("particle_core"), left, top, w, h, head, alpha, false);
        }
    }

    private static float smooth(float a, float b, float x) {
        float t = Math.max(0, Math.min(1, (x - a) / (b - a)));
        return t * t * (3 - 2 * t);
    }
}
