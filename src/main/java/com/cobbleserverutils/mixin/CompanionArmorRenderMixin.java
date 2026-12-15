package com.cobbleserverutils.mixin;

import com.cobbleserverutils.client.CompanionEquipmentLayers;
import com.cobbleserverutils.client.CompanionArmorVisuals;
import com.cobbleserverutils.mode.CompanionRewards;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(EntityRenderDispatcher.class)
abstract class CompanionArmorRenderMixin {
    @WrapMethod(method = "render", remap = false)
    private void cobblegacha$render(Entity entity, double x, double y, double z, float yaw, float tick,
                                   PoseStack pose, MultiBufferSource buffers, int light, Operation<Void> original) {
        if (entity instanceof Mob mob) {
            String provider = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).getNamespace();
            if (provider.equals("gachawaifus") && CompanionRewards.SLOTS.stream()
                    .anyMatch(slot -> slot.isArmor() && CompanionRewards.hasArmorAppearance(mob.getItemBySlot(slot)))) {
                try {
                    var dispatcher = (EntityRenderDispatcher) (Object) this;
                    CompanionEquipmentLayers.prepare(dispatcher.getRenderer(mob), mob);
                } catch (LinkageError ignored) {
                    // A provider with a different GeckoLib API keeps its renderer.
                }
            } else if (provider.equals("gachawaifus")) {
                try {
                    CompanionEquipmentLayers.prepareSkins(((EntityRenderDispatcher) (Object) this).getRenderer(mob), mob);
                } catch (LinkageError ignored) {
                    // Without a compatible GeckoLib the waifu keeps its own renderer.
                }
            }
            if (provider.equals("gachawaifus") || provider.equals("waifucraft") || provider.equals("touhou_little_maid")) {
                CompanionArmorVisuals.render(mob, () -> original.call(entity, x, y, z, yaw, tick, pose, buffers, light));
                return;
            }
        }
        original.call(entity, x, y, z, yaw, tick, pose, buffers, light);
    }

}
