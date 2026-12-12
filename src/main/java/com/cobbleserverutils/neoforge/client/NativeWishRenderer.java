package com.cobbleserverutils.neoforge.client;

import com.cobbleserverutils.neoforge.NativeItems;
import com.cobbleserverutils.client.UiStyle36;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.*;
import org.joml.Quaternionf;

/** Native BEWLR; typed Mojang APIs replace all Fabric renderer proxies/reflection. */
public final class NativeWishRenderer extends BlockEntityWithoutLevelRenderer {
    private static final long START = System.nanoTime();
    private static final ResourceLocation ATLAS = ResourceLocation.withDefaultNamespace("textures/atlas/blocks.png");
    private final ModelResourceLocation[] ids = WishMotion.PARTS.stream()
        .map(name -> ModelResourceLocation.standalone(NativeItems.id("item/wish_motion/" + name))).toArray(ModelResourceLocation[]::new);
    private final Map<BakedModel,float[]> gradients = new WeakHashMap<>();
    private final RandomSource random = RandomSource.create(42);
    public NativeWishRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }
    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext mode, PoseStack poses, MultiBufferSource buffers, int light, int overlay) {
        var minecraft = Minecraft.getInstance();
        var manager = minecraft.getModelManager();
        var fx = UiStyle36.wishFx();
        boolean animate = fx == UiStyle36.WishFx.FULL;
        double seconds = animate ? (System.nanoTime() - START) * 1e-9 : 2;
        ItemStack visible = stack;
        if (stack.hasFoil()) {
            visible = stack.copy();
            visible.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, false);
        }
        if (fx == UiStyle36.WishFx.FLAT) {
            var kind = NativeItems.kind(stack);
            int index = ids.length - 4 + (kind == null ? 0 : kind.ordinal());
            poses.pushPose();
            try {
                poses.translate(.5, .5, .5);
                minecraft.getItemRenderer().render(visible, ItemDisplayContext.NONE, false, poses, buffers, light, overlay, manager.getModel(ids[index]));
            } finally { poses.popPose(); }
            return;
        }
        poses.pushPose();
        try {
            poses.translate(.5, .5 + .024 * Math.sin(seconds * 1.8), .5);
            for (int i = 1; i <= (animate ? 6 : 3); i++) {
                poses.pushPose();
                try {
                    transform(poses, WishMotion.pose(i, seconds));
                    int index = i <= 3 ? i : 4 + (i - 4) * 8 + Math.floorMod((int)Math.floor(seconds * 11) + (i - 4) * 3, 8);
                    minecraft.getItemRenderer().render(visible, ItemDisplayContext.NONE, false, poses, buffers, light, overlay, manager.getModel(ids[index]));
                } finally { poses.popPose(); }
            }
            long cycle = (long)Math.floor(seconds / 3.6);
            double local = seconds - cycle * 3.6;
            float fade = (float)Math.max(0, Math.min(1, Math.min(local / .5, (3.6 - local) / .5)));
            poses.pushPose();
            try {
                poses.mulPose(new Quaternionf().rotationY((float)(.13 * Math.sin(seconds * .8))));
                float pulse = (float)(.88 + .10 * Math.sin(local * Math.PI));
                poses.scale(pulse, pulse, pulse);
                poses.translate(-.5, -.5, -.5);
                if (animate && fade > .0011f) rainbow(manager.getModel(ids[28 + Math.floorMod((int)cycle, 6)]), poses, buffers, seconds, fade * .96f, overlay);
            } finally { poses.popPose(); }
            poses.pushPose();
            try {
                transform(poses, WishMotion.pose(0, seconds));
                poses.translate(-.5, -.5, -.5);
                var kind = NativeItems.kind(stack);
                int tint = kind == null ? 0xffffff : kind.color;
                alpha(manager.getModel(ids[0]), poses, buffers, ((tint >> 16) & 255) / 255f, ((tint >> 8) & 255) / 255f,
                    (tint & 255) / 255f, .23f, light, overlay);
            } finally { poses.popPose(); }
        } finally { poses.popPose(); }
    }
    private static void transform(PoseStack poses, float[] p) {
        poses.mulPose(new Quaternionf().rotationXYZ(p[0], p[1], p[2]));
        poses.scale(p[3], p[3], p[3]);
    }
    private List<BakedQuad> quads(BakedModel model) {
        random.setSeed(42);
        return model.getQuads(null, null, random);
    }
    private void alpha(BakedModel model, PoseStack poses, MultiBufferSource buffers, float r, float g, float b, float opacity, int light, int overlay) {
        var consumer = buffers.getBuffer(RenderType.entityTranslucentCull(ATLAS));
        for (var quad : quads(model)) consumer.putBulkData(poses.last(), quad, r, g, b, opacity, light, overlay);
    }
    private void rainbow(BakedModel model, PoseStack poses, MultiBufferSource buffers, double seconds, float opacity, int overlay) {
        if (opacity <= .001f) return;
        var consumer = buffers.getBuffer(RenderType.entityTranslucentEmissive(ATLAS));
        var quads = quads(model);
        float[] basis = gradients.computeIfAbsent(model, key -> gradient(quads));
        double phase = seconds * .075 * 2 * Math.PI;
        double cos = Math.cos(phase), sin = Math.sin(phase);
        for (int i = 0; i < quads.size(); i++) {
            double x = basis[i * 2], y = basis[i * 2 + 1];
            double c = x * cos - y * sin, h = y * cos + x * sin;
            consumer.putBulkData(poses.last(), quads.get(i), (float)(.80 + .20 * c),
                (float)(.80 - .10 * c + .17320508075688773 * h),
                (float)(.80 - .10 * c - .17320508075688773 * h), opacity, 15728880, overlay);
        }
    }

    private static float[] gradient(List<BakedQuad> quads) {
        float[] basis = new float[quads.size() * 2];
        for (int i = 0; i < quads.size(); i++) {
            int[] data = quads.get(i).getVertices();
            int stride = data.length / 4;
            double height = 0;
            for (int v = 0; v < 4; v++) height += Float.intBitsToFloat(data[v * stride + 1]);
            double phase = (height / 4 - .5) * 16 / 4.7 * .85 * 2 * Math.PI;
            basis[i * 2] = (float)Math.cos(phase);
            basis[i * 2 + 1] = (float)Math.sin(phase);
        }
        return basis;
    }
}
