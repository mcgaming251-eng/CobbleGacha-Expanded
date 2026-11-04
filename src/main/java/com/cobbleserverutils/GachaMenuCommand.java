package com.cobbleserverutils;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
public final class GachaMenuCommand {
   private GachaMenuCommand() {
   }

   public static void register(CommandDispatcher<net.minecraft.commands.CommandSourceStack> var0) {
      registerAlias(var0, "gacha");
      registerAlias(var0, "gachamenu");
   }

   private static void registerAlias(CommandDispatcher<net.minecraft.commands.CommandSourceStack> var0, String var1) {
      LiteralArgumentBuilder var2 = net.minecraft.commands.Commands.literal(var1);
      var2.executes(new Command<net.minecraft.commands.CommandSourceStack>() {
         public int run(CommandContext<net.minecraft.commands.CommandSourceStack> var1) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
            net.minecraft.server.level.ServerPlayer var2x = ((net.minecraft.commands.CommandSourceStack)var1.getSource()).getPlayerOrException();
            ServerNetworking.INSTANCE.sendState(var2x);
            return 1;
         }
      });
      var0.register(var2);
   }
}
