package com.cobbleserverutils.quest;

import com.cobbleserverutils.platform.entity.event.v1.ServerLivingEntityEvents;
import com.cobbleserverutils.platform.entity.event.v1.ServerLivingEntityEvents.AfterDeath;
import com.cobbleserverutils.platform.event.player.PlayerBlockBreakEvents;
import com.cobbleserverutils.platform.event.player.PlayerBlockBreakEvents.After;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.block.CropBlock;

public final class QuestEvents12 {
   public static void register() {
      PlayerBlockBreakEvents.AFTER.register((After)(var0, var1, var2, var3, var4) -> {
         if (var1 instanceof ServerPlayer var5 && !var1.isCreative()) {
            QuestTestService67.record(var5, "BREAK_BLOCK", definition -> false, 1);
            String var6 = QuestGathering16.group(BuiltInRegistries.BLOCK.getKey(var3.getBlock()).toString());
            if (!var6.isEmpty()) {
               QuestTestService67.record(var5, var6, definition -> false, 1);
            }

            if (var3.getBlock() instanceof CropBlock var7 && var7.isMaxAge(var3)) {
               QuestTestService67.record(var5, "HARVEST_CROP", definition -> false, 1);
            }
         }
      });
      ServerLivingEntityEvents.AFTER_DEATH.register((AfterDeath)(var0, var1) -> {
         if (var0 instanceof Monster && var1.getEntity() instanceof ServerPlayer var2 && !var2.isCreative()) {
            QuestTestService67.record(var2, "DEFEAT_HOSTILE", definition -> false, 1);
         }
      });
   }
}
