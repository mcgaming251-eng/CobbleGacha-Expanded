package com.cobbleserverutils.alpha;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;
import java.util.List;
import java.util.Locale;

public final class AlphaCommands {
    private AlphaCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("gacha")
            .executes(ctx -> open(ctx.getSource().getPlayerOrException()))
            .then(Commands.literal("status").executes(ctx -> {
                var source = ctx.getSource();
                var banner = ItemBanner.get(source.getServer());
                return reply(source, banner.configured() ? "Item Gacha Mode. Rewards: " + banner.prizes().size() : "Gacha setup is waiting for an operator.");
            }))
            .then(Commands.literal("setup").requires(source -> source.hasPermission(2))
                .then(Commands.literal("item").executes(ctx -> {
                    var source = ctx.getSource();
                    return reply(source, ItemBanner.get(source.getServer()).setup() ? "Item Gacha Mode enabled." : "Item Gacha Mode is already enabled.");
                })))
            .then(Commands.literal("add").requires(source -> source.hasPermission(2))
                .then(Commands.argument("weight", IntegerArgumentType.integer(1, 10000)).executes(ctx -> {
                    var player = ctx.getSource().getPlayerOrException();
                    var banner = ItemBanner.get(ctx.getSource().getServer());
                    if (!banner.add(player.getMainHandItem(), IntegerArgumentType.getInteger(ctx, "weight"))) {
                        return error(ctx.getSource(), "Enable Item Mode first, hold a reward, and keep the pool under 18 entries.");
                    }
                    return reply(ctx.getSource(), "Reward copied from your hand. Pool size: " + banner.prizes().size());
                })))
            .then(Commands.literal("remove").requires(source -> source.hasPermission(2))
                .then(Commands.argument("slot", IntegerArgumentType.integer(1, 18)).executes(ctx ->
                    ItemBanner.get(ctx.getSource().getServer()).remove(IntegerArgumentType.getInteger(ctx, "slot") - 1)
                        ? reply(ctx.getSource(), "Reward removed.") : error(ctx.getSource(), "That reward slot is empty.")))));
    }

    private static int reply(CommandSourceStack source, String message) {
        source.sendSuccess(() -> Component.literal(message), false);
        return 1;
    }

    private static int error(CommandSourceStack source, String message) {
        source.sendFailure(Component.literal(message));
        return 0;
    }

    private static int open(ServerPlayer player) {
        var banner = ItemBanner.get(player.serverLevel().getServer());
        boolean setup = !banner.configured();
        int displayedRevision = banner.revision();
        if (setup && !player.hasPermissions(2)) {
            player.sendSystemMessage(Component.literal("An operator needs to set up Gacha first."));
            return 0;
        }
        var view = new SimpleContainer(27);
        if (setup) {
            view.setItem(11, tile(Items.CHEST, "Item Gacha Mode", "Click to enable item rewards for this world."));
            view.setItem(13, tile(Items.GRAY_DYE, "Cobblemon Gacha Mode", "Unavailable in this alpha."));
            view.setItem(15, tile(Items.GRAY_DYE, "Waifu Gacha Mode", "Unavailable in this alpha."));
        } else {
            var prizes = banner.prizes();
            int total = prizes.stream().mapToInt(ItemBanner.Prize::weight).sum();
            for (int i = 0; i < prizes.size(); i++) {
                var prize = prizes.get(i);
                ItemStack display = prize.stack().copy();
                display.set(DataComponents.LORE, new ItemLore(List.of(Component.literal(
                    String.format(Locale.ROOT, "Slot %d · %.2f%% chance", i + 1, 100.0 * prize.weight() / total)))));
                view.setItem(i, display);
            }
            view.setItem(22, tile(Items.EMERALD, "Open one reward", "Cost: 1 emerald"));
        }
        player.openMenu(new SimpleMenuProvider((id, inventory, ignored) ->
            new ChestMenu(MenuType.GENERIC_9x3, id, inventory, view, 3) {
                @Override
                public void clicked(int slot, int button, ClickType click, Player actor) {
                    if (actor != player || button != 0 || click != ClickType.PICKUP || actor.isSpectator()) return;
                    if (setup && slot == 11 && player.hasPermissions(2)) {
                        banner.setup();
                        open(player);
                    } else if (!setup && slot == 22) {
                        if (displayedRevision == banner.revision()) {
                            pull(player, banner);
                        } else {
                            player.sendSystemMessage(Component.literal("The rewards changed. Review the updated banner before pulling."));
                            open(player);
                        }
                    }
                }
            }, Component.literal(setup ? "Gacha setup" : "Item Gacha · Starter Banner")));
        return 1;
    }

    private static void pull(ServerPlayer player, ItemBanner banner) {
        ItemStack reward = banner.roll(player.getRandom());
        if (reward.isEmpty()) {
            player.sendSystemMessage(Component.literal("This banner has no available rewards."));
            return;
        }
        var inventory = player.getInventory();
        for (int slot = 0; slot < 36; slot++) {
            ItemStack payment = inventory.getItem(slot);
            if (!payment.is(Items.EMERALD)) continue;
            payment.shrink(1);
            inventory.setChanged();
            inventory.placeItemBackInInventory(reward.copy());
            player.sendSystemMessage(Component.literal("Gacha reward: " + reward.getCount() + " × ").append(reward.getHoverName()));
            return;
        }
        player.sendSystemMessage(Component.literal("You need one emerald to pull."));
    }

    private static ItemStack tile(Item item, String name, String description) {
        var stack = new ItemStack(item);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        stack.set(DataComponents.LORE, new ItemLore(List.of(Component.literal(description))));
        return stack;
    }
}
