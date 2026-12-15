package com.cobbleserverutils.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.BlockAndItemGeoLayer;
import software.bernie.geckolib.renderer.layer.ItemArmorGeoLayer;

/** Adds equipment to Gacha Waifus' animated bones for CobbleGacha previews. */
public final class CompanionEquipmentLayers {
    private static final Set<LivingEntity> PREVIEWS = Collections.newSetFromMap(new WeakHashMap<>());
    private static final Set<GeoEntityRenderer<?>> CONFIGURED = Collections.newSetFromMap(new WeakHashMap<>());

    private CompanionEquipmentLayers() {}

    public static void prepare(Object renderer, LivingEntity preview) {
        if (!(renderer instanceof GeoEntityRenderer<?> geo) || !(preview instanceof GeoAnimatable)) return;
        PREVIEWS.add(preview);
        install(geo);
    }

    /** Adds the layers without turning on vanilla armor drawing: held items and AW wardrobe skins on world waifus. */
    public static void prepareSkins(Object renderer, LivingEntity entity) {
        if (renderer instanceof GeoEntityRenderer<?> geo && entity instanceof GeoAnimatable) install(geo);
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static void install(GeoEntityRenderer renderer) {
        if (!CONFIGURED.add(renderer)) return;
        // The release renderers use humanoid bones but ship no armor or held-item layers.
        if (renderer.getRenderLayers().stream().noneMatch(ItemArmorGeoLayer.class::isInstance)) {
            renderer.addRenderLayer(new Armor(renderer, false));
            renderer.addRenderLayer(new Armor(renderer, true));
        }
        boolean ownItems = renderer.getRenderLayers().stream().anyMatch(BlockAndItemGeoLayer.class::isInstance);
        if (!ownItems) renderer.addRenderLayer(new Held(renderer));
        if (com.cobbleserverutils.mode.CompanionRewards.armourersLoaded()) {
            try {
                renderer.addRenderLayer(new ArmourersSkinLayer(renderer, !ownItems));
            } catch (LinkageError incompatible) {
                // An Armourer's Workshop build with different internals keeps the waifu without skins.
            }
        }
    }

    private static final class Armor<T extends LivingEntity & GeoAnimatable> extends ItemArmorGeoLayer<T> {
        private final boolean boots;

        Armor(GeoEntityRenderer<T> renderer, boolean boots) {
            super(renderer);
            this.boots = boots;
        }

        @Override protected EquipmentSlot getEquipmentSlotForBone(GeoBone bone, ItemStack stack, T entity) {
            return switch (bone.getName()) {
                case "head" -> boots ? null : EquipmentSlot.HEAD;
                case "body", "left_arm", "right_arm" -> boots ? null : EquipmentSlot.CHEST;
                case "left_leg", "right_leg" -> boots ? EquipmentSlot.FEET : EquipmentSlot.LEGS;
                default -> null;
            };
        }

        @Override protected ItemStack getArmorItemForBone(GeoBone bone, T entity) {
            if (!PREVIEWS.contains(entity) || bone.getCubes().isEmpty()) return null;
            var slot = getEquipmentSlotForBone(bone, ItemStack.EMPTY, entity);
            if (slot == null) return null;
            var stack = entity.getItemBySlot(slot);
            return stack.isEmpty() ? null : stack;
        }

        @Override protected ModelPart getModelPartForBone(GeoBone bone, EquipmentSlot slot, ItemStack stack,
                T entity, HumanoidModel<?> model) {
            return switch (bone.getName()) {
                case "body" -> model.body;
                case "left_arm" -> model.leftArm;
                case "right_arm" -> model.rightArm;
                case "left_leg" -> model.leftLeg;
                case "right_leg" -> model.rightLeg;
                default -> model.head;
            };
        }
    }

    /**
     * Moves from a waifu arm bone to the hand, exactly like vanilla's ItemInHandLayer does for a player arm.
     * Waifu arm bones pivot at the shoulder and are as long as vanilla arms, so the same offsets fit.
     */
    static void toHand(PoseStack pose, GeoBone bone, boolean left) {
        software.bernie.geckolib.util.RenderUtil.translateToPivotPoint(pose, bone);
        // GeckoLib bones are upright; vanilla model parts are flipped on X and Y.
        pose.mulPose(Axis.ZP.rotationDegrees(180));
        pose.mulPose(Axis.XP.rotationDegrees(-90));
        pose.mulPose(Axis.YP.rotationDegrees(180));
        pose.translate((left ? -1 : 1) / 16f, .125f, -.625f);
    }

    /** Whether an Armourer's Workshop weapon skin is drawn in this hand instead of the real item. */
    private static boolean skinnedHand(LivingEntity entity, boolean left) {
        if (com.cobbleserverutils.mode.CompanionRewards.hidesHeldItem(entity, left)) return true;
        if (!com.cobbleserverutils.mode.CompanionRewards.armourersLoaded()) return false;
        try {
            var skins = ArmourersSkinLayer.skins(entity);
            return !com.cobbleserverutils.mode.CompanionRewards.handSkin(skins, left).isEmpty()
                    || left && !com.cobbleserverutils.mode.CompanionRewards.handSkin(skins, false).isEmpty();
        } catch (LinkageError | RuntimeException incompatible) {
            return false;
        }
    }

    /** Held items for previews and world waifus, placed like a player's. */
    private static final class Held<T extends LivingEntity & GeoAnimatable> extends software.bernie.geckolib.renderer.layer.GeoRenderLayer<T> {
        Held(GeoEntityRenderer<T> renderer) { super(renderer); }

        @Override public void renderForBone(PoseStack pose, T entity, GeoBone bone, net.minecraft.client.renderer.RenderType type,
                MultiBufferSource buffers, com.mojang.blaze3d.vertex.VertexConsumer buffer, float tick, int light, int overlay) {
            boolean left = bone.getName().equals("left_arm");
            if (!left && !bone.getName().equals("right_arm")) return;
            var stack = left ? entity.getOffhandItem() : entity.getMainHandItem();
            if (stack.isEmpty() || skinnedHand(entity, left)) return;
            pose.pushPose();
            try {
                toHand(pose, bone, left);
                net.minecraft.client.Minecraft.getInstance().getItemRenderer().renderStatic(entity, stack,
                        left ? ItemDisplayContext.THIRD_PERSON_LEFT_HAND : ItemDisplayContext.THIRD_PERSON_RIGHT_HAND,
                        left, pose, buffers, entity.level(), light, overlay, entity.getId());
            } finally {
                pose.popPose();
            }
        }
    }
}
