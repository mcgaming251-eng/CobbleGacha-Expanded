package com.cobbleserverutils.neoforge;

import com.cobblemon.mod.common.Cobblemon;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;

/** Same server-owned party healing and charge use as the Fabric vial. */
public final class NativePokeVial extends Item {
    public NativePokeVial(Properties properties) { super(properties); }
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide || !(player instanceof ServerPlayer serverPlayer)) return InteractionResultHolder.success(stack);
        if (stack.getDamageValue() >= stack.getMaxDamage()) {
            player.displayClientMessage(Component.translatable("message.cobbleserverutils.poke_vial.empty").withStyle(ChatFormatting.RED), true);
            return InteractionResultHolder.fail(stack);
        }
        Cobblemon.INSTANCE.getStorage().getParty(serverPlayer).heal();
        stack.setDamageValue(Math.min(stack.getMaxDamage(), stack.getDamageValue() + NativeItems.vialConfig().useCost()));
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BREWING_STAND_BREW, SoundSource.PLAYERS, .7f, 1.4f);
        player.displayClientMessage(Component.translatable("message.cobbleserverutils.poke_vial.healed", stack.getMaxDamage() - stack.getDamageValue(), stack.getMaxDamage()).withStyle(ChatFormatting.GREEN), true);
        return InteractionResultHolder.success(stack);
    }
}
