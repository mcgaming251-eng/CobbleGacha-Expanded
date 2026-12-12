package com.cobbleserverutils.client;

import com.cobbleserverutils.mode.CompanionRewards;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;

/** Filters equipment reads for the current renderer without changing the equipped stack. */
public final class CompanionArmorVisuals {
    private static final ThreadLocal<Mob> RENDERING = new ThreadLocal<>();

    private CompanionArmorVisuals() {}

    public static void render(Mob mob, Runnable draw) {
        var previous = RENDERING.get();
        RENDERING.set(mob);
        try {
            draw.run();
        } finally {
            if (previous == null) RENDERING.remove();
            else RENDERING.set(previous);
        }
    }

    public static boolean hides(Mob mob, EquipmentSlot slot, ItemStack stack) {
        return slot.isArmor() && RENDERING.get() == mob && CompanionRewards.hidesArmorModel(stack);
    }
}
