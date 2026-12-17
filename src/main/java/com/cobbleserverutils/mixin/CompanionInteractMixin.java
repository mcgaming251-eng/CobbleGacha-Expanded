package com.cobbleserverutils.mixin;

import com.cobbleserverutils.machine.Constellations;
import com.cobbleserverutils.machine.StarItem;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Companions open their own menus when clicked, so a star item has to come first. */
@Mixin(Player.class)
abstract class CompanionInteractMixin {
    @Inject(method = "interactOn", at = @At("HEAD"), cancellable = true, remap = false)
    private void cobblegacha$star(Entity entity, InteractionHand hand, CallbackInfoReturnable<InteractionResult> callback) {
        var player = (Player) (Object) this;
        if (player instanceof ServerPlayer server && Constellations.clicked(server, entity)) {
            callback.setReturnValue(InteractionResult.SUCCESS);
            return;
        }
        var stack = player.getItemInHand(hand);
        if (!(stack.getItem() instanceof StarItem) || player.isSpectator() || Constellations.key(entity) == null) return;
        if (player instanceof ServerPlayer server) Constellations.use(server, entity, stack);
        callback.setReturnValue(InteractionResult.SUCCESS);
    }
}
