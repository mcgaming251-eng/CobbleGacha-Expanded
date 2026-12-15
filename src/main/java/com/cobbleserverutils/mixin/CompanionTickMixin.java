package com.cobbleserverutils.mixin;

import com.cobbleserverutils.machine.Constellations;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Knows whose turn it is, for damage that does not say who dealt it. */
@Mixin(ServerLevel.class)
abstract class CompanionTickMixin {
    @Inject(method = "tickNonPassenger", at = @At("HEAD"), remap = false)
    private void cobblegacha$begin(Entity entity, CallbackInfo callback) { Constellations.begin(entity); }
    @Inject(method = "tickNonPassenger", at = @At("RETURN"), remap = false)
    private void cobblegacha$end(Entity entity, CallbackInfo callback) { Constellations.end(); }
    @Inject(method = "tickPassenger", at = @At("HEAD"), remap = false)
    private void cobblegacha$beginRiding(Entity vehicle, Entity passenger, CallbackInfo callback) { Constellations.begin(passenger); }
    @Inject(method = "tickPassenger", at = @At("RETURN"), remap = false)
    private void cobblegacha$endRiding(Entity vehicle, Entity passenger, CallbackInfo callback) { Constellations.end(); }
}
