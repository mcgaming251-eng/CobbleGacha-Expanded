package com.cobbleserverutils.client;

import com.cobbleserverutils.compat.ModelHull;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.mojang.math.Axis;
import java.nio.FloatBuffer;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Matrix4f;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL21;

/**
 * How much room a companion really takes up with everything it wears. Armourer's Workshop draws its skins straight from
 * video memory, so vertices cannot be counted; instead the companion is drawn small from the front and the back and the
 * depth of the picture is read. That happens a few times per companion, because skins load a moment after the model.
 */
final class ModelBounds {
    private static final int SIZE = 256;
    /** When to look again, in milliseconds after the first look. */
    private static final int[] LOOKS = {0, 400, 1200, 2500, 5000, 10_000, 20_000, 40_000};
    private static final Map<LivingEntity, Shape> SHAPES = new WeakHashMap<>();
    private static RenderTarget target;
    private static FloatBuffer depth;
    private static long last;
    private static boolean failed;

    private static final class Shape {
        ModelHull hull = new ModelHull(), before;
        int looks;
        long since, changed;
    }

    private ModelBounds() {}

    /** Left, top, right and bottom in blocks from the companion's feet, y downward, after turning and tipping it. */
    static double[] view(GuiGraphics g, LivingEntity entity, double yaw, double pitch) {
        measure(g, entity);
        return known(entity, yaw, pitch);
    }

    /** Looks at the companion when it is time to. Draws to the window's own picture afterwards, so never call it while drawing elsewhere. */
    static void measure(GuiGraphics g, LivingEntity entity) {
        var shape = SHAPES.computeIfAbsent(entity, created -> new Shape());
        long now = net.minecraft.Util.getMillis();
        // One companion per frame, so a page full of them does not stutter.
        if (!failed && shape.looks < LOOKS.length && now - last >= 12 && (shape.looks == 0 || now - shape.since >= LOOKS[shape.looks])) {
            last = now;
            if (shape.looks++ == 0) shape.since = now;
            look(g, entity, shape, now);
        }
    }

    /** The same as view from what has been measured so far, without looking again. */
    static double[] known(LivingEntity entity, double yaw, double pitch) {
        var shape = SHAPES.computeIfAbsent(entity, created -> new Shape());
        long now = net.minecraft.Util.getMillis();
        if (shape.hull.empty()) return box(entity).view(yaw, pitch);
        double[] view = shape.hull.view(yaw, pitch);
        double share = Math.min(1, (now - shape.changed) / 300.0);
        if (shape.before == null || share >= 1) return view;
        // A skin that has just loaded eases the model to its new size.
        double[] old = shape.before.view(yaw, pitch);
        share = share * share * (3 - 2 * share);
        for (int i = 0; i < 4; i++) view[i] = old[i] + (view[i] - old[i]) * share;
        return view;
    }

    /** The entity's own box, until it has been looked at. */
    private static ModelHull box(LivingEntity entity) {
        var box = new ModelHull();
        double half = Math.max(.25, entity.getBbWidth() / 2), tall = Math.max(.5, entity.getBbHeight());
        for (int i = 0; i < 8; i++) box.add((i & 1) == 0 ? -half : half, (i & 2) == 0 ? 0 : -tall, (i & 4) == 0 ? -half : half);
        return box;
    }

