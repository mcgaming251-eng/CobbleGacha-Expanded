package com.cobbleserverutils.client;

import com.cobbleserverutils.compat.ArmourersSkins;
import com.cobbleserverutils.mode.CompanionRewards;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import moe.plushie.armourers_workshop.api.armature.IJointTransform;
import moe.plushie.armourers_workshop.compat.client.renderer.graphics.AbstractGraphicsRenderer;
import moe.plushie.armourers_workshop.core.client.bake.BakedArmature;
import moe.plushie.armourers_workshop.core.client.bake.SkinBakery;
import moe.plushie.armourers_workshop.core.client.other.SkinRenderContext;
import moe.plushie.armourers_workshop.core.client.skinrender.SkinRenderer;
import moe.plushie.armourers_workshop.core.data.ticket.Ticket;
import moe.plushie.armourers_workshop.core.skin.SkinDescriptor;
import moe.plushie.armourers_workshop.core.skin.SkinType;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;
import software.bernie.geckolib.util.RenderUtil;

/**
 * Draws Armourer's Workshop skins on a GeckoLib humanoid. AW only knows vanilla-style models, so each
 * waifu bone draws the AW joints that belong to it, in the vanilla model orientation AW expects.
 */
final class ArmourersSkinLayer<T extends LivingEntity & GeoAnimatable> extends GeoRenderLayer<T> {
    /** Which AW joints follow which waifu bone. Names match AW's humanoid armature. */
    private static final Map<String, Set<String>> JOINTS = Map.of(
        "head", Set.of("Head", "Hat"),
        "body", Set.of("Chest", "Torso", "Skirt", "Wing_L", "Wing_R", "Phalanx_L", "Phalanx_R", "Backpack", "Float", "Static"),
        "left_arm", Set.of("Arm_L", "Hand_L"),
        "right_arm", Set.of("Arm_R", "Hand_R"),
        "left_leg", Set.of("Thigh_L", "Leg_L", "Foot_L"),
        "right_leg", Set.of("Thigh_R", "Leg_R", "Foot_R"));
    /** Offsets AW's own humanoid transformer adds on top of the vanilla part, in pixels. */
    private static final Map<String, float[]> OFFSETS = Map.of(
        "Torso", new float[] {0, 6, 0}, "Hand_L", new float[] {0, 4, 0}, "Hand_R", new float[] {0, 4, 0},
        "Leg_L", new float[] {0, 6, 0}, "Leg_R", new float[] {0, 6, 0},
        "Phalanx_L", new float[] {0, 0, 2}, "Phalanx_R", new float[] {0, 0, 2}, "Backpack", new float[] {0, 0, 2});
    /** One private armature per skin type and bone, so AW's shared armatures are never changed. */
    private static final Map<String, BakedArmature> ARMATURES = new HashMap<>();
    private static boolean failed;

    /** False when the renderer draws held items itself: AW then skins those items, so only empty hands are filled here. */
    private final boolean drawOverHeld;

    ArmourersSkinLayer(GeoRenderer<T> renderer, boolean drawOverHeld) {
        super(renderer);
        this.drawOverHeld = drawOverHeld;
    }

    private record Key(String id) implements Ticket<String> {
        @Override public String get() { return id; }
        @Override public float priority() { return 0; }
        @Override public boolean invalid() { return false; }
    }

    static List<CompanionRewards.AwSkin> skins(LivingEntity entity) {
        var preview = CompanionRewards.previewSkins(entity);
        return preview.isEmpty() ? ArmourersSkins.worn(entity) : preview;
    }

    @Override public void renderForBone(PoseStack pose, T entity, GeoBone bone, RenderType type, MultiBufferSource buffers,
            VertexConsumer buffer, float partialTick, int light, int overlay) {
        if (failed) return;
        var joints = JOINTS.get(bone.getName());
        if (joints == null) return;
        try {
            var skins = skins(entity);
            for (var skin : skins) {
                if (CompanionRewards.isHeldSkinType(skin.slot()) || skin.slot().equals(CompanionRewards.OFF_HAND_SKIN)) continue;
                draw(pose, bone, skin.stack(), joints, buffers, partialTick, light, overlay);
            }
            // AW shows weapon skins only over a held item, and these waifu renderers draw no held items,
            // so the hands hold the skins themselves.
            boolean left = bone.getName().equals("left_arm");
            if (left || bone.getName().equals("right_arm")) {
                var held = left ? entity.getOffhandItem() : entity.getMainHandItem();
                var skin = CompanionRewards.handSkin(skins, left);
                if (!skin.isEmpty() && (drawOverHeld || held.isEmpty())) hold(pose, entity, bone, skin, left, buffers, partialTick, light, overlay);
            }
        } catch (LinkageError | RuntimeException error) {
            // A different AW version changed its internals: stop drawing skins instead of crashing the game.
            failed = true;
            org.slf4j.LoggerFactory.getLogger("CobbleGacha").warn("[CobbleGacha] Armourer's Workshop skins disabled on waifus: {}", error.toString());
        }
    }

