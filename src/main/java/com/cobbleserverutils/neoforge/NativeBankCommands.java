package com.cobbleserverutils.neoforge;

import com.cobbleserverutils.economy.*;
import com.mojang.brigadier.arguments.StringArgumentType;
import java.nio.file.Path;
import java.util.UUID;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/** Read-only diagnostic commands for the first port milestone; no balances are changed. */
public final class NativeBankCommands {
    static ShopModel67.Wallet read(ServerPlayer player) throws Exception {
        return BankStore67.read(path(player.server.getWorldPath(LevelResource.ROOT), player.getUUID()));
    }
    public static Path path(Path world, UUID uuid) { return BankPaths.wallet(world, uuid); }
    static String describe(ShopModel67.Wallet wallet) {
        return "Gacha " + wallet.wishes + " | Solar " + wallet.solarWishes + " | Lunar " + wallet.lunarWishes
            + " | Verdant " + wallet.verdantWishes + " | Wishstone " + wallet.wishstone
            + " | Wishlight " + wallet.wishlight + " | Wishprism " + wallet.wishprism;
    }
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("cobblegacha-port")
            .requires(source -> source.hasPermission(2))
            .executes(ctx -> {
                ctx.getSource().sendSuccess(() -> Component.literal("CobbleGacha native NeoForge test build. Banners, wishes, shops, quests, rankings and chest loot are enabled."), false);
                return 1;
            })
            .then(Commands.literal("bank").then(Commands.argument("uuid", StringArgumentType.word()).executes(ctx -> {
                try {
                    UUID uuid = UUID.fromString(StringArgumentType.getString(ctx, "uuid"));
                    var wallet = BankStore67.read(path(ctx.getSource().getServer().getWorldPath(LevelResource.ROOT), uuid));
                    ctx.getSource().sendSuccess(() -> Component.literal(describe(wallet)), false);
                    return 1;
                } catch (Exception e) {
                    ctx.getSource().sendFailure(Component.literal("Cannot read bank: " + e.getMessage()));
                    return 0;
                }
            }))));
    }
    private NativeBankCommands() {}
}
