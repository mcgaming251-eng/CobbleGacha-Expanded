package com.cobbleserverutils;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import kotlin.Metadata;
import kotlin.jvm.internal.Intrinsics;
import kotlin.jvm.internal.SourceDebugExtension;
import org.jetbrains.annotations.NotNull;

public final class HomeCommands {
   @NotNull
   public static final HomeCommands INSTANCE = new HomeCommands();

   private HomeCommands() {
   }

   public final void register(@NotNull CommandDispatcher<net.minecraft.commands.CommandSourceStack> dispatcher) {
      Intrinsics.checkNotNullParameter(dispatcher, "dispatcher");
      dispatcher.register((LiteralArgumentBuilder)net.minecraft.commands.Commands.literal("sethome").executes(HomeCommands::register$lambda$0));
      dispatcher.register((LiteralArgumentBuilder)net.minecraft.commands.Commands.literal("home").executes(HomeCommands::register$lambda$1));
   }

   private static final int register$lambda$0(CommandContext ctx) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
      net.minecraft.server.level.ServerPlayer player = ((net.minecraft.commands.CommandSourceStack)ctx.getSource()).getPlayerOrException();
      PlayerDataStore var10000 = PlayerDataStore.INSTANCE;
      Intrinsics.checkNotNull(player);
      PlayerData data = var10000.get(player);
      String var10003 = player.serverLevel().dimension().location().toString();
      Intrinsics.checkNotNullExpressionValue(var10003, "toString(...)");
      data.setHome(new HomePos(var10003, player.getX(), player.getY(), player.getZ(), player.getYRot(), player.getXRot()));
      PlayerDataStore.INSTANCE.save(player);
      player.sendSystemMessage(
         (net.minecraft.network.chat.Component)net.minecraft.network.chat.Component.literal("âœ” Casa definida em " + player.getBlockX() + ", " + player.getBlockY() + ", " + player.getBlockZ() + ".")
            .withStyle(net.minecraft.ChatFormatting.GREEN)
      );
      return 1;
   }

   private static final int register$lambda$1(CommandContext ctx) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
      net.minecraft.server.level.ServerPlayer player = ((net.minecraft.commands.CommandSourceStack)ctx.getSource()).getPlayerOrException();
      PlayerDataStore var10000 = PlayerDataStore.INSTANCE;
      Intrinsics.checkNotNull(player);
      HomePos home = var10000.get(player).getHome();
      if (home == null) {
         player.sendSystemMessage((net.minecraft.network.chat.Component)net.minecraft.network.chat.Component.literal("VocÃª ainda nÃ£o definiu uma casa. Use /sethome primeiro.").withStyle(net.minecraft.ChatFormatting.RED));
         return 0;
      } else {
         net.minecraft.resources.ResourceLocation dimension = net.minecraft.resources.ResourceLocation.tryParse(home.getDimension());
         net.minecraft.server.level.ServerLevel var7;
         if (dimension != null) {
            int $i$a$_let_HomeCommands$register$2$level$1 = 0;
            var7 = ((net.minecraft.commands.CommandSourceStack)ctx.getSource()).getServer().getLevel(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, dimension));
         } else {
            var7 = null;
         }

         net.minecraft.server.level.ServerLevel level = var7;
         if (level == null) {
            player.sendSystemMessage(
               (net.minecraft.network.chat.Component)net.minecraft.network.chat.Component.literal("A dimensÃ£o da sua casa (" + home.getDimension() + ") nÃ£o existe mais.").withStyle(net.minecraft.ChatFormatting.RED)
            );
            return 0;
         } else {
            player.teleportTo(level, home.getX(), home.getY(), home.getZ(), home.getYaw(), home.getPitch());
            player.sendSystemMessage((net.minecraft.network.chat.Component)net.minecraft.network.chat.Component.literal("\ud83c\udfe0 Bem-vindo de volta Ã  sua casa!").withStyle(net.minecraft.ChatFormatting.GREEN));
            return 1;
         }
      }
   }
}