    /**
     * Draws a weapon skin in the hand. AW only renders a held weapon skin over a real item through its wardrobe,
     * so this reproduces that path: vanilla's hand offset, the handheld third-person transform, then AW's pixel scale.
     */
    private static void hold(PoseStack pose, LivingEntity entity, GeoBone bone, ItemStack stack, boolean left,
            MultiBufferSource buffers, float partialTick, int light, int overlay) {
        var descriptor = SkinDescriptor.of(stack);
        if (descriptor.isEmpty()) return;
        var baked = SkinBakery.getInstance().loadSkin(new Key(descriptor.identifier()));
        if (baked == null) return;
        var armature = BakedArmature.defaultBy(baked.type());
        if (armature == null) return;
        pose.pushPose();
        try {
            CompanionEquipmentLayers.toHand(pose, bone, left);
            // AW's EmbeddedItemStackRenderer scale for item skins; AW then applies the grip for this weapon type.
            pose.scale(-1 / 16f, -1 / 16f, 1 / 16f);
            var graphics = AbstractGraphicsRenderer.wrap(pose, buffers);
            var context = SkinRenderContext.newInstance(graphics);
            context.setLightmap(light);
            context.setOverlay(overlay);
            context.setPartialTick(partialTick);
            var source = moe.plushie.armourers_workshop.core.client.other.SkinItemSource.create(stack);
            source.setDisplayContext(left ? moe.plushie.armourers_workshop.core.utils.OpenItemDisplayContext.THIRD_PERSON_LEFT_HAND
                    : moe.plushie.armourers_workshop.core.utils.OpenItemDisplayContext.THIRD_PERSON_RIGHT_HAND);
            source.setItemModelResolver((model, item, seed, display) -> model);
            context.setItemSource(source);
            // The weapon's own grip: the vanilla item model for its type, or the transform the skin's author set.
            baked.itemTransform().apply(null, baked, armature, context);
            SkinRenderer.render(baked, descriptor.paintScheme(), armature, context);
            graphics.flush();
        } finally {
            pose.popPose();
        }
    }

    private static void draw(PoseStack pose, GeoBone bone, ItemStack stack, Set<String> joints, MultiBufferSource buffers,
            float partialTick, int light, int overlay) {
        var descriptor = SkinDescriptor.of(stack);
        if (descriptor.isEmpty()) return;
        // Returns null until AW has fetched and baked the skin; it appears a moment later.
        var baked = SkinBakery.getInstance().loadSkin(new Key(descriptor.identifier()));
        if (baked == null) return;
        var armature = armature(baked.type(), bone.getName(), joints);
        if (armature == null) return;
        pose.pushPose();
        try {
            RenderUtil.translateToPivotPoint(pose, bone);
            // GeckoLib draws upright; vanilla models (and AW skins) are drawn flipped on X and Y.
            pose.mulPose(Axis.ZP.rotationDegrees(180));
            // AW skins are built in pixels: one model unit is 1/16 of a block, as in AW's own wardrobe layer.
            pose.scale(1 / 16f, 1 / 16f, 1 / 16f);
            var graphics = AbstractGraphicsRenderer.wrap(pose, buffers);
            var context = SkinRenderContext.newInstance(graphics);
            context.setLightmap(light);
            context.setOverlay(overlay);
            context.setPartialTick(partialTick);
            SkinRenderer.render(baked, descriptor.paintScheme(), armature, context);
            graphics.flush();
        } finally {
            pose.popPose();
        }
    }

    private static BakedArmature armature(SkinType type, String bone, Set<String> joints) {
        return ARMATURES.computeIfAbsent(type + "/" + bone, key -> {
            var template = BakedArmature.defaultBy(type);
            if (template == null) return null;
            var armature = new BakedArmature(template.armature());
            var transforms = armature.transforms().clone();
            for (var joint : template.armature().allJoints()) {
                if (joint.id() < 0 || joint.id() >= transforms.length) continue;
                var offset = OFFSETS.get(joint.name());
                transforms[joint.id()] = offset == null ? IJointTransform.NONE
                    : stack -> stack.translate(offset[0], offset[1], offset[2]);
            }
            armature.seTransforms(transforms);
            armature.setFilter(joint -> joints.contains(joint.name()));
            return armature;
        });
    }
}
