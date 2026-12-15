package com.cobbleserverutils.mixin;

import com.cobbleserverutils.client.AstralLoom;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Mouse-wheel zoom for the Astral Loom reward, as on GPT's page. Optional: does nothing if the method is absent. */
@Mixin(MouseHandler.class)
abstract class AstralScrollMixin {
    @Inject(method = "onScroll", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void cobblegacha$astralZoom(long window, double horizontal, double vertical, CallbackInfo info) {
        if (AstralLoom.scroll(vertical)) info.cancel();
    }
}
