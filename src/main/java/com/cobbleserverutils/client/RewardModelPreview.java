package com.cobbleserverutils.client;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.math.Axis;
import com.cobbleserverutils.mode.CompanionRewards;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** Uses the installed provider's client renderer and keeps preview entities outside the world. */
public final class RewardModelPreview {
    private record Model(ResourceLocation id, CompoundTag settings) {}
    private static ClientLevel level;
    private static final Map<Model, Optional<LivingEntity>> MODELS =
            new LinkedHashMap<>(32, .75f, true);

    private RewardModelPreview() {}

    public static void draw(GuiGraphics graphics, ItemStack stack, int x, int y, int width, int height, Float rotation) {
        if (WishClient27.companionMode() && companion(graphics, stack, x, y, width, height, rotation)) return;

        float size = Math.min(width, height) * .64f;
        var pose = graphics.pose();
        pose.pushPose();
        try {
            pose.translate(x + (width - size) / 2, y + (height - size) / 2, 0);
            pose.scale(size / 16, size / 16, 1);
            if (rotation != null) {
                // The GUI item renderer centers its model at (8, 8) on depth 150.
                pose.translate(8, 8, 150);
                pose.mulPose(Axis.YP.rotationDegrees(rotation));
                pose.translate(-8, -8, -150);
            }
            graphics.renderItem(stack, 0, 0);
            graphics.flush();
        } finally {
            pose.popPose();
        }
    }

    private static Optional<LivingEntity> createModel(Model model) {
        try {
            return BuiltInRegistries.ENTITY_TYPE.getOptional(model.id)
                    .map(type -> type.create(level))
                    .filter(LivingEntity.class::isInstance)
                    .map(LivingEntity.class::cast)
                    .map(entity -> {
                        CompanionRewards.apply(entity, model.settings);
                        return entity;
                    });
        } catch (RuntimeException | LinkageError failure) {
            return Optional.empty();
        }
    }

    public static LivingEntity entity(ItemStack stack) {
        var client = Minecraft.getInstance();
        if (client.level != level) {
            MODELS.clear();
            level = client.level;
        }
        ResourceLocation id = CompanionRewards.entityId(stack);
        if (id == null || level == null) return null;

        var model = new Model(id, CompanionRewards.settings(stack));
        LivingEntity entity = MODELS.computeIfAbsent(model, RewardModelPreview::createModel).orElse(null);
        if (MODELS.size() > 32) MODELS.remove(MODELS.keySet().iterator().next());
        return entity;
    }

    private static boolean companion(GuiGraphics graphics, ItemStack stack, int x, int y, int width, int height, Float rotation) {
        var entity = entity(stack);
        if (entity == null) return false;

        var client = Minecraft.getInstance();
        var dispatcher = client.getEntityRenderDispatcher();
        var renderer = dispatcher.getRenderer(entity);
        if (renderer == null) return false;
        if (CompanionRewards.kind(stack) == CompanionRewards.Kind.TOKEN
                && CompanionRewards.SLOTS.stream().anyMatch(slot -> !entity.getItemBySlot(slot).isEmpty())) {
            try {
                CompanionEquipmentLayers.prepare(renderer, entity);
            } catch (LinkageError incompatibleGeckoLib) {
                // The provider model remains available if its GeckoLib has a different layer API.
            }
        }
        float modelHeight = Math.max(.5f, entity.getBbHeight());
        float scale = Math.min(height * .77f / modelHeight, width * .68f / Math.max(modelHeight * .72f, entity.getBbWidth()));
        float yaw = 180f + (rotation != null ? rotation : (float) Math.sin(CelestialSkin31.clock() * .85) * 14f);
        entity.yBodyRot = entity.yBodyRotO = yaw;
        entity.yHeadRot = entity.yHeadRotO = yaw;
        entity.setYRot(yaw);
        entity.yRotO = yaw;
        entity.tickCount = (int) (net.minecraft.Util.getMillis() / 50 % 100_000);

        graphics.flush();
        BackgroundClip43.begin(graphics, x, y, width, height);
        var pose = graphics.pose();
        pose.pushPose();
        dispatcher.setRenderShadow(false);
        try {
            pose.translate(x + width / 2f, y + height / 2f + modelHeight * scale / 2, 80);
            pose.scale(scale, scale, -scale);
            pose.mulPose(Axis.ZP.rotationDegrees(180));
            Lighting.setupForEntityInInventory();
            dispatcher.render(entity, 0, 0, 0, 0, 1, pose, graphics.bufferSource(), LightTexture.FULL_BRIGHT);
            graphics.flush();
            return true;
        } catch (RuntimeException | LinkageError failure) {
            MODELS.put(new Model(CompanionRewards.entityId(stack), CompanionRewards.settings(stack)), Optional.empty());
            return false;
        } finally {
            dispatcher.setRenderShadow(true);
            Lighting.setupFor3DItems();
            pose.popPose();
            graphics.disableScissor();
        }
    }
}

