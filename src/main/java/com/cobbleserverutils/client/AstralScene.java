package com.cobbleserverutils.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;

/**
 * Real-time 3D for the Astral Loom: GPT's Blender Wishstone, shatter shards, orbital rings and reward stage, exported by
 * export_scene.py and drawn every frame at screen resolution. Motion, camera and animated materials are sampled per
 * Blender frame (24 fps) and interpolated, so it runs at the game's frame rate.
 */
final class AstralScene {
    static final int FPS = 24;
    /** The last Blender frame; the stage rests in its frame-144 orientation as the deck. */
    static final int FRAMES_OPENING = 144;
    /** Lighting, tuned against GPT's frames: ambient, light strength, specular, crystal glow and neon strength. */
    private static final float AMB = .30f, LIGHT = .90f, SPEC = 1.6f, CRYSTAL = 1.3f, NEON = .6f;
    /** The deck pose from GPT's render_platform.py: the stage enlarged 1.48 times and lowered to y = -1.38. */
    private static final float DECK_SCALE = 1.48f, DECK_Y = -1.38f;

    private static AstralScene instance;
    private static boolean failed;

    record Material(String name, ResourceLocation texture, int kind, int flags, float k, float[] color, float[] c1,
                    float[] c2, float[] c3, float metal, int shine, float[] a, float[] b) {}

    record Part(int group, int material, float[] v, int count) {}

    final int frames;
    final float ortho;
    final float[][] camera;
    final float[][] lights;
    final String[] groupNames;
    final float[][][] groups;
    final Material[] materials;
    final Part[] parts;
    final int stage;

    private AstralScene(int frames, float ortho, float[][] camera, float[][] lights, String[] groupNames, float[][][] groups,
                        Material[] materials, Part[] parts) {
        this.frames = frames;
        this.ortho = ortho;
        this.camera = camera;
        this.lights = lights;
        this.groupNames = groupNames;
        this.groups = groups;
        this.materials = materials;
        this.parts = parts;
        int s = -1;
        for (int i = 0; i < groupNames.length; i++) if (groupNames[i].startsWith("Reward stage")) s = i;
        this.stage = s;
    }

    /** The scene, loaded once; null if it could not be read, in which case the 2D deck is used. */
    static AstralScene get() {
        if (instance != null || failed) return instance;
        try {
            instance = load();
        } catch (IOException | RuntimeException error) {
            failed = true;
            System.err.println("[CobbleGacha] Astral Loom 3D scene unavailable: " + error);
        }
        return instance;
    }

    private static String text(DataInputStream in) throws IOException {
        byte[] b = new byte[in.readUnsignedShort()];
        in.readFully(b);
        return new String(b, StandardCharsets.UTF_8);
    }

    private static float[] floats(DataInputStream in, int n) throws IOException {
        float[] f = new float[n];
        for (int i = 0; i < n; i++) f[i] = in.readFloat();
        return f;
    }

