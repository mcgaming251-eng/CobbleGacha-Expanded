package com.cobbleserverutils.mixin;

import com.cobbleserverutils.quest.QuestGoals;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayer.class)
abstract class QuestStatMixin {
    @Inject(method = "awardStat", at = @At("HEAD"), remap = false)
    private void cobblegacha$quest(Stat<?> stat, int amount, CallbackInfo callback) { QuestGoals.stat((ServerPlayer) (Object) this, stat, amount); }
}
