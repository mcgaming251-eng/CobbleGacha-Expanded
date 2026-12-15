package com.cobbleserverutils.machine;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;

/** Lights a star: a fragment belongs to one companion, a Universal Star fits any. */
public final class StarItem extends Item {
    private static final String KEY = "cobblegacha_star";
    public static Item fragment, universal;
    private final boolean any;

    private StarItem(boolean any) {
        super(new Properties().rarity(any ? Rarity.EPIC : Rarity.RARE));
        this.any = any;
    }
    public static Item makeFragment() { return fragment = new StarItem(false); }
    public static Item makeUniversal() { return universal = new StarItem(true); }

    public static ItemStack of(String companion) {
        var stack = new ItemStack(fragment);
        var tag = new CompoundTag();
        tag.putString(KEY, companion);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        return stack;
    }

    /** The companion a fragment belongs to, or nothing. */
    public static String companion(ItemStack stack) {
        var data = stack.getItem() == fragment ? stack.get(DataComponents.CUSTOM_DATA) : null;
        return data == null ? "" : data.copyTag().getString(KEY);
    }

    public static Component nameOf(String companion) {
        var id = ResourceLocation.tryParse(companion);
        return id == null ? Component.literal(companion)
                : BuiltInRegistries.ENTITY_TYPE.getOptional(id).map(type -> type.getDescription()).orElse(Component.literal(id.getPath()));
    }

    @Override public Component getName(ItemStack stack) {
        String companion = companion(stack);
        return companion.isEmpty() ? super.getName(stack) : Component.translatable("item.cobbleserverutils.star_fragment.of", nameOf(companion));
    }
    @Override public boolean isFoil(ItemStack stack) { return any || super.isFoil(stack); }

    @Override public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        boolean blank = !any && companion(stack).isEmpty();
        lines.add(Component.literal(any ? "Lights the next star of any companion." : blank ? "Blank. It belongs to no companion." : "Lights the next star of this companion.").withStyle(ChatFormatting.GRAY));
        if (!blank) lines.add(Component.literal("Use it on your companion, or right-click to open Constellations.").withStyle(ChatFormatting.DARK_GRAY));
    }

    @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        var stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer server) Constellations.open(server, companion(stack), "");
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
