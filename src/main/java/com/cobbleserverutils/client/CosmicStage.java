package com.cobbleserverutils.client;

import com.cobbleserverutils.compat.FittedPokemonPreview;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.mojang.math.Axis;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL11;

/**
 * Puts Cosmic Capture's live layers (CosmicMeteor, CosmicCrater) on the gacha screen, and renders the real Minecraft
 * reward through GPT's crater camera so it stands on the stone summit and turns with the landscape.
 */
final class CosmicStage {
    /** GUI pixels per world unit while drawing the reward: the same size the Astral Loom uses. */
    private static final float UNIT = AstralDeck.UNIT;

    private static TextureTarget model;
    /** Set when this graphics driver cannot run the scene; Cosmic Capture then plays its earlier version. */
    static boolean unavailable;

    private CosmicStage() {}

    static void warm() {
        CosmicMeteor.warm();
        CosmicCrater.warm();
    }

    static void release() {
        CosmicMeteor.release();
        CosmicCrater.release();
        if (model != null) model.destroyBuffers();
        model = null;
    }

    /** Whether the player turned distortion effects off, which GPT's reduced motion setting maps to. */
    static boolean calm() { return Minecraft.getInstance().options.screenEffectScale().get() <= 0; }
    /** The same for pages and menus, which the gacha settings can also hold still. */
    static boolean still() { return NeonSkin.still(); }

    /** Applies the player's graphics settings and returns how much of the given width to render. */
    private static float detail(int width) {
        CosmicGl.mostSamples = GachaOptions.quality().samples;
        CosmicMeteor.impact = GachaOptions.Switch.SHAKE.on();
        return Math.min(1, GachaOptions.quality().width / (float) width);
    }

    // ------------------------------------------------------------------ placing layers on the screen

    /** A part of the canvas as framebuffer pixels from the top left. */
    private record Area(float x0, float y0, float x1, float y1) {
        static Area of(GuiGraphics g, float x0, float y0, float x1, float y1) {
            Matrix4f m = g.pose().last().pose();
            float s = (float) Minecraft.getInstance().getWindow().getGuiScale();
            Vector3f a = m.transformPosition(x0, y0, 0, new Vector3f()), b = m.transformPosition(x1, y1, 0, new Vector3f());
            return new Area(a.x * s, a.y * s, b.x * s, b.y * s);
        }
        int width() { return Math.max(1, Math.round(x1 - x0)); }
        int height() { return Math.max(1, Math.round(y1 - y0)); }

        void present(int texture, double alpha, boolean straight) {
            var window = Minecraft.getInstance().getWindow();
            float w = window.getWidth(), h = window.getHeight();
            CosmicCanvas.present(texture, x0 / w * 2 - 1, 1 - y1 / h * 2, x1 / w * 2 - 1, 1 - y0 / h * 2, alpha, straight);
        }
    }

    /** GPT's night sky, and his twilight with falling meteors once the crater is showing. */
    static void sky(GuiGraphics g, CosmicCrater.Sky sky, float x0, float y0, float x1, float y1) {
        g.flush();
        Area area = Area.of(g, x0, y0, x1, y1);
        sky.width = (x1 - x0) * 1120 / 960;
        sky.height = (y1 - y0) * 1120 / 960;
        float detail = detail(area.width());
        sky.nebula = Minecraft.getInstance().getTextureManager().getTexture(AstralLoom.tex("sky")).getId();
        try (CosmicGl.State state = new CosmicGl.State()) {
            int texture = CosmicCrater.sky(sky, Math.round(area.width() * detail), Math.round(area.height() * detail));
            state.output();
            area.present(texture, 1, false);
        }
    }

    /** The meteor's flight, covering the whole screen at GPT's 16:9. */
    static void flight(GuiGraphics g, CosmicMeteor.Cast cast, double seconds, double alpha, float x0, float y0, float x1, float y1) {
        if (alpha <= 0) return;
        g.flush();
        float scale = Math.max((x1 - x0) / 1280, (y1 - y0) / 720), cx = (x0 + x1) / 2, cy = (y0 + y1) / 2;
        Area area = Area.of(g, cx - 640 * scale, cy - 360 * scale, cx + 640 * scale, cy + 360 * scale);
        try (CosmicGl.State state = new CosmicGl.State()) {
            int texture = CosmicMeteor.render(cast, seconds, Math.round(area.width() * detail(area.width())), calm());
            state.output();
            area.present(texture, alpha, false);
        }
    }

