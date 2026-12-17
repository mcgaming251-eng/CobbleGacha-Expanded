package com.cobbleserverutils.mixin;

import com.cobbleserverutils.machine.Constellations;
import com.cobbleserverutils.machine.StarBearer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
abstract class CompanionStarsMixin implements StarBearer {
    @Unique private int cobblegacha$starCount;
    @Unique private int cobblegacha$starsFrom;
    @Unique private double cobblegacha$starHealth;
    @Unique private float cobblegacha$lastHit;
    @Unique private float cobblegacha$lastHitBonus;
    @Unique private int cobblegacha$lastHitTick;
    @Unique private String cobblegacha$companionId = "";
    @Unique private String cobblegacha$companionLife = "";
    @Unique private boolean cobblegacha$keeps;
    @Unique private boolean cobblegacha$written;

    @Override public int cobblegacha$stars() { return cobblegacha$starCount; }
    @Override public int cobblegacha$starRevision() { return cobblegacha$starsFrom; }
    @Override public double cobblegacha$starBase() { return cobblegacha$starHealth; }
    @Override public void cobblegacha$stars(int stars, int revision, double base) {
        cobblegacha$starCount = stars;
        cobblegacha$starsFrom = revision;
        cobblegacha$starHealth = base;
    }

    @Override public float cobblegacha$hit() { return cobblegacha$lastHit; }
    @Override public float cobblegacha$hitBonus() { return cobblegacha$lastHitBonus; }
    @Override public int cobblegacha$hitTick() { return cobblegacha$lastHitTick; }
    @Override public void cobblegacha$hit(float damage, float bonus, int tick) {
        cobblegacha$lastHit = damage;
        cobblegacha$lastHitBonus = bonus;
        cobblegacha$lastHitTick = tick;
    }

    @Override public String cobblegacha$id() { return cobblegacha$companionId; }
    @Override public String cobblegacha$life() { return cobblegacha$companionLife; }
    @Override public void cobblegacha$id(String id, String life) {
        cobblegacha$companionId = id;
        cobblegacha$companionLife = life;
    }
    @Override public boolean cobblegacha$kept() { return cobblegacha$keeps; }
    @Override public void cobblegacha$kept(boolean kept) { cobblegacha$keeps = kept; }
    @Override public boolean cobblegacha$mourned() { return cobblegacha$written; }
    @Override public void cobblegacha$mourned(boolean mourned) { cobblegacha$written = mourned; }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"), remap = false)
    private void cobblegacha$saveId(CompoundTag tag, CallbackInfo callback) {
        if (cobblegacha$companionId.isEmpty()) return;
        tag.putString("CobbleGachaId", cobblegacha$companionId);
        if (!cobblegacha$companionLife.isEmpty()) tag.putString("CobbleGachaLife", cobblegacha$companionLife);
    }
    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"), remap = false)
    private void cobblegacha$loadId(CompoundTag tag, CallbackInfo callback) {
        cobblegacha$companionId = tag.getString("CobbleGachaId");
        cobblegacha$companionLife = tag.getString("CobbleGachaLife");
    }

    @Inject(method = "die", at = @At("HEAD"), remap = false)
    private void cobblegacha$dying(DamageSource source, CallbackInfo callback) { Constellations.dying((LivingEntity) (Object) this); }
    @Inject(method = "die", at = @At("TAIL"), remap = false)
    private void cobblegacha$died(DamageSource source, CallbackInfo callback) { Constellations.died((LivingEntity) (Object) this); }
    @Inject(method = "dropAllDeathLoot", at = @At("HEAD"), cancellable = true, remap = false)
    private void cobblegacha$keepLoot(ServerLevel level, DamageSource source, CallbackInfo callback) { if (cobblegacha$keeps) callback.cancel(); }
    @Inject(method = "remove", at = @At("HEAD"), remap = false)
    private void cobblegacha$leaves(Entity.RemovalReason reason, CallbackInfo callback) { if (reason.shouldDestroy()) Constellations.leaves((LivingEntity) (Object) this); }

    @ModifyVariable(method = "hurt", at = @At("HEAD"), argsOnly = true, ordinal = 0, remap = false)
    private float cobblegacha$starDamage(float amount, DamageSource source) {
        return Constellations.damage((LivingEntity) (Object) this, source, amount);
    }

    @Inject(method = "checkTotemDeathProtection", at = @At("HEAD"), cancellable = true, remap = false)
    private void cobblegacha$starGuard(DamageSource source, CallbackInfoReturnable<Boolean> callback) {
        if (Constellations.guards((LivingEntity) (Object) this, source)) callback.setReturnValue(true);
    }
}