    private static void look(GuiGraphics g, LivingEntity entity, Shape shape, long now) {
        var client = Minecraft.getInstance();
        var dispatcher = client.getEntityRenderDispatcher();
        float tall = Math.max(.5f, entity.getBbHeight()), span = Math.max(tall, entity.getBbWidth()) * 6;
        var found = shape.hull.copy();
        g.flush();
        boolean clipped = GL11.glIsEnabled(GL11.GL_SCISSOR_TEST), projected = false;
        if (clipped) GL11.glDisable(GL11.GL_SCISSOR_TEST);
        var pose = g.pose();
        pose.pushPose();
        try {
            if (target == null) {
                target = new TextureTarget(SIZE, SIZE, true, Minecraft.ON_OSX);
                depth = BufferUtils.createFloatBuffer(SIZE * SIZE);
            }
            RenderSystem.backupProjectionMatrix();
            RenderSystem.getModelViewStack().pushMatrix().identity();
            projected = true;
            RenderSystem.applyModelViewMatrix();
            float half = span / 2;
            RenderSystem.setProjectionMatrix(new Matrix4f().setOrtho(-half, half, half, -half, -half, half), VertexSorting.ORTHOGRAPHIC_Z);
            dispatcher.setRenderShadow(false);
            for (int side = 0; side < 2; side++) {
                RenderSystem.depthMask(true);
                target.setClearColor(0, 0, 0, 0);
                target.clear(Minecraft.ON_OSX);
                target.bindWrite(true);
                pose.pushPose();
                try {
                    pose.setIdentity();
                    pose.translate(0, tall / 2, 0);
                    pose.scale(1, 1, -1);
                    pose.mulPose(Axis.YP.rotationDegrees(side * 180));
                    pose.mulPose(Axis.ZP.rotationDegrees(180));
                    dispatcher.render(entity, 0, 0, 0, 0, 1, pose, g.bufferSource(), LightTexture.FULL_BRIGHT);
                    g.flush();
                } finally {
                    pose.popPose();
                }
                read(found, span, tall, side == 0 ? 1 : -1);
            }
            if (!found.empty()) {
                shape.before = shape.hull.empty() ? null : shape.hull;
                shape.hull = found;
                shape.changed = now;
            }
        } catch (RuntimeException | LinkageError failure) {
            failed = true;
            System.err.println("[CobbleGacha] Could not measure companion models, using their plain size: " + failure);
        } finally {
            dispatcher.setRenderShadow(true);
            if (projected) {
                RenderSystem.getModelViewStack().popMatrix();
                RenderSystem.applyModelViewMatrix();
                RenderSystem.restoreProjectionMatrix();
            }
            pose.popPose();
            client.getMainRenderTarget().bindWrite(true);
            if (clipped) GL11.glEnable(GL11.GL_SCISSOR_TEST);
        }
    }

    /** Adds the outermost pixels of every row and column, and the nearest one of each row, as points in space. */
    private static void read(ModelHull hull, float span, float tall, int facing) {
        GL15.glBindBuffer(GL21.GL_PIXEL_PACK_BUFFER, 0);
        GL11.glPixelStorei(GL11.GL_PACK_ROW_LENGTH, 0);
        GL11.glPixelStorei(GL11.GL_PACK_SKIP_ROWS, 0);
        GL11.glPixelStorei(GL11.GL_PACK_SKIP_PIXELS, 0);
        GL11.glPixelStorei(GL11.GL_PACK_ALIGNMENT, 4);
        depth.clear();
        GL11.glReadPixels(0, 0, SIZE, SIZE, GL11.GL_DEPTH_COMPONENT, GL11.GL_FLOAT, depth);
        int[] low = new int[SIZE], high = new int[SIZE];
        java.util.Arrays.fill(low, -1);
        for (int row = 0; row < SIZE; row++) {
            int first = -1, end = -1, near = -1;
            for (int column = 0; column < SIZE; column++) {
                float at = depth.get(row * SIZE + column);
                if (at >= 1) continue;
                if (first < 0) first = column;
                end = column;
                if (near < 0 || at < depth.get(row * SIZE + near)) near = column;
                if (low[column] < 0) low[column] = row;
                high[column] = row;
            }
            if (first < 0) continue;
            add(hull, first, row, span, tall, facing);
            add(hull, end, row, span, tall, facing);
            add(hull, near, row, span, tall, facing);
        }
        for (int column = 0; column < SIZE; column++) {
            if (low[column] < 0) continue;
            add(hull, column, low[column], span, tall, facing);
            add(hull, column, high[column], span, tall, facing);
        }
    }

    private static void add(ModelHull hull, int column, int row, float span, float tall, int facing) {
        double x = ((column + .5) / SIZE - .5) * span, y = (.5 - (row + .5) / SIZE) * span - tall / 2;
        // Nearest is half the span toward the viewer; the companion's pose counts depth away from the viewer.
        double z = (depth.get(row * SIZE + column) - .5) * span;
        hull.add(x * facing, y, z * facing);
    }
}
