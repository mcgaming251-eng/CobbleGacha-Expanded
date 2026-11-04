package com.cobbleserverutils;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import java.util.concurrent.ThreadLocalRandom;
import kotlin.Metadata;
import kotlin.jvm.internal.Intrinsics;
import org.jetbrains.annotations.NotNull;

public final class RtpCommand {
   @NotNull
   public static final RtpCommand INSTANCE = new RtpCommand();

   private RtpCommand() {
   }

   public final void register(@NotNull CommandDispatcher<net.minecraft.commands.CommandSourceStack> dispatcher) {
      Intrinsics.checkNotNullParameter(dispatcher, "dispatcher");
      dispatcher.register((LiteralArgumentBuilder)net.minecraft.commands.Commands.literal("rtp").executes(RtpCommand::register$lambda$0));
   }

   private static final int register$lambda$0(CommandContext ctx) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
      net.minecraft.server.level.ServerPlayer player = ((net.minecraft.commands.CommandSourceStack)ctx.getSource()).getPlayerOrException();
      UtilsConfig config = ServerUtils.INSTANCE.getConfig();
      PlayerDataStore var10000 = PlayerDataStore.INSTANCE;
      Intrinsics.checkNotNull(player);
      PlayerData data = var10000.get(player);
      long now = System.currentTimeMillis();
      long cooldownMillis = config.getRtpCooldownSeconds() * 1000L;
      long remaining = data.getRtpLastUseMillis() + cooldownMillis - now;
      if (remaining > 0L) {
         player.sendSystemMessage(
            (net.minecraft.network.chat.Component)net.minecraft.network.chat.Component.literal("⏳ Aguarde " + Util.INSTANCE.formatDuration(remaining / 1000 + 1L) + " para usar /rtp de novo.")
               .withStyle(net.minecraft.ChatFormatting.RED)
         );
         return 0;
      } else {
         net.minecraft.server.level.ServerLevel level = ((net.minecraft.commands.CommandSourceStack)ctx.getSource()).getServer().overworld();
         net.minecraft.core.BlockPos spawn = level.getSharedSpawnPos();
         int radius = config.getRtpRadiusBlocks();
         ThreadLocalRandom random = ThreadLocalRandom.current();
         int attempt = 1;
         int var15 = config.getRtpMaxAttempts();
         if (attempt <= var15) {
            while (true) {
               int x = spawn.getX() + random.nextInt(-radius, radius + 1);
               int z = spawn.getZ() + random.nextInt(-radius, radius + 1);
               if (level.getWorldBorder().isWithinBounds(new net.minecraft.core.BlockPos(x, level.getSeaLevel(), z))) {
                  level.getChunk(x >> 4, z >> 4);
                  int y = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                  if (y > level.getMinBuildHeight() + 1) {
                     net.minecraft.world.level.block.state.BlockState ground = level.getBlockState(new net.minecraft.core.BlockPos(x, y - 1, z));
                     if (ground.getFluidState().isEmpty() && ground.blocksMotion()) {
                        player.teleportTo(level, x + 0.5, y, z + 0.5, player.getYRot(), player.getXRot());
                        data.setRtpLastUseMillis(now);
                        PlayerDataStore.INSTANCE.save(player);
                        player.sendSystemMessage(
                           (net.minecraft.network.chat.Component)net.minecraft.network.chat.Component.literal("\ud83c\udfb2 Teleportado para " + x + ", " + y + ", " + z + "!")
                              .withStyle(net.minecraft.ChatFormatting.GREEN)
                        );
                        return 1;
                     }
                  }
               }

               if (attempt == var15) {
                  break;
               }

               attempt++;
            }
         }

         player.sendSystemMessage(
            (net.minecraft.network.chat.Component)net.minecraft.network.chat.Component.literal("Não encontrei um local seguro, tente de novo. (o cooldown não foi gasto)").withStyle(net.minecraft.ChatFormatting.RED)
         );
         return 0;
      }
   }
}

