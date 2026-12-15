package com.cobbleserverutils.mixin;

import com.cobbleserverutils.client.GachaOptions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.sounds.SoundManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Buttons on this mod's screens click at the player's own volume. Optional: does nothing if the method is absent. */
@Mixin(AbstractWidget.class)
abstract class MenuClickMixin {
    @Inject(method = "playDownSound", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void cobblegacha$click(SoundManager sounds, CallbackInfo info) {
        if (!GachaOptions.ours(Minecraft.getInstance().screen)) return;
        GachaOptions.click();
        info.cancel();
    }
}
