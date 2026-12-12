package com.cobbleserverutils.mixin;

import com.cobbleserverutils.mode.CompanionRewards;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(ServerPlayerGameMode.class)
abstract class CompanionUseMixin {
    @WrapMethod(method = "useItemOn", remap = false)
    private InteractionResult cobblegacha$useOn(ServerPlayer player, Level level, ItemStack stack, InteractionHand hand,
            BlockHitResult hit, Operation<InteractionResult> original) {
        boolean active = CompanionRewards.begin(player, stack);
        try {
            return original.call(player, level, stack, hand, hit);
        } finally {
            CompanionRewards.end(active);
        }
    }

    @WrapMethod(method = "useItem", remap = false)
    private InteractionResult cobblegacha$useItem(ServerPlayer player, Level level, ItemStack stack, InteractionHand hand,
            Operation<InteractionResult> original) {
        boolean active = CompanionRewards.begin(player, stack);
        try {
            return original.call(player, level, stack, hand);
        } finally {
            CompanionRewards.end(active);
        }
    }
}