    private static AstralScene load() throws IOException {
        var id = ResourceLocation.fromNamespaceAndPath(AstralLoom.NS, "scene/scene.bin");
        var resource = Minecraft.getInstance().getResourceManager().getResource(id).orElseThrow(() -> new IOException("missing " + id));
        try (var in = new DataInputStream(new BufferedInputStream(resource.open(), 1 << 16))) {
            byte[] magic = new byte[4];
            in.readFully(magic);
            if (!"ALM1".equals(new String(magic, StandardCharsets.US_ASCII))) throw new IOException("bad scene header");
            int frames = in.readInt();
            in.readInt();
            float ortho = in.readFloat();
            float[][] camera = new float[frames][];
            for (int f = 0; f < frames; f++) camera[f] = floats(in, 12);
            float[][] lights = new float[in.readInt()][];
            for (int i = 0; i < lights.length; i++) lights[i] = floats(in, 7);
            int groupCount = in.readInt();
            String[] names = new String[groupCount];
            float[][][] groups = new float[groupCount][frames][];
            for (int i = 0; i < groupCount; i++) {
                names[i] = text(in);
                for (int f = 0; f < frames; f++) groups[i][f] = floats(in, 12);
            }
            Material[] materials = new Material[in.readInt()];
            for (int i = 0; i < materials.length; i++) {
                String name = text(in), texture = text(in);
                int kind = in.readInt(), flags = in.readInt();
                in.readInt();
                float k = in.readFloat();
                float[] color = floats(in, 3), c1 = floats(in, 3), c2 = floats(in, 3), c3 = floats(in, 3);
                float metal = in.readFloat(), rough = in.readFloat();
                float[] a = floats(in, frames), b = floats(in, frames);
                // Specular exponent as a power of two (8 to 64) so the per-vertex highlight is a few squarings.
                float shine = 2 / Math.max(rough * rough, .02f);
                int squarings = shine < 12 ? 3 : shine < 24 ? 4 : shine < 48 ? 5 : 6;
                var tex = ResourceLocation.fromNamespaceAndPath(AstralLoom.NS, "textures/scene/" + (texture.isEmpty() ? "white.png" : texture));
                materials[i] = new Material(name, tex, kind, flags, k, color, c1, c2, c3, metal, squarings, a, b);
            }
            Part[] parts = new Part[in.readInt()];
            for (int i = 0; i < parts.length; i++) {
                int group = in.readInt(), material = in.readInt(), count = in.readInt();
                parts[i] = new Part(group, material, floats(in, count * 10), count);
            }
            var scene = new AstralScene(frames, ortho, camera, lights, names, groups, materials, parts);
            scene.prepareTextures();
            return scene;
        }
    }

