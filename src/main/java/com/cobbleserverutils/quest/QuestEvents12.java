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
            var facts = java.util.Map.of("BLOCK", BuiltInRegistries.BLOCK.getKey(var3.getBlock()).toString());
            QuestGoals.count(var5, "BREAK_BLOCK", facts, 1);
            String var6 = QuestGathering16.group(facts.get("BLOCK"));
            if (!var6.isEmpty()) {
               QuestGoals.count(var5, var6, facts, 1);
            }

            if (var3.getBlock() instanceof CropBlock var7 && var7.isMaxAge(var3)) {
               QuestGoals.count(var5, "HARVEST_CROP", facts, 1);
            }
         }
      });
      ServerLivingEntityEvents.AFTER_DEATH.register((AfterDeath)(var0, var1) -> {
         if (var1.getEntity() instanceof ServerPlayer var2 && !var2.isCreative()) QuestGoals.defeated(var2, var0, var0 instanceof Monster);
      });
   }
}
