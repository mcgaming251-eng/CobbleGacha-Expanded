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
        draw(graphics, stack, x, y, width, height, rotation, 1, 0);
    }

    /** Same as draw, with a zoom factor and a vertical pan in screen pixels for editor previews. */
    public static void draw(GuiGraphics graphics, ItemStack stack, int x, int y, int width, int height, Float rotation, float zoom, float pan) {
        if (WishClient27.companionMode() && companion(graphics, stack, x, y, width, height, rotation, zoom, pan)) return;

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

    /**
     * Draws a reward standing at the current pose origin, feet on y = 0, for the Astral Loom deck: a companion fitted
     * inside width x height, or an item of the given size. No clipping; the caller clips. Returns false if nothing drew.
     */
    public static boolean drawGrounded(GuiGraphics graphics, ItemStack stack, float width, float height, float itemSize) {
        if (WishClient27.companionMode()) {
            var entity = entity(stack);
            if (entity != null) {
                var client = Minecraft.getInstance();
                var dispatcher = client.getEntityRenderDispatcher();
                var renderer = dispatcher.getRenderer(entity);
                if (renderer != null) {
                    if (CompanionRewards.kind(stack) == CompanionRewards.Kind.TOKEN
                            && (CompanionRewards.SLOTS.stream().anyMatch(slot -> !entity.getItemBySlot(slot).isEmpty())
                                || !CompanionRewards.previewSkins(entity).isEmpty())) {
                        try {
                            CompanionEquipmentLayers.prepare(renderer, entity);
                        } catch (LinkageError incompatibleGeckoLib) {
                            // The provider model remains available.
                        }
                    }
                    float modelHeight = Math.max(.5f, entity.getBbHeight());
                    float scale = Math.min(height / modelHeight, width / Math.max(modelHeight * .72f, entity.getBbWidth()));
                    entity.yBodyRot = entity.yBodyRotO = 180;
                    entity.yHeadRot = entity.yHeadRotO = 180;
                    entity.setYRot(180);
                    entity.yRotO = 180;
                    entity.tickCount = (int) (net.minecraft.Util.getMillis() / 50 % 100_000);
                    graphics.flush();
                    var pose = graphics.pose();
                    pose.pushPose();
                    dispatcher.setRenderShadow(false);
                    try {
                        pose.scale(scale, scale, -scale);
                        pose.mulPose(Axis.ZP.rotationDegrees(180));
                        Lighting.setupForEntityInInventory();
                        dispatcher.render(entity, 0, 0, 0, 0, 1, pose, graphics.bufferSource(), LightTexture.FULL_BRIGHT);
                        graphics.flush();
                        return true;
                    } catch (RuntimeException | LinkageError failure) {
                        MODELS.put(new Model(CompanionRewards.entityId(stack), CompanionRewards.settings(stack)), Optional.empty());
                    } finally {
                        dispatcher.setRenderShadow(true);
                        Lighting.setupFor3DItems();
                        pose.popPose();
                    }
                }
            }
        }
        var pose = graphics.pose();
        pose.pushPose();
        try {
            // The GUI item renderer centres its model at (8, 8); stand the item's box on the origin.
            pose.translate(-itemSize / 2, -itemSize, 0);
            pose.scale(itemSize / 16, itemSize / 16, itemSize / 16);
            // renderItem pushes the model 150 units toward the camera; at this scale, and once the stage turns and
            // tilts it, that push throws the item far off its spot, so take it back out.
            pose.translate(0, 0, -150);
            graphics.renderItem(stack, 0, 0);
            graphics.flush();
        } finally {
            pose.popPose();
        }
        return true;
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

    private static boolean companion(GuiGraphics graphics, ItemStack stack, int x, int y, int width, int height, Float rotation,
            float zoom, float pan) {
        var entity = entity(stack);
        if (entity == null) return false;

        var client = Minecraft.getInstance();
        var dispatcher = client.getEntityRenderDispatcher();
        var renderer = dispatcher.getRenderer(entity);
        if (renderer == null) return false;
        if (CompanionRewards.kind(stack) == CompanionRewards.Kind.TOKEN
                && (CompanionRewards.SLOTS.stream().anyMatch(slot -> !entity.getItemBySlot(slot).isEmpty())
                    || !CompanionRewards.previewSkins(entity).isEmpty())) {
            try {
                CompanionEquipmentLayers.prepare(renderer, entity);
            } catch (LinkageError incompatibleGeckoLib) {
                // The provider model remains available if its GeckoLib has a different layer API.
            }
        }
        float modelHeight = Math.max(.5f, entity.getBbHeight());
        float scale = Math.min(height * .77f / modelHeight, width * .68f / Math.max(modelHeight * .72f, entity.getBbWidth())) * zoom;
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
            pose.translate(x + width / 2f, y + height / 2f + modelHeight * scale / 2 + pan, 80);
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

