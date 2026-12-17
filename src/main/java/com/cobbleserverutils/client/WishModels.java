package com.cobbleserverutils.client;

import com.cobbleserverutils.economy.WishKind27;
import com.cobbleserverutils.economy.WishTypes27;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexSorting;
import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL11;

/**
 * GPT's two wish models: the Cosmic Wish with its Pokemon holograms when the server plays Cobblemon gacha, and the Orrery in every other mode.
 * Both loaders draw wishes through this class. tools/build-wish-models.py makes the model files.
 */
public final class WishModels {
    private static final ResourceLocation WHITE = ResourceLocation.withDefaultNamespace("textures/misc/white.png"), GLOW = of("textures/misc/wish_glow.png");
    private static final String[] SPECIES = {"pikachu", "eevee", "gengar", "charizard", "lucario", "mew"}, KINDS = {"gacha", "solar", "lunar", "verdant"};
    private static final int BRIGHT = 15728880;
    private static final long START = System.nanoTime();
    /** How the three rings of the Cosmic Wish lie; their lights and comets follow them. */
    private static final Quaternionf[] LYING = {new Quaternionf(), new Quaternionf().rotationX((float) Math.PI / 2), new Quaternionf().rotationXYZ(0, (float) Math.PI / 2, (float) Math.PI / 2)};
    private static final int[] COMET = {0xffbd35, 0x29ecff, 0xe482ff};

    /** The faces of one part: corners and normals, and for each face its colour per wish kind, how it is lit and where its shimmer starts. */
    private record Part(float[] at, float[] normal, int[][] colour, byte[] glow, byte[] phase) {}

    private static Map<String, Part> cosmic, orrery;
    /** Up for the wish being drawn, whichever way its parts are turned: things that glow are lit as if they faced it. */
    private static final Vector3f UP = new Vector3f();

    private WishModels() {}

    private static ResourceLocation of(String path) { return ResourceLocation.fromNamespaceAndPath("cobbleserverutils", path); }

    /** Whether wishes have the Cosmic look: only while the server plays Cobblemon gacha. */
    public static boolean cosmic() { return "COBBLEMON".equals(WishClient27.state.mode); }

    /** The flat picture of a wish, in the look of the server's gacha mode. */
    static ResourceLocation icon(WishKind27 kind) { return of("textures/item/wish_flat_" + (cosmic() ? "cosmic_" : "orrery_") + kind.name().toLowerCase(Locale.ROOT) + ".png"); }

    /** The same wish as a large, smooth picture for the menu. */
    static String picture(WishKind27 kind) { return "wish_" + (cosmic() ? "cosmic_" : "orrery_") + kind.name().toLowerCase(Locale.ROOT); }

    /** The usual wish, large enough for the middle of the menu. */
    static String large() { return cosmic() ? "wish_cosmic_large" : "wish_orrery_large"; }

    // ------------------------------------------------------------------ moving icons

    /** Small pictures serve all icons of a kind, the large one is for the middle of the menu. */
    private static final int SMALL = 256, LARGE = 1024;
    /** How much of an item's square the flat pictures show, and how much more the moving ones do, as the rings swing out. */
    private static final float ORRERY = .857f, COSMIC = .903f, MORE = 1.3f;
    private static final Map<String, Film> FILMS = new HashMap<>();
    /** The moving picture is being painted, so the player's choice for wish items does not count. */
    private static boolean filming, broken;

    private static final class Film {
        TextureTarget target;
        long painted;
    }

