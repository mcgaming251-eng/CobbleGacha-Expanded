package com.cobbleserverutils.neoforge;

import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;

public final class NativeVialRepair extends CustomRecipe {
    public NativeVialRepair(CraftingBookCategory category) { super(category); }
    public boolean matches(CraftingInput input, Level level) {
        if (!com.cobbleserverutils.ServerUtils.hasCobblemon()) return false;
        ItemStack vial = ItemStack.EMPTY; int redstone = 0;
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.isEmpty()) continue;
            if (stack.is(NativeItems.POKE_VIAL)) {
                if (!vial.isEmpty() || stack.getCount() != 1) return false;
                vial = stack;
            } else if (stack.is(Items.REDSTONE)) redstone += stack.getCount();
            else return false;
        }
        return !vial.isEmpty() && vial.isDamaged() && redstone > 0;
    }
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        ItemStack vial = ItemStack.EMPTY; int redstone = 0;
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.is(NativeItems.POKE_VIAL)) vial = stack;
            else if (stack.is(Items.REDSTONE)) redstone += stack.getCount();
        }
        if (vial.isEmpty()) return ItemStack.EMPTY;
        ItemStack result = vial.copyWithCount(1);
        result.setDamageValue(Math.max(0, result.getDamageValue() - redstone * NativeItems.vialConfig().redstoneRestore()));
        return result;
    }
    public boolean canCraftInDimensions(int width, int height) { return width * height >= 2; }
    public RecipeSerializer<?> getSerializer() { return NativeItems.VIAL_REPAIR.get(); }
}
