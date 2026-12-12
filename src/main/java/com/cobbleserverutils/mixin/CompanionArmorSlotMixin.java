package com.cobbleserverutils.mixin;

import com.cobbleserverutils.client.CompanionArmorVisuals;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Mob.class)
abstract class CompanionArmorSlotMixin {
    @Inject(method = "getItemBySlot", at = @At("RETURN"), cancellable = true, remap = false)
    private void cobblegacha$hideArmor(EquipmentSlot slot, CallbackInfoReturnable<ItemStack> result) {
        if (CompanionArmorVisuals.hides((Mob) (Object) this, slot, result.getReturnValue())) {
            result.setReturnValue(ItemStack.EMPTY);
        }
    }
}