    /** Machined textures tile across the parts, so they repeat instead of clamping. */
    private void prepareTextures() {
        var manager = Minecraft.getInstance().getTextureManager();
        for (Material m : materials) {
            var texture = manager.getTexture(m.texture);
            RenderSystem.bindTexture(texture.getId());
            GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL11.GL_REPEAT);
            GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL11.GL_REPEAT);
        }
    }

    // ------------------------------------------------------------------ sampling

    private static float[] lerp(float[][] track, double frame) {
        double f = Math.max(1, Math.min(track.length, frame)) - 1;
        int i = (int) Math.floor(f), j = Math.min(track.length - 1, i + 1);
        float t = (float) (f - i);
        float[] a = track[i], b = track[j], out = new float[a.length];
        for (int k = 0; k < a.length; k++) out[k] = a[k] + (b[k] - a[k]) * t;
        return out;
    }

    private static float channel(float[] values, double frame) {
        double f = Math.max(1, Math.min(values.length, frame)) - 1;
        int i = (int) Math.floor(f), j = Math.min(values.length - 1, i + 1);
        return values[i] + (values[j] - values[i]) * (float) (f - i);
    }

    /** The stage in its deck pose: the frame-144 orientation, enlarged and lowered as in GPT's deck renders. */
    private float[] deckMatrix() {
        float[] m = groups[stage][frames - 1].clone();
        float current = (float) Math.cbrt(Math.abs(det(m)));
        float scale = current > 1e-4f ? DECK_SCALE / current : DECK_SCALE;
        for (int r = 0; r < 3; r++) for (int c = 0; c < 3; c++) m[r * 4 + c] *= scale;
        m[3] = 0;
        m[7] = DECK_Y;
        return m;
    }

    private static float det(float[] m) {
        return m[0] * (m[5] * m[10] - m[6] * m[9]) - m[1] * (m[4] * m[10] - m[6] * m[8]) + m[2] * (m[4] * m[9] - m[5] * m[8]);
    }

    /** The point on the deck where rewards stand, in canvas coordinates, with the deck's on-screen radius. */
    float[] anchor() {
        float[] c = camera[frames - 1], g = deckMatrix();
        float[] w = apply(g, 0, 0, .044f), p = apply(c, w[0], w[1], w[2]);
        float[] e = apply(g, 1.06f, 0, .044f), q = apply(c, e[0], e[1], e[2]);
        float x = 480 + p[0] / ortho * 960, y = 270 - p[1] / ortho * 960;
        float rx = 480 + q[0] / ortho * 960;
        return new float[] {x, y, Math.abs(rx - x)};
    }

    private static float[] apply(float[] m, float x, float y, float z) {
        return new float[] {m[0] * x + m[1] * y + m[2] * z + m[3], m[4] * x + m[5] * y + m[6] * z + m[7], m[8] * x + m[9] * y + m[10] * z + m[11]};
    }

    private static float[] multiply(float[] a, float[] b) {
        float[] o = new float[12];
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 4; c++) {
                float v = a[r * 4] * b[c] + a[r * 4 + 1] * b[4 + c] + a[r * 4 + 2] * b[8 + c];
                if (c == 3) v += a[r * 4 + 3];
                o[r * 4 + c] = v;
            }
        }
        return o;
    }

    // ------------------------------------------------------------------ drawing

    /**
     * Draws the scene on the 960 x 540 canvas.
     *
     * @param frame    Blender frame, 1 to 144, fractional for smooth motion
     * @param rarity   the pull's rarity colour (0xRRGGBB)
     * @param deck     0 = the stage follows the opening; 1 = the stage rests in its deck pose
     * @param onlyDeck draw only the stage (after the opening)
     * @param dim      brightness multiplier, for the results screen
     */
    void draw(GuiGraphics g, double frame, int rarity, float deck, boolean onlyDeck, float dim) {
        float[] cam = lerp(camera, onlyDeck ? frames : frame);
        float rr = ((rarity >> 16) & 255) / 255f, rg = ((rarity >> 8) & 255) / 255f, rb = (rarity & 255) / 255f;
        float[][] world = new float[groups.length][];
        for (int i = 0; i < groups.length; i++) {
            if (onlyDeck && i != stage) continue;
            // The Wishstone and its shards come from GPT's Blender render (gem frames) when those are present.
            if (AstralFrames.GEM.present() && groupNames[i].startsWith("Wishstone")) continue;
            float[] m = lerp(groups[i], frame);
            if (i == stage && deck > 0) {
                float[] d = deckMatrix();
                for (int k = 0; k < 12; k++) m[k] += (d[k] - m[k]) * deck;
            }
            if (Math.abs(det(m)) < 1e-7f) continue;   // scaled to nothing: hidden at this moment
            world[i] = m;
        }
        g.flush();
        RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
        RenderSystem.enableDepthTest();
        RenderSystem.depthFunc(GL11.GL_LEQUAL);
        RenderSystem.depthMask(true);
        RenderSystem.disableCull();
        RenderSystem.disableBlend();
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        Matrix4f pose = g.pose().last().pose();
        try {
            for (Part part : parts) {
                float[] gm = world[part.group];
                if (gm == null) continue;
                drawPart(pose, part, multiply(cam, gm), gm, frame, rr, rg, rb, dim);
            }
            if (world[stage] != null) deckLights(pose, multiply(cam, world[stage]), rr, rg, rb, dim, deck);
        } finally {
            RenderSystem.setShaderColor(1, 1, 1, 1);
            RenderSystem.enableCull();
            RenderSystem.disableDepthTest();
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableBlend();
            // The reward model and the HUD draw on top with their own depth.
            RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
        }
    }

    private static final java.util.Map<String, float[][]> CRYSTAL_TABLES = new java.util.HashMap<>();

    /**
     * The rendered Wishstone's colour (linear, brightest channel 1) at a 24 fps Blender frame, from neon48.txt, or
     * the current rarity's neon48_<rarity>.txt.
     */
    private static float[] crystalColour(double frame) {
        String variant = AstralFrames.variant();
        float[][] crystal = CRYSTAL_TABLES.computeIfAbsent(variant, v -> {
            String path = v.isEmpty() ? "scene/neon48.txt" : "scene/neon48_" + v + ".txt";
            try (var reader = Minecraft.getInstance().getResourceManager()
                    .openAsReader(ResourceLocation.fromNamespaceAndPath(AstralLoom.NS, path))) {
                var lines = reader.lines().map(String::trim).filter(l -> !l.isEmpty()).toList();
                float[][] table = new float[lines.size()][];
                for (int i = 0; i < lines.size(); i++) {
                    String[] p = lines.get(i).split("\\s+");
                    table[i] = new float[] {Float.parseFloat(p[1]), Float.parseFloat(p[2]), Float.parseFloat(p[3])};
                }
                return table.length > 0 ? table : new float[0][];
            } catch (IOException | RuntimeException missing) {
                return new float[0][];
            }
        });
        if (crystal.length == 0) return null;
        double at = Math.max(0, Math.min(crystal.length - 1, 2 * frame - 1));
        int i = (int) at;
        int j = Math.min(crystal.length - 1, i + 1);
        float t = (float) (at - i);
        return new float[] {crystal[i][0] + (crystal[j][0] - crystal[i][0]) * t, crystal[i][1] + (crystal[j][1] - crystal[i][1]) * t,
            crystal[i][2] + (crystal[j][2] - crystal[i][2]) * t};
    }

    private void drawPart(Matrix4f pose, Part part, float[] m, float[] gm, double frame, float rr, float rg, float rb, float dim) {
        Material mat = materials[part.material];
        RenderSystem.setShaderTexture(0, mat.texture);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_TEX_COLOR);
        float k = mat.k, metal = mat.metal;
        // Material colour for this frame.
        float br = mat.color[0], bg = mat.color[1], bb = mat.color[2];
        boolean rarityColour = (mat.flags & 1) != 0, shard = (mat.flags & 2) != 0;
        if (rarityColour || shard) { br = rr; bg = rg; bb = rb; }
        float strength = channel(mat.a, frame);
        if (mat.kind == 1 && (mat.c1[0] + mat.c1[1] + mat.c1[2]) > 0) {
            float[] crystal = crystalColour(frame);
            if (crystal != null) {
                // Ring neon follows the Wishstone's own colour: amethyst while charging, scarlet once it breaks.
                br = crystal[0]; bg = crystal[1]; bb = crystal[2];
            } else {
                float t = channel(mat.b, frame);
                br = mat.c1[0] + (rr - mat.c1[0]) * t;
                bg = mat.c1[1] + (rg - mat.c1[1]) * t;
                bb = mat.c1[2] + (rb - mat.c1[2]) * t;
            }
            strength *= NEON;
        }
        float va = channel(mat.a, frame), vb = channel(mat.b, frame);
        // The group's rotation, for normals (uniform scale, so normalising is enough).
        float[] v = part.v;
        for (int i = 0; i < part.count; i++) {
            int o = i * 10;
            float x = v[o], y = v[o + 1], z = v[o + 2];
            float cx = m[0] * x + m[1] * y + m[2] * z + m[3];
            float cy = m[4] * x + m[5] * y + m[6] * z + m[7];
            float cz = m[8] * x + m[9] * y + m[10] * z + m[11];
            float r, gr, bl;
            if (mat.kind == 1) {
                r = br * Math.min(1, strength);
                gr = bg * Math.min(1, strength);
                bl = bb * Math.min(1, strength);
            } else {
                float nx = gm[0] * v[o + 3] + gm[1] * v[o + 4] + gm[2] * v[o + 5];
                float ny = gm[4] * v[o + 3] + gm[5] * v[o + 4] + gm[6] * v[o + 5];
                float nz = gm[8] * v[o + 3] + gm[9] * v[o + 4] + gm[10] * v[o + 5];
                float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
                if (len > 0) { nx /= len; ny /= len; nz /= len; }
                float dr = AMB, dg = AMB, db = AMB, sr = 0, sg = 0, sb = 0;
                for (float[] l : lights) {
                    float w = LIGHT * l[6] / 600;
                    float d = Math.max(0, nx * l[0] + ny * l[1] + nz * l[2]);
                    float hx = l[0], hy = l[1], hz = l[2] + 1;
                    float hl = (float) Math.sqrt(hx * hx + hy * hy + hz * hz);
                    float s = Math.max(0, (nx * hx + ny * hy + nz * hz) / hl);
                    for (int q = 0; q < mat.shine; q++) s *= s;
                    dr += d * l[3] * w; dg += d * l[4] * w; db += d * l[5] * w;
                    sr += s * l[3] * w; sg += s * l[4] * w; sb += s * l[5] * w;
                }
                if (mat.kind == 2) {
                    // GPT's charge sweep: violet, then magenta, then crimson rising up the crystal.
                    float mm = v[o + 8] + v[o + 9] * .11f;
                    float f1 = smoother(-.05f, .1f, va - mm), f2 = smoother(-.035f, .18f, vb - mm);
                    float cr = mat.c1[0] + (mat.c2[0] - mat.c1[0]) * f1, cg = mat.c1[1] + (mat.c2[1] - mat.c1[1]) * f1, cb = mat.c1[2] + (mat.c2[2] - mat.c1[2]) * f1;
                    cr += (mat.c3[0] - cr) * f2; cg += (mat.c3[1] - cg) * f2; cb += (mat.c3[2] - cb) * f2;
                    float glow = Math.max(0, 1 - 20 * Math.abs(va - mm)) * 1.35f + (v[o + 9] * .92f + .31f) * f1;
                    r = cr * (.37f * dr + SPEC * sr + glow) * CRYSTAL;
                    gr = cg * (.37f * dg + SPEC * sg + glow) * CRYSTAL;
                    bl = cb * (.37f * db + SPEC * sb + glow) * CRYSTAL;
                } else {
                    float diffuse = 1 - .5f * metal, shiny = SPEC * (.4f + metal);
                    float tr = shard ? br * 2 : (rarityColour ? br : 1), tg = shard ? bg * 2 : (rarityColour ? bg : 1), tb = shard ? bb * 2 : (rarityColour ? bb : 1);
                    if (!rarityColour && !shard && mat.texture.getPath().endsWith("white.png")) { tr = br; tg = bg; tb = bb; }
                    r = k * tr * (dr * diffuse + sr * shiny + strength);
                    gr = k * tg * (dg * diffuse + sg * shiny + strength);
                    bl = k * tb * (db * diffuse + sb * shiny + strength);
                }
            }
            // Linear light to the screen's sRGB.
            b.addVertex(pose, 480 + cx / ortho * 960, 270 - cy / ortho * 960, 2000 + cz * 40)
                    .setUv(v[o + 6], v[o + 7])
                    .setColor(srgb(r * dim), srgb(gr * dim), srgb(bl * dim), 255);
        }
        MeshData data = b.build();
        if (data != null) BufferUploader.drawWithShader(data);
    }

    /** The inlaid top ring and the soft light pool on the deck, added for GPT's deck renders. */
    private void deckLights(Matrix4f pose, float[] m, float rr, float rg, float rb, float dim, float deck) {
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        RenderSystem.depthMask(false);
        RenderSystem.setShaderTexture(0, materials[0].texture.withPath("textures/scene/white.png"));
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_TEX_COLOR);
        int segments = 96;
        int cr = srgb(rr * dim), cg = srgb(rg * dim), cb = srgb(rb * dim);
        for (int i = 0; i < segments; i++) {
            double a0 = i * Math.PI * 2 / segments, a1 = (i + 1) * Math.PI * 2 / segments;
            float[][] quad = {
                {(float) (1.035 * Math.cos(a0)), (float) (1.035 * Math.sin(a0))}, {(float) (1.058 * Math.cos(a0)), (float) (1.058 * Math.sin(a0))},
                {(float) (1.058 * Math.cos(a1)), (float) (1.058 * Math.sin(a1))}, {(float) (1.035 * Math.cos(a1)), (float) (1.035 * Math.sin(a1))}};
            int alpha = (int) (255 * Math.min(1, deck * 1.2f));
            for (int q : new int[] {0, 1, 2, 0, 2, 3}) vertex(b, pose, m, quad[q][0], quad[q][1], .047f, cr, cg, cb, alpha);
            // The pool: brightest in the middle, fading out by the edge.
            int rings = 6;
            for (int ring = 0; ring < rings; ring++) {
                float r0 = 1.12f * ring / rings, r1 = 1.12f * (ring + 1) / rings;
                int alpha0 = (int) (255 * pool(r0) * deck), alpha1 = (int) (255 * pool(r1) * deck);
                float x00 = (float) (r0 * Math.cos(a0)), y00 = (float) (r0 * Math.sin(a0)), x01 = (float) (r0 * Math.cos(a1)), y01 = (float) (r0 * Math.sin(a1));
                float x10 = (float) (r1 * Math.cos(a0)), y10 = (float) (r1 * Math.sin(a0)), x11 = (float) (r1 * Math.cos(a1)), y11 = (float) (r1 * Math.sin(a1));
                vertex(b, pose, m, x00, y00, .044f, cr, cg, cb, alpha0);
                vertex(b, pose, m, x10, y10, .044f, cr, cg, cb, alpha1);
                vertex(b, pose, m, x11, y11, .044f, cr, cg, cb, alpha1);
                vertex(b, pose, m, x00, y00, .044f, cr, cg, cb, alpha0);
                vertex(b, pose, m, x11, y11, .044f, cr, cg, cb, alpha1);
                vertex(b, pose, m, x01, y01, .044f, cr, cg, cb, alpha0);
            }
        }
        MeshData data = b.build();
        if (data != null) BufferUploader.drawWithShader(data);
        RenderSystem.depthMask(true);
    }

    /** GPT's pool mask: smootherstep from 0.36 at the centre to nothing at the edge. */
    private static float pool(float r) {
        return .36f * (1 - smoother(0, 1, r / 1.12f)) * 1.4f;
    }

    private void vertex(BufferBuilder b, Matrix4f pose, float[] m, float x, float y, float z, int r, int g, int bl, int a) {
        float cx = m[0] * x + m[1] * y + m[2] * z + m[3];
        float cy = m[4] * x + m[5] * y + m[6] * z + m[7];
        float cz = m[8] * x + m[9] * y + m[10] * z + m[11];
        b.addVertex(pose, 480 + cx / ortho * 960, 270 - cy / ortho * 960, 2000 + cz * 40 + .5f).setUv(.5f, .5f).setColor(r, g, bl, Math.max(0, Math.min(255, a)));
    }

    private static float smoother(float e0, float e1, float x) {
        float t = Math.max(0, Math.min(1, (x - e0) / (e1 - e0)));
        return t * t * t * (t * (t * 6 - 15) + 10);
    }

    private static final int[] GAMMA = new int[4097];
    static {
        for (int i = 0; i <= 4096; i++) GAMMA[i] = (int) Math.round(255 * Math.pow(i / 4096.0, 1 / 2.2));
    }

    /**
     * Linear light to the screen's gamma, as 0 to 255. The textures are stored gamma-encoded too, and since
     * (a * b)^(1/2.2) = a^(1/2.2) * b^(1/2.2) the shader's texture-times-colour gives the correctly lit result.
     */
    private static int srgb(float linear) {
        if (linear <= 0) return 0;
        if (linear >= 1) return 255;
        return GAMMA[(int) (linear * 4096)];
    }

    // ------------------------------------------------------------------ effects layer

    /** Pre-rendered glow effects (Blender frames 1 to 110), packed nine to a sheet; -1 where a frame is empty. */
    static int fxBase(int frame) { return frame >= 4 && frame <= 75 ? frame - 4 : frame >= 77 && frame <= 102 ? frame - 5 : -1; }

    static int fxTint(int frame) { return frame >= 78 && frame <= 102 ? frame - 78 : -1; }

    /** Frees the effects sheets once the opening has played; they are only needed for its first four seconds. */
    static void releaseEffects() {
        var manager = Minecraft.getInstance().getTextureManager();
        for (int i = 0; i < 11; i++) manager.release(AstralLoom.tex("fx/fx_" + i));
        for (int i = 0; i < 3; i++) manager.release(AstralLoom.tex("fx/tint_" + i));
    }
}
