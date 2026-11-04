package com.cobbleserverutils.quest;

import com.cobblemon.mod.common.api.battles.model.actor.BattleActor;
import com.cobblemon.mod.common.api.events.CobblemonEvents;
import com.cobblemon.mod.common.battles.actor.PlayerBattleActor;
import java.util.HashSet;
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
      CobblemonEvents.HATCH_EGG_POST.subscribe(var0 -> QuestTestService67.record(var0.getPlayer(), "HATCH", var0.getPokemon(), 1));
      CobblemonEvents.FOSSIL_REVIVED.subscribe(var0 -> QuestTestService67.record(var0.getPlayer(), "FOSSIL", var0.getPokemon(), 1));
      CobblemonEvents.EVOLUTION_COMPLETE.subscribe(var0 -> QuestTestService67.record(var0.getPokemon().getOwnerPlayer(), "EVOLVE", var0.getPokemon(), 1));
      CobblemonEvents.LEVEL_UP_EVENT
         .subscribe(
            var0 -> QuestTestService67.record(
               var0.getPokemon().getOwnerPlayer(), "LEVEL_UP", var0.getPokemon(), Math.max(0, var0.getNewLevel() - var0.getOldLevel())
            )
         );
      CobblemonEvents.BATTLE_VICTORY.subscribe(var0 -> {
         if (!var0.getWasWildCapture()) {
            HashSet var1 = new HashSet();

            for (BattleActor var3 : var0.getWinners()) {
               if (var3 instanceof PlayerBattleActor var4 && var4.getEntity() != null && var1.add(var4.getEntity().getUUID())) {
                  QuestTestService67.record(var4.getEntity(), "BATTLE_WIN", null, 1);
               }
            }
         }
      });
      PlayerBlockBreakEvents.AFTER.register((After)(var0, var1, var2, var3, var4) -> {
         if (var1 instanceof ServerPlayer var5 && !var1.isCreative()) {
            QuestTestService67.record(var5, "BREAK_BLOCK", null, 1);
            String var6 = QuestGathering16.group(BuiltInRegistries.BLOCK.getKey(var3.getBlock()).toString());
            if (!var6.isEmpty()) {
               QuestTestService67.record(var5, var6, null, 1);
            }

            if (var3.getBlock() instanceof CropBlock var7 && var7.isMaxAge(var3)) {
               QuestTestService67.record(var5, "HARVEST_CROP", null, 1);
            }
         }
      });
      ServerLivingEntityEvents.AFTER_DEATH.register((AfterDeath)(var0, var1) -> {
         if (var0 instanceof Monster && var1.getEntity() instanceof ServerPlayer var2 && !var2.isCreative()) {
            QuestTestService67.record(var2, "DEFEAT_HOSTILE", null, 1);
         }
      });
   }
}