    /**
     * A wish in a menu, playing its animation. However many icons there are, its model is drawn once per frame, into a
     * picture of its own that can then be faded, turned and made small smoothly.
     */
    static void icon(GuiGraphics g, WishKind27 kind, float cx, float cy, float size, float degrees, float strength, boolean large) {
        if (GachaOptions.Switch.WISH_ICONS.on() && !ResonanceKit.still() && !broken) {
            var film = FILMS.computeIfAbsent(kind + (cosmic() ? "c" : "o") + large, key -> new Film());
            long now = System.nanoTime();
            if (film.target == null || now - film.painted > 8_000_000) {
                paint(g, kind, film, large ? LARGE : SMALL);
                film.painted = now;
            }
            if (!broken) {
                double turn = Math.toRadians(degrees), cos = Math.cos(turn), sin = Math.sin(turn), side = size * MORE / 2;
                // The models are lit for the world, so their own light is added a second time, more so where they are tiny.
                for (int pass = 0; pass < 2; pass++) {
                    int own = pass == 0 ? 0xffffff : large ? 0x505050 : 0xb0b0b0;
                    ResonanceArt.begin(g, film.target.getColorTextureId());
                    if (pass == 1) RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE, GlStateManager.SourceFactor.ZERO, GlStateManager.DestFactor.ONE);
                    for (int i = 0; i < 4; i++) {
                        double x = i < 2 ? -side : side, y = i == 0 || i == 3 ? -side : side;
                        ResonanceArt.corner((float) (cx + x * cos - y * sin), (float) (cy + x * sin + y * cos), i < 2 ? 0 : 1, y < 0 ? 1 : 0, own, strength, false);
                    }
                    ResonanceArt.end();
                }
                return;
            }
        }
        ResonanceArt.turned(g, large ? large() : picture(kind), cx, cy, size, size, degrees, strength);
    }

    private static void paint(GuiGraphics g, WishKind27 kind, Film film, int size) {
        g.flush();
        int bound = GlStateManager.getBoundFramebuffer();
        int[] view = {GlStateManager.Viewport.x(), GlStateManager.Viewport.y(), GlStateManager.Viewport.width(), GlStateManager.Viewport.height()};
        boolean cut = GL11.glIsEnabled(GL11.GL_SCISSOR_TEST);
        if (cut) GlStateManager._disableScissorTest();
        var pose = g.pose();
        pose.pushPose();
        RenderSystem.backupProjectionMatrix();
        filming = true;
        try {
            if (film.target == null) film.target = new TextureTarget(size, size, true, Minecraft.ON_OSX);
            film.target.setClearColor(0, 0, 0, 0);
            film.target.clear(Minecraft.ON_OSX);
            film.target.bindWrite(true);
            float wide = 16 * MORE * (cosmic() ? COSMIC : ORRERY);
            var flat = new Matrix4f(RenderSystem.getProjectionMatrix());
            flat.m00(2 / wide).m30(-1).m11(-2 / wide).m31(1);
            RenderSystem.setProjectionMatrix(flat, VertexSorting.ORTHOGRAPHIC_Z);
            RenderSystem.setShaderColor(1, 1, 1, 1);
            RenderSystem.enableDepthTest();
            RenderSystem.depthMask(true);
            pose.last().pose().identity();
            pose.last().normal().identity();
            pose.translate(wide / 2 - 8, wide / 2 - 8, 0);
            g.renderItem(new ItemStack(WishTypes27.item(kind)), 0, 0);
            g.flush();
            GlStateManager._bindTexture(film.target.getColorTextureId());
            PrismArt.smooth();
        } catch (RuntimeException | LinkageError failure) {
            broken = true;
            System.err.println("[CobbleGacha] The moving wish icons are off: " + failure);
        } finally {
            filming = false;
            RenderSystem.restoreProjectionMatrix();
            pose.popPose();
            GlStateManager._glBindFramebuffer(0x8D40, bound);
            GlStateManager._viewport(view[0], view[1], view[2], view[3]);
            if (cut) GlStateManager._enableScissorTest();
        }
    }

    // ------------------------------------------------------------------ the model files

    private static Map<String, Part> model(boolean cosmic) {
        if (cosmic && WishModels.cosmic != null) return WishModels.cosmic;
        if (!cosmic && orrery != null) return orrery;
        Map<String, Part> parts;
        String file = "/assets/cobbleserverutils/wish/" + (cosmic ? "cosmic" : "orrery") + ".bin";
        try (var stream = WishModels.class.getResourceAsStream(file)) {
            if (stream == null) throw new IOException("missing");
            parts = read(new DataInputStream(new BufferedInputStream(stream)));
        } catch (IOException failure) {
            System.err.println("[CobbleGacha] The wish model " + file + " could not be read: " + failure);
            parts = Map.of();
        }
        if (cosmic) WishModels.cosmic = parts;
        else orrery = parts;
        return parts;
    }

    private static Map<String, Part> read(DataInputStream in) throws IOException {
        int colours = in.readInt();
        int[][] table = new int[colours][4];
        byte[] glows = new byte[colours], phases = new byte[colours];
        for (int i = 0; i < colours; i++) {
            for (int kind = 0; kind < 4; kind++) table[i][kind] = in.readUnsignedByte() << 16 | in.readUnsignedByte() << 8 | in.readUnsignedByte();
            int alpha = in.readUnsignedByte() << 24;
            for (int kind = 0; kind < 4; kind++) table[i][kind] |= alpha;
            glows[i] = in.readByte();
            phases[i] = in.readByte();
        }
        var parts = new HashMap<String, Part>();
        for (int left = in.readInt(); left > 0; left--) {
            String name = in.readUTF();
            int count = in.readInt();
            var part = new Part(new float[count * 12], new float[count * 3], new int[4][count], new byte[count], new byte[count]);
            for (int i = 0; i < count; i++) {
                for (int k = 0; k < 12; k++) part.at[i * 12 + k] = in.readShort() / 32767f;
                for (int k = 0; k < 3; k++) part.normal[i * 3 + k] = in.readByte() / 127f;
                int colour = in.readUnsignedShort();
                for (int kind = 0; kind < 4; kind++) part.colour[kind][i] = table[colour][kind];
                part.glow[i] = glows[colour];
                part.phase[i] = phases[colour];
            }
            parts.put(name, part);
        }
        return parts;
    }

    // ------------------------------------------------------------------ drawing

    /** Draws a wish in a block-sized space, as an item renderer is asked to. */
    public static void render(ItemStack stack, PoseStack poses, MultiBufferSource buffers, int light, int overlay) {
        var found = WishTypes27.kind(stack);
        var kind = found == null ? WishKind27.GACHA : found;
        var fx = UiStyle36.wishFx();
        poses.pushPose();
        try {
            poses.translate(.5, .5, .5);
            poses.last().normal().transform(UP.set(0, 1, 0));
            if (fx == UiStyle36.WishFx.FLAT && !filming) flat(kind, poses, buffers, light, overlay);
            else {
                boolean moving = fx == UiStyle36.WishFx.FULL || filming;
                double seconds = (System.nanoTime() - START) * 1e-9;
                if (cosmic()) cosmicWish(kind.ordinal(), poses, buffers, moving ? seconds : 2, moving, light, overlay);
                else orrery(kind.ordinal(), poses, buffers, moving ? seconds : 0, light, overlay);
            }
        } finally {
            poses.popPose();
        }
    }

    private static void flat(WishKind27 kind, PoseStack poses, MultiBufferSource buffers, int light, int overlay) {
        var out = buffers.getBuffer(RenderType.entityCutoutNoCull(icon(kind)));
        var pose = poses.last();
        float[][] corners = {{-.5f, -.5f, 0, 1}, {.5f, -.5f, 1, 1}, {.5f, .5f, 1, 0}, {-.5f, .5f, 0, 0}};
        // In menus, where down counts upward, the picture faces the player squarely instead of leaning like the models.
        boolean menu = RenderSystem.getProjectionMatrix().m33() != 0;
        var axes = menu ? viewer(poses) : new Vector3f[] {new Vector3f(1, 0, 0), new Vector3f(0, -1, 0)};
        for (float[] c : corners) out.addVertex(pose, axes[0].x * c[0] - axes[1].x * c[1], axes[0].y * c[0] - axes[1].y * c[1], axes[0].z * c[0] - axes[1].z * c[1]).setColor(-1).setUv(c[2], c[3]).setOverlay(overlay).setLight(light).setNormal(pose, 0, 1, 0);
    }

    /** Minecraft's rotation order with the spin first, then X, Y and Z. */
    private static void tilt(PoseStack poses, double x, double y, double z) { poses.mulPose(new Quaternionf().rotationZYX((float) z, (float) y, (float) x)); }

    private static void orrery(int kind, PoseStack poses, MultiBufferSource buffers, double seconds, int light, int overlay) {
        var parts = model(false);
        var out = buffers.getBuffer(RenderType.entitySolid(WHITE));
        double a = seconds % 12 * Math.PI / 6;
        poses.translate(0, .014 * Math.sin(seconds * 1.8), 0);
        poses.pushPose();
        poses.mulPose(new Quaternionf().rotationXYZ((float) (.16 * Math.sin(a)), (float) (.32 * Math.sin(a * 2)), (float) a));
        solid(parts.get("heart"), kind, poses, out, light, overlay);
        poses.popPose();
        for (int i = 0; i < 3; i++) {
            poses.pushPose();
            tilt(poses, new double[] {.32, .88, -1.17}[i] + .145 * Math.sin(a + i), new double[] {-.17, -.44, -.66}[i] + .13 * Math.cos(a + i), new double[] {.1, .12, .22}[i] + .135 * Math.sin(a * 2 + i));
            poses.mulPose(new Quaternionf().rotationZ((float) ((i % 2 == 0 ? -a : a) + new double[] {.35, .74, -.85}[i])));
            solid(parts.get("band" + i), kind, poses, out, light, overlay);
            solid(parts.get("stones" + i + "_" + KINDS[kind]), kind, poses, out, light, overlay);
            poses.popPose();
        }
    }

    private static void cosmicWish(int kind, PoseStack poses, MultiBufferSource buffers, double seconds, boolean moving, int light, int overlay) {
        var parts = model(true);
        poses.translate(0, .024 * Math.sin(seconds * 1.8), 0);
        var out = buffers.getBuffer(RenderType.entitySolid(WHITE));
        for (int i = 0; i < 3; i++) {
            poses.pushPose();
            turn(poses, WishMotion.pose(i + 1, seconds));
            solid(parts.get("ring" + i), kind, poses, out, light, overlay);
            poses.mulPose(LYING[i]);
            for (int k = 0; k < 2; k++) {
                poses.pushPose();
                poses.mulPose(new Quaternionf().rotationZ((float) (k * Math.PI - seconds * (.62 + i * .18) % (2 * Math.PI))));
                solid(parts.get("runner" + i), kind, poses, out, light, overlay);
                poses.popPose();
            }
            poses.popPose();
            if (!moving) continue;
            poses.pushPose();
            turn(poses, WishMotion.pose(i + 4, seconds));
            solid(parts.get("comet" + i), kind, poses, out, light, overlay);
            poses.popPose();
        }
        poses.pushPose();
        turn(poses, WishMotion.pose(0, seconds));
        solid(parts.get("belt"), kind, poses, out, light, overlay);
        solid(parts.get("stars"), kind, poses, out, light, overlay);
        poses.popPose();
        if (moving) {
            var shine = buffers.getBuffer(RenderType.entityTranslucentEmissive(GLOW));
            for (int i = 0; i < 3; i++) {
                poses.pushPose();
                turn(poses, WishMotion.pose(i + 4, seconds));
                poses.mulPose(LYING[i]);
                for (int k = 0; k < 5; k++) {
                    double back = -k * .13;
                    shine(poses, shine, (float) (7.12 / 16 * Math.cos(back)), (float) (7.12 / 16 * Math.sin(back)), k == 0 ? .066f : .042f - k * .005f, COMET[i] | (k == 0 ? 210 : 120 - k * 22) << 24);
                }
                poses.popPose();
            }
            hologram(parts, poses, buffers, seconds, overlay);
        }
        // The glass comes last, so everything inside is seen through it.
        poses.pushPose();
        turn(poses, WishMotion.pose(0, seconds));
        glass(parts.get("glass"), kind, poses, buffers.getBuffer(RenderType.entityTranslucentCull(WHITE)), seconds, overlay);
        poses.popPose();
    }

    private static void turn(PoseStack poses, float[] p) {
        poses.mulPose(new Quaternionf().rotationXYZ(p[0], p[1], p[2]));
        poses.scale(p[3], p[3], p[3]);
    }

    private static void solid(Part part, int kind, PoseStack poses, VertexConsumer out, int light, int overlay) {
        if (part == null) return;
        // Stones and crystal give a little light of their own.
        int half = Math.max(light & 0xffff, 9 << 4) | light & 0xffff0000;
        int[] colour = part.colour[kind];
        var m = poses.last().pose();
        var n = poses.last().normal();
        var eye = eye(poses);
        for (int i = 0; i < colour.length; i++) if (seen(part, i, eye)) quad(part, i, colour[i], m, n, out, part.glow[i] == 1 ? BRIGHT : part.glow[i] == 2 ? half : light, overlay);
    }

    private static void quad(Part part, int i, int colour, Matrix4f m, Matrix3f n, VertexConsumer out, int light, int overlay) {
        float a = part.normal[i * 3], b = part.normal[i * 3 + 1], c = part.normal[i * 3 + 2];
        // Glowing faces have no dark side, and the crystal's is soft.
        float own = part.glow[i] == 1 ? 0 : part.glow[i] == 2 ? .6f : 1, up = 1 - own;
        float nx = own * (n.m00() * a + n.m10() * b + n.m20() * c) + up * UP.x, ny = own * (n.m01() * a + n.m11() * b + n.m21() * c) + up * UP.y, nz = own * (n.m02() * a + n.m12() * b + n.m22() * c) + up * UP.z;
        for (int k = i * 12, end = k + 12; k < end; k += 3) {
            float x = part.at[k], y = part.at[k + 1], z = part.at[k + 2];
            out.addVertex(m.m00() * x + m.m10() * y + m.m20() * z + m.m30(), m.m01() * x + m.m11() * y + m.m21() * z + m.m31(), m.m02() * x + m.m12() * y + m.m22() * z + m.m32(),
                colour, .5f, .5f, overlay, light, nx, ny, nz);
        }
    }

    /** Where the viewer's right, up and forward point inside the current pose. */
    private static Vector3f[] viewer(PoseStack poses) {
        var view = new Matrix4f(RenderSystem.getModelViewMatrix()).mul(poses.last().pose());
        var axes = new Vector3f[3];
        for (int i = 0; i < 3; i++) axes[i] = new Vector3f(view.get(0, i), view.get(1, i), view.get(2, i)).normalize();
        return axes;
    }

    /** Where the viewer is inside the current pose; with a last part of 0 it is only a direction, as in menus, which have no perspective. */
    private static float[] eye(PoseStack poses) {
        if (RenderSystem.getProjectionMatrix().m33() != 0) {
            var forward = viewer(poses)[2];
            return new float[] {forward.x, forward.y, forward.z, 0};
        }
        var at = new Matrix4f(RenderSystem.getModelViewMatrix()).mul(poses.last().pose()).invertAffine().transformPosition(new Vector3f());
        return new float[] {at.x, at.y, at.z, 1};
    }

    /** Whether a face is turned to the viewer. The others would be thrown away later anyway. */
    private static boolean seen(Part part, int i, float[] eye) {
        int k = i * 12, n = i * 3;
        return part.normal[n] * (eye[0] - part.at[k] * eye[3]) + part.normal[n + 1] * (eye[1] - part.at[k + 1] * eye[3]) + part.normal[n + 2] * (eye[2] - part.at[k + 2] * eye[3]) > 0;
    }

    private static void shine(PoseStack poses, VertexConsumer out, float x, float y, float size, int colour) {
        var axes = viewer(poses);
        var m = poses.last().pose();
        for (int k = 0; k < 4; k++) {
            float u = k == 1 || k == 2 ? 1 : 0, v = k > 1 ? 1 : 0, right = (u * 2 - 1) * size, up = (v * 2 - 1) * size;
            var at = m.transformPosition(new Vector3f(x, y, 0).fma(right, axes[0]).fma(up, axes[1]));
            out.addVertex(at.x, at.y, at.z, colour, u, v, OverlayTexture.NO_OVERLAY, BRIGHT, 0, 1, 0);
        }
    }

    /** The nebula in the glass: each face brightens and fades in turn, and the ball's edge catches more light than its middle. */
    private static void glass(Part part, int kind, PoseStack poses, VertexConsumer out, double seconds, int overlay) {
        if (part == null) return;
        var forward = viewer(poses)[2];
        var eye = eye(poses);
        var m = poses.last().pose();
        var n = poses.last().normal();
        int time = (int) (seconds * 34);
        int[] colour = part.colour[kind];
        for (int i = 0; i < colour.length; i++) {
            if (!seen(part, i, eye)) continue;
            float x = part.at[i * 12], y = part.at[i * 12 + 1], z = part.at[i * 12 + 2];
            float facing = Math.abs(x * forward.x + y * forward.y + z * forward.z) / .2219f, edge = 1 - Math.min(1, facing);
            edge *= edge;
            float drift = .5f + .5f * net.minecraft.util.Mth.sin(((part.phase[i] & 255) + time & 255) * (float) (Math.PI / 128));
            float lift = .78f + .3f * drift + .45f * edge, alpha = (colour[i] >>> 24) * (.38f + .3f * drift) + 150 * edge;
            int r = Math.min(255, (int) ((colour[i] >> 16 & 255) * lift)), g = Math.min(255, (int) ((colour[i] >> 8 & 255) * lift)), b = Math.min(255, (int) ((colour[i] & 255) * lift));
            quad(part, i, Math.min(235, (int) alpha) << 24 | r << 16 | g << 8 | b, m, n, out, BRIGHT, overlay);
        }
    }

    /** The rainbow Pokemon in the glass: each shows for 3.6 seconds, pulsing once a beat and fading at both ends. */
    private static void hologram(Map<String, Part> parts, PoseStack poses, MultiBufferSource buffers, double seconds, int overlay) {
        long cycle = (long) Math.floor(seconds / 3.6);
        double local = seconds - cycle * 3.6;
        float fade = (float) Math.clamp(Math.min(local / .5, (3.6 - local) / .5), 0, 1), opacity = fade * .96f;
        var part = parts.get("holo_" + SPECIES[(int) Math.floorMod(cycle, 6L)]);
        if (fade <= .0011f || part == null) return;
        poses.pushPose();
        poses.mulPose(new Quaternionf().rotationY((float) (.13 * Math.sin(seconds * .8))));
        float pulse = (float) (.88 + .10 * Math.sin(local * Math.PI));
        poses.scale(pulse, pulse, pulse);
        var out = buffers.getBuffer(RenderType.entityTranslucentEmissive(WHITE));
        var m = poses.last().pose();
        var n = poses.last().normal();
        double phase = seconds * .075 * 2 * Math.PI, cos = Math.cos(phase), sin = Math.sin(phase);
        int alpha = Math.round(opacity * 255) << 24;
        for (int i = 0; i < part.glow.length; i++) {
            // The colours run up the figure.
            double height = (part.at[i * 12 + 1] + part.at[i * 12 + 7]) / 2 * 16 / 4.7 * .85 * 2 * Math.PI, x = Math.cos(height), y = Math.sin(height);
            double c = x * cos - y * sin, h = y * cos + x * sin;
            int colour = alpha | (int) (255 * (.80 + .20 * c)) << 16 | (int) (255 * Math.min(1, .80 - .10 * c + .17320508075688773 * h)) << 8 | (int) (255 * Math.min(1, .80 - .10 * c - .17320508075688773 * h));
            quad(part, i, colour, m, n, out, BRIGHT, overlay);
        }
        poses.popPose();
    }
}
