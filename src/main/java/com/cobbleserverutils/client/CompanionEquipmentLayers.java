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

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static void install(GeoEntityRenderer renderer) {
        if (!CONFIGURED.add(renderer)) return;
        // The release renderers use humanoid bones but ship no armor or held-item layers.
        if (renderer.getRenderLayers().stream().noneMatch(ItemArmorGeoLayer.class::isInstance)) {
            renderer.addRenderLayer(new Armor(renderer, false));
            renderer.addRenderLayer(new Armor(renderer, true));
        }
        if (renderer.getRenderLayers().stream().noneMatch(BlockAndItemGeoLayer.class::isInstance)) {
            renderer.addRenderLayer(new Held(renderer));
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

    private static final class Held<T extends LivingEntity & GeoAnimatable> extends BlockAndItemGeoLayer<T> {
        Held(GeoEntityRenderer<T> renderer) { super(renderer); }

        @Override protected ItemStack getStackForBone(GeoBone bone, T entity) {
            if (!PREVIEWS.contains(entity)) return null;
            return switch (bone.getName()) {
                case "right_arm" -> entity.getMainHandItem();
                case "left_arm" -> entity.getOffhandItem();
                default -> null;
            };
        }

        @Override protected ItemDisplayContext getTransformTypeForStack(GeoBone bone, ItemStack stack, T entity) {
            return bone.getName().equals("left_arm") ? ItemDisplayContext.THIRD_PERSON_LEFT_HAND : ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
        }

        @Override protected void renderStackForBone(PoseStack pose, GeoBone bone, ItemStack stack, T entity,
                MultiBufferSource buffers, float tick, int light, int overlay) {
            pose.pushPose();
            try {
                pose.translate(0, -.46, 0);
                pose.mulPose(Axis.XP.rotationDegrees(-90));
                super.renderStackForBone(pose, bone, stack, entity, buffers, tick, light, overlay);
            } finally {
                pose.popPose();
            }
        }
    }
}
