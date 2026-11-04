package com.cobbleserverutils.banner;

import com.cobbleserverutils.ServerNetworking;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.cobbleserverutils.platform.networking.v1.ServerPlayNetworking;
public final class BannerEditorCommand {
   private BannerEditorCommand() {
   }

   public static void addTo(LiteralArgumentBuilder<net.minecraft.commands.CommandSourceStack> var0) {
      var0.then(net.minecraft.commands.Commands.literal("editor").executes(new Command<net.minecraft.commands.CommandSourceStack>() {
         public int run(CommandContext<net.minecraft.commands.CommandSourceStack> var1) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
            net.minecraft.server.level.ServerPlayer var2 = ((net.minecraft.commands.CommandSourceStack)var1.getSource()).getPlayerOrException();
            BannerEditorServerNet.authorize(var2);
            ServerNetworking.INSTANCE.sendState(var2);
            ServerPlayNetworking.send(var2, new BannerPoolS2C("@CBEDITOR|OPEN"));
            BannerEditorServerNet.sendCatalog(var2);
            return 1;
         }
      }));
   }
}
