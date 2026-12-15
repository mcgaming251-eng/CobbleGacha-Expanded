package com.cobbleserverutils.compat;

import java.util.ArrayList;
import java.util.List;
import moe.plushie.armourers_workshop.core.capability.SkinWardrobe;
import moe.plushie.armourers_workshop.core.menu.SkinSlotType;
import moe.plushie.armourers_workshop.core.skin.SkinDescriptor;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;

/**
 * Armourer's Workshop bridge. Only load this class after checking that AW is installed:
 * every method touches AW classes directly.
 */
public final class ArmourersSkins {
    public static final String MOD_ID = "armourers_workshop";
    /** Wardrobe slots the waifu layer draws: body skins on the bones, weapon and shield skins in empty hands. */
    private static final SkinSlotType[] WORN = {
        SkinSlotType.HEAD, SkinSlotType.CHEST, SkinSlotType.LEGS, SkinSlotType.FEET,
        SkinSlotType.WINGS, SkinSlotType.OUTFIT, SkinSlotType.BACKPACK,
        SkinSlotType.SWORD, SkinSlotType.SHIELD, SkinSlotType.BOW, SkinSlotType.TRIDENT,
        SkinSlotType.PICKAXE, SkinSlotType.AXE, SkinSlotType.SHOVEL, SkinSlotType.HOE
    };

    private ArmourersSkins() {}

    public static boolean isSkin(ItemStack stack) {
        return !stack.isEmpty() && !SkinDescriptor.of(stack).isEmpty();
    }

    /** AW's slot id for a skin item, such as "head" or "outfit"; empty when it is not a skin. */
    public static String slotId(ItemStack stack) {
        var slot = SkinSlotType.byItem(stack);
        return slot == null ? "" : slot.serializedName();
    }

    /** Server side: put the skins into the entity's AW wardrobe so every player sees them. */
    public static int dress(Entity entity, List<com.cobbleserverutils.mode.CompanionRewards.AwSkin> skins) {
        var wardrobe = SkinWardrobe.of(entity);
        if (wardrobe == null) {
            // AW gives a wardrobe only to entity types listed in a profile (data/armourers_workshop/skin/profiles).
            org.slf4j.LoggerFactory.getLogger("CobbleGacha").warn("[CobbleGacha] {} has no Armourer's Workshop wardrobe; its skins were not applied.",
                    net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()));
            return 0;
        }
        int dressed = 0;
        var ordered = new ArrayList<>(skins);
        ordered.sort(java.util.Comparator.comparing(skin -> skin.slot().equals(com.cobbleserverutils.mode.CompanionRewards.OFF_HAND_SKIN)));
        for (var skin : ordered) {
            boolean offHand = skin.slot().equals(com.cobbleserverutils.mode.CompanionRewards.OFF_HAND_SKIN);
            var slot = offHand ? null : SkinSlotType.byName(skin.slot());
            if (slot == null) slot = SkinSlotType.byItem(skin.stack());
            if (slot == null || !wardrobe.isSupported(slot)) continue;
            if (offHand) {
                // A second slot of the weapon type where AW allows one; AW 3.4 allows a single sword, bow and so on,
                // so otherwise the shield slot holds it: the waifu layer draws the shield slot in the off hand.
                if (wardrobe.getMaximumSize(slot) >= 2) {
                    if (wardrobe.getUnlockedSize(slot) < 2) wardrobe.setUnlockedSize(slot, 2);
                    wardrobe.setItem(slot, 1, skin.stack().copyWithCount(1));
                } else {
                    var shield = SkinSlotType.SHIELD;
                    if (!wardrobe.isSupported(shield)) continue;
                    if (wardrobe.getUnlockedSize(shield) < 1) wardrobe.setUnlockedSize(shield, 1);
                    wardrobe.setItem(shield, 0, skin.stack().copyWithCount(1));
                }
                dressed++;
                continue;
            }
            int size = wardrobe.getUnlockedSize(slot), index = skin.index();
            if (index < 0 || index >= size || !wardrobe.getItem(slot, index).isEmpty()) {
                index = -1;
                int free = com.cobbleserverutils.mode.CompanionRewards.isHeldSkinType(slot.serializedName()) ? Math.min(size, 1) : size;
                for (int i = 0; i < free && index < 0; i++) if (wardrobe.getItem(slot, i).isEmpty()) index = i;
            }
            if (index < 0) continue;
            wardrobe.setItem(slot, index, skin.stack().copyWithCount(1));
            dressed++;
        }
        if (dressed > 0) wardrobe.broadcast();
        return dressed;
    }

    /** Client side: the skins the entity's wardrobe currently holds, with their slot and index. */
    public static List<com.cobbleserverutils.mode.CompanionRewards.AwSkin> worn(Entity entity) {
        var wardrobe = SkinWardrobe.of(entity);
        if (wardrobe == null) return List.of();
        var skins = new ArrayList<com.cobbleserverutils.mode.CompanionRewards.AwSkin>();
        for (var slot : WORN) {
            if (!wardrobe.isSupported(slot)) continue;
            for (int i = 0; i < wardrobe.getUnlockedSize(slot); i++) {
                var stack = wardrobe.getItem(slot, i);
                if (!stack.isEmpty()) skins.add(new com.cobbleserverutils.mode.CompanionRewards.AwSkin(slot.serializedName(), i, stack));
            }
        }
        return skins;
    }
}
