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
        draw(graphics, stack, x, y, width, height, rotation, 0, 1, 0, 0);
    }

    /**
     * Same as draw, also tipped up or down, zoomed and moved sideways and down in screen pixels. The front follows the
     * mouse: rotation turns it to the right and pitch downward, in degrees and without limit.
     */
    public static void draw(GuiGraphics graphics, ItemStack stack, int x, int y, int width, int height, Float rotation, float pitch,
            float zoom, float panX, float panY) {
        if (WishClient27.companionMode() && companion(graphics, stack, x, y, width, height, rotation, pitch, zoom, panX, panY)) return;

        float size = Math.min(width, height) * .64f;
        var pose = graphics.pose();
        pose.pushPose();
        try {
            pose.translate(x + (width - size) / 2, y + (height - size) / 2, rotation == null ? 0 : 150);
            // A turned item keeps its true depth, or its sides would be squashed, unshaded and drawn in the wrong order.
            pose.scale(size / 16, size / 16, rotation == null ? 1 : size / 16);
            if (rotation != null) {
                // The GUI item renderer centers its model at (8, 8) on depth 150.
                pose.translate(8, 8, 0);
                pose.mulPose(Axis.XP.rotationDegrees(-pitch));
                pose.mulPose(Axis.YP.rotationDegrees(rotation));
                pose.translate(-8, -8, -150);
            }
            graphics.renderItem(stack, 0, 0);
            graphics.flush();
        } finally {
            pose.popPose();
        }
    }

    /** Puts the layers for a token's equipment and skins on its renderer. */
    private static void dress(net.minecraft.client.renderer.entity.EntityRenderer<?> renderer, ItemStack stack, LivingEntity entity) {
        if (CompanionRewards.kind(stack) != CompanionRewards.Kind.TOKEN
                || CompanionRewards.SLOTS.stream().allMatch(slot -> entity.getItemBySlot(slot).isEmpty()) && CompanionRewards.previewSkins(entity).isEmpty()) return;
        try {
            CompanionEquipmentLayers.prepare(renderer, entity);
        } catch (LinkageError incompatibleGeckoLib) {
            // The provider model remains available if its GeckoLib has a different layer API.
        }
    }

    /** Measures a companion for drawGrounded. Call it before redirecting drawing into another picture. */
    static void measure(GuiGraphics graphics, ItemStack stack) {
        if (!WishClient27.companionMode() || stack == null || stack.isEmpty()) return;
        var entity = entity(stack);
        if (entity == null) return;
        var renderer = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(entity);
        if (renderer == null) return;
        dress(renderer, stack, entity);
        stand(entity);
        ModelBounds.measure(graphics, entity);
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
                    dress(renderer, stack, entity);
                    float modelHeight = Math.max(.5f, entity.getBbHeight());
                    float scale = Math.min(height / modelHeight, width / Math.max(modelHeight * .72f, entity.getBbWidth()));
                    // Armour, skins and weapons can reach far past the entity's own box. All of it has to fit from every side,
                    // with some room to spare so that ordinary hair and sleeves change nothing.
                    double[] front = ModelBounds.known(entity, 0, 0);
                    double around = .1, below = front[3] > .1 ? front[3] : 0;
                    for (int turn = 0; turn < 180; turn += 30) {
                        double[] side = ModelBounds.known(entity, turn, 0);
                        around = Math.max(around, Math.max(-side[0], side[2]));
                    }
                    scale = (float) Math.min(scale, Math.min(height * 1.15 / Math.max(.1, below - front[1]),
                            Math.min(width * .575 / Math.max(.1, Math.max(-front[0], front[2])), width * .7 / around)));
                    stand(entity);
                    graphics.flush();
                    var pose = graphics.pose();
                    pose.pushPose();
                    dispatcher.setRenderShadow(false);
                    try {
                        // Something hanging lower than the feet rests on the ground instead of sinking into it.
                        pose.translate(0, -below * scale, 0);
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

    /** Faces the entity at the viewer, with its idle animation running. */
    static void stand(LivingEntity entity) {
        entity.yBodyRot = entity.yBodyRotO = 180;
        entity.yHeadRot = entity.yHeadRotO = 180;
        entity.setYRot(180);
        entity.yRotO = 180;
        entity.tickCount = (int) (net.minecraft.Util.getMillis() / 50 % 100_000);
    }

    private static double fit(int width, int height, double[] view) {
        return .93 * Math.min(width / Math.max(.1, view[2] - view[0]), height / Math.max(.1, view[3] - view[1]));
    }

    /** A large model reaches in front of and behind the menu's own depth, so inside its clip it starts and leaves with none. */
    private static void freshDepth() {
        com.mojang.blaze3d.systems.RenderSystem.depthMask(true);
        com.mojang.blaze3d.systems.RenderSystem.clear(org.lwjgl.opengl.GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
    }

    /** A companion item as its entity whatever gacha mode runs, for the shop. False when it is not one. */
    public static boolean drawCompanion(GuiGraphics graphics, ItemStack stack, int x, int y, int width, int height, Float rotation, float pitch) {
        return companion(graphics, stack, x, y, width, height, rotation, pitch, 1, 0, 0);
    }

    /** Head and shoulders of a companion, for small pictures in which all of it could not be made out. */
    static boolean drawPortrait(GuiGraphics graphics, ItemStack stack, int x, int y, int size) {
        return companion(graphics, stack, x, y, size, size, 0f, 0, 1.75f, 0, size * .27f);
    }

    private static boolean companion(GuiGraphics graphics, ItemStack stack, int x, int y, int width, int height, Float rotation,
            float pitch, float zoom, float panX, float panY) {
        var entity = entity(stack);
        if (entity == null) return false;

        var client = Minecraft.getInstance();
        var dispatcher = client.getEntityRenderDispatcher();
        var renderer = dispatcher.getRenderer(entity);
        if (renderer == null) return false;
        dress(renderer, stack, entity);
        float modelHeight = Math.max(.5f, entity.getBbHeight());
        float still = Math.min(height * .77f / modelHeight, width * .68f / Math.max(modelHeight * .72f, entity.getBbWidth()));
        // The pose faces away from the viewer, so turning the front to the right is a turn to the left in it.
        float yaw = rotation != null ? -rotation : (float) Math.sin(CelestialSkin31.clock() * .85) * 14f;
        stand(entity);
        // Armour, skins and weapons can reach far past the entity's own box, so fit what is really drawn.
        double[] rest = ModelBounds.view(graphics, entity, 0, 0), now = ModelBounds.view(graphics, entity, yaw, pitch);
        float scale = zoom * (float) Math.min(still, Math.min(fit(width, height, rest), fit(width, height, now)));

        graphics.flush();
        BackgroundClip43.begin(graphics, x, y, width, height);
        var pose = graphics.pose();
        pose.pushPose();
        dispatcher.setRenderShadow(false);
        try {
            freshDepth();
            pose.translate(x + width / 2f - (now[0] + now[2]) / 2 * scale + panX, y + height / 2f - (now[1] + now[3]) / 2 * scale + panY, 80);
            pose.scale(scale, scale, -scale);
            pose.mulPose(Axis.XP.rotationDegrees(pitch));
            pose.mulPose(Axis.YP.rotationDegrees(yaw));
            pose.mulPose(Axis.ZP.rotationDegrees(180));
            Lighting.setupForEntityInInventory();
            dispatcher.render(entity, 0, 0, 0, 0, 1, pose, graphics.bufferSource(), LightTexture.FULL_BRIGHT);
            graphics.flush();
            freshDepth();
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

