package com.cobbleserverutils.mixin;

import com.cobbleserverutils.mode.CompanionRewards;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerLevel.class)
abstract class CompanionSpawnMixin {
    @Inject(method = "addEntity", at = @At("HEAD"), remap = false)
    private void cobblegacha$configure(Entity entity, CallbackInfoReturnable<Boolean> callback) {
        CompanionRewards.onSpawn(entity);
    }

    @Inject(method = "addEntity", at = @At("RETURN"), remap = false)
    private void cobblegacha$recordSpawn(Entity entity, CallbackInfoReturnable<Boolean> callback) {
        if (callback.getReturnValueZ()) CompanionRewards.onSpawned(entity);
    }
}