    /** The crater with a reward standing in it (or none yet). */
    static void crater(GuiGraphics g, AstralLoom.Reward reward, CosmicCrater.View view, float x0, float y0, float x1, float y1) {
        g.flush();
        Area area = Area.of(g, x0, y0, x1, y1), stage = Area.of(g, 0, 0, 960, 540);
        float detail = detail(area.width());
        view.width = Math.max(1, Math.round(area.width() * detail));
        view.height = Math.max(1, Math.round(area.height() * detail));
        view.stageX = (stage.x0 - area.x0) * detail;
        view.stageY = (area.y1 - stage.y1) * detail;
        view.stageWidth = (stage.x1 - stage.x0) * detail;
        view.stageHeight = (stage.y1 - stage.y0) * detail;
        if (reward != null && view.formation > 0 && model(g, reward, view)) {
            view.model = model.getColorTextureId();
            view.modelDepth = model.getDepthTextureId();
            if (reward.pokemon) {
                // Across is the camera's right at rest, and toward the viewer its near side.
                double x = FittedPokemonPreview.footX() * CosmicCrater.SIZE / UNIT, z = FittedPokemonPreview.footZ() * CosmicCrater.SIZE / UNIT;
                view.footX = .981 * x + .194 * z;
                view.footY = .194 * x - .981 * z;
            }
        }
        try (CosmicGl.State state = new CosmicGl.State()) {
            int texture = CosmicCrater.render(view);
            state.output();
            area.present(texture, 1, true);
        }
    }

    // ------------------------------------------------------------------ the reward's own render

    /** Draws the reward alone, with depth, through the crater's camera. */
    private static boolean model(GuiGraphics g, AstralLoom.Reward reward, CosmicCrater.View view) {
        // Twice the picture's resolution for smooth edges, less on very large windows.
        double sharp = Math.max(1, Math.min(GachaOptions.quality().sharp, Math.sqrt(8_300_000.0 / ((double) view.width * view.height))));
        int w = (int) Math.round(view.width * sharp), h = (int) Math.round(view.height * sharp);
        boolean clipped = GL11.glIsEnabled(GL11.GL_SCISSOR_TEST);
        if (clipped) GL11.glDisable(GL11.GL_SCISSOR_TEST);
        var pose = g.pose();
        boolean projected = false;
        pose.pushPose();
        try {
            if (model == null) model = new TextureTarget(w, h, true, Minecraft.ON_OSX);
            else if (model.width != w || model.height != h) model.resize(w, h, Minecraft.ON_OSX);
            model.setClearColor(0, 0, 0, 0);
            model.clear(Minecraft.ON_OSX);
            model.bindWrite(true);
            RenderSystem.backupProjectionMatrix();
            projected = true;
            // The GUI's view sits 11000 units back; that alone rounds away the gap between close layers.
            RenderSystem.getModelViewStack().pushMatrix().identity();
            RenderSystem.applyModelViewMatrix();
            RenderSystem.setProjectionMatrix(projection(view), VertexSorting.ORTHOGRAPHIC_Z);
            pose.setIdentity();
            pose.scale((float) CosmicCrater.SIZE, (float) CosmicCrater.SIZE, (float) CosmicCrater.SIZE);
            pose.mulPose(Axis.XP.rotationDegrees((float) -(11 + view.pitch)));
            boolean item = !reward.pokemon && !(WishClient27.companionMode() && RewardModelPreview.entity(reward.stack) != null);
            AstralLoom.tip(pose, view.tip, item ? 85 : 116);
            stand(g, reward, view.yaw);
            g.flush();
            return true;
        } finally {
            if (projected) {
                RenderSystem.getModelViewStack().popMatrix();
                RenderSystem.applyModelViewMatrix();
                RenderSystem.restoreProjectionMatrix();
            }
            pose.popPose();
            Minecraft.getInstance().getMainRenderTarget().bindWrite(true);
            if (clipped) GL11.glEnable(GL11.GL_SCISSOR_TEST);
        }
    }

    /** Takes GUI space around the reward's feet (x right, y down, z toward the viewer) to the crater's clip space. */
    private static Matrix4f projection(CosmicCrater.View v) {
        float sin = (float) Math.sin(v.elevation()), cos = (float) Math.cos(v.elevation()), focus = (float) CosmicCrater.FOCUS;
        float a = (float) (v.scaleX() * CosmicCrater.DISTANCE * v.zoom), b = (float) (v.scaleY() * CosmicCrater.DISTANCE * v.zoom);
        float near = (float) CosmicCrater.DISTANCE + focus * sin, per = -1 / UNIT, range = (float) CosmicCrater.RANGE;
        Matrix4f m = new Matrix4f(
                a / UNIT, 0, 0, 0,
                0, -b / UNIT, 0, 0,
                0, -.052f * per, range * per, per,
                0, -focus * cos * b - .052f * near, range * near - (float) CosmicCrater.OFFSET, near);
        return m;
    }

