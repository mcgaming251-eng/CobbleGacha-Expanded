package com.cobbleserverutils.mixin;

import com.cobbleserverutils.machine.Constellations;
import com.cobbleserverutils.machine.StarBearer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
abstract class CompanionStarsMixin implements StarBearer {
    @Unique private int cobblegacha$starCount;
    @Unique private int cobblegacha$starsFrom;
    @Unique private double cobblegacha$starHealth;
    @Unique private float cobblegacha$lastHit;
    @Unique private float cobblegacha$lastHitBonus;
    @Unique private int cobblegacha$lastHitTick;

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

    @ModifyVariable(method = "hurt", at = @At("HEAD"), argsOnly = true, ordinal = 0, remap = false)
    private float cobblegacha$starDamage(float amount, DamageSource source) {
        return Constellations.damage((LivingEntity) (Object) this, source, amount);
    }

    @Inject(method = "checkTotemDeathProtection", at = @At("HEAD"), cancellable = true, remap = false)
    private void cobblegacha$starGuard(DamageSource source, CallbackInfoReturnable<Boolean> callback) {
        if (Constellations.guards((LivingEntity) (Object) this, source)) callback.setReturnValue(true);
    }
}
