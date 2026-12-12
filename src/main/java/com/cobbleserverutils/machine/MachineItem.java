package com.cobbleserverutils.machine;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Block;

public final class MachineItem extends BlockItem {
    public MachineItem(Block block, Properties properties) { super(block, properties); }
    @Override public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        if(MachineCopies.present(stack))lines.add(Component.literal("Configured copy: settings only, no deposited resources."));
        lines.add(Component.translatable("tooltip.cobbleserverutils.wish_machine.space"));
        lines.add(Component.translatable("tooltip.cobbleserverutils.wish_machine.preview"));
    }
}