    /** How high floating Pokemon hang, with a slow drift that stops when the player has turned motion effects off. */
    static double hover(double height) { return calm() ? height : height + height * .12 * Math.sin(System.nanoTime() / 1e9 % 10_000 * 1.6); }

    private static void stand(GuiGraphics g, AstralLoom.Reward r, double yaw) {
        var pose = g.pose();
        float maxW = 279, maxH = 232, itemSize = 170;
        if (r.pokemon) {
            pose.mulPose(Axis.YP.rotationDegrees((float) yaw));
            if (FittedPokemonPreview.drawGrounded(g, r.parsed, (int) (maxW / .84f + 8), (int) (maxH / .84f + 8), r.description.hashCode(), 0, 0, 1, hover(38))) return;
        }
        if (r.stack == null || r.stack.isEmpty()) return;
        pose.mulPose(Axis.YP.rotationDegrees((float) (yaw - 11.2)));
        boolean companion = WishClient27.companionMode() && RewardModelPreview.entity(r.stack) != null;
        if (!companion) {
            pose.translate(0, lowest(r.stack) * itemSize, 0);
            float tilt = tilt(r.stack);
            if (tilt != 0) {
                pose.translate(0, -itemSize / 2, 0);
                pose.mulPose(Axis.XP.rotationDegrees(tilt));
                pose.translate(0, itemSize / 2, 0);
            }
        }
        RewardModelPreview.drawGrounded(g, r.stack, maxW, maxH, itemSize);
    }

    // ------------------------------------------------------------------ where an item's model touches the ground

    private static final Map<Integer, Float> LOWEST = new HashMap<>();

    /** Blocks lean toward the viewer in an inventory slot; that lean is undone here so they sit flat on the stone. */
    static float tilt(ItemStack stack) {
        var client = Minecraft.getInstance();
        var baked = client.getItemRenderer().getModel(stack, client.level, client.player, 0);
        if (!baked.isGui3d()) return 0;
        var turn = baked.getTransforms().gui.rotation;
        return turn.z() == 0 && turn.x() > 0 && turn.x() <= 45 ? turn.x() : 0;
    }

    /** How far above its 16 x 16 slot's floor an item's model begins, in slot heights. */
    static float lowest(ItemStack stack) {
        return LOWEST.computeIfAbsent(ItemStack.hashItemAndComponents(stack), key -> {
            if (LOWEST.size() > 400) return 0f;
            try {
                var client = Minecraft.getInstance();
                var baked = client.getItemRenderer().getModel(stack, client.level, client.player, 0);
                // A flat item's front is one clear-cornered square, so only the edges cut around its picture count.
                Ground ground = new Ground(!baked.isGui3d() && !baked.isCustomRenderer());
                PoseStack slot = new PoseStack();
                slot.mulPose(Axis.XP.rotationDegrees(-tilt(stack)));
                client.getItemRenderer().render(stack, ItemDisplayContext.GUI, false, slot, type -> new Feet(ground),
                        LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, baked);
                float y = ground.edge < 10 ? ground.edge : ground.any;
                return y < 10 ? Math.max(-.5f, Math.min(.5f, y + .5f)) : 0f;
            } catch (RuntimeException | LinkageError unusual) {
                return 0f;
            }
        });
    }

    private static final class Ground {
        final boolean flat;
        float edge = 100, any = 100;
        Ground(boolean flat) { this.flat = flat; }
    }

    /** Draws nothing; only notes the lowest point of what it is given. */
    private static final class Feet implements VertexConsumer {
        private final Ground ground;
        private float y;
        Feet(Ground ground) { this.ground = ground; }

        @Override public VertexConsumer addVertex(float x, float y, float z) { this.y = y; ground.any = Math.min(ground.any, y); return this; }
        @Override public VertexConsumer setColor(int r, int g, int b, int a) { return this; }
        @Override public VertexConsumer setUv(float u, float v) { return this; }
        @Override public VertexConsumer setUv1(int u, int v) { return this; }
        @Override public VertexConsumer setUv2(int u, int v) { return this; }
        @Override public VertexConsumer setNormal(float x, float y, float z) {
            if (!ground.flat || Math.abs(z) < .5f) ground.edge = Math.min(ground.edge, this.y);
            return this;
        }
    }
}
