package com.cobbleserverutils;

import com.cobblemon.mod.common.api.battles.model.PokemonBattle;
import com.gitlab.srcmc.rctapi.api.battle.BattleState;
import com.gitlab.srcmc.rctapi.api.trainer.Trainer;
import com.gitlab.srcmc.rctmod.api.RCTMod;
import com.gitlab.srcmc.rctmod.api.data.pack.TrainerMobData;
import com.gitlab.srcmc.rctmod.api.data.pack.TrainerType;
import com.gitlab.srcmc.rctmod.world.entities.TrainerMob;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import kotlin.Metadata;
import kotlin.Result;
import kotlin.ResultKt;
import kotlin.collections.CollectionsKt;
import kotlin.jvm.internal.Intrinsics;
import kotlin.jvm.internal.SourceDebugExtension;
import org.jetbrains.annotations.NotNull;

public final class RctBridge {
   @NotNull
   public static final RctBridge INSTANCE = new RctBridge();

   private RctBridge() {
   }

   @NotNull
   public final List<String> defeatedTrainerTypeIds(@NotNull PokemonBattle battle) {
      Intrinsics.checkNotNullParameter(battle, "battle");
      BattleState var10000 = BattleState.findFirst(battle);
      if (var10000 == null) {
         return CollectionsKt.emptyList();
      } else {
         BattleState state = var10000;
         List result = new ArrayList();

         for (Trainer trainer : state.getLosers()) {
            net.minecraft.world.entity.LivingEntity var8 = trainer.getEntity();
            TrainerMob var9 = var8 instanceof TrainerMob ? (TrainerMob)var8 : null;
            if ((var8 instanceof TrainerMob ? (TrainerMob)var8 : null) != null) {
               TrainerMob mob = var9;
               TrainerMobData var10 = RCTMod.getInstance().getTrainerManager().getData(mob);
               if (var10 != null) {
                  TrainerMobData data = var10;
                  result.add(data.getType().id());
               }
            }
         }

         return result;
      }
   }

   public final boolean logTrainerTypesIfReady() {
      RctBridge var1 = this;

      Object $this$logTrainerTypesIfReady_u24lambda_u240;
      try {
         $this$logTrainerTypesIfReady_u24lambda_u240 = var1;
         int $i$a$_runCatching_RctBridge$logTrainerTypesIfReady$1 = 0;
         Set var10000 = TrainerType.ids();
         Intrinsics.checkNotNullExpressionValue(var10000, "ids(...)");
         Iterable $this$filter$iv = var10000;
         int $i$f$filter = 0;
         var destination$iv$iv = new ArrayList();
         int $i$f$filterTo = 0;

         for (Object element$iv$iv : $this$filter$iv) {
            String it = (String)element$iv$iv;
            int $i$a$_filter_RctBridge$logTrainerTypesIfReady$1$ids$1 = 0;
            if (!Intrinsics.areEqual(it, "default")) {
               destination$iv$iv.add(element$iv$iv);
            }
         }

         List ids = CollectionsKt.sorted((Iterable & List)destination$iv$iv);
         if (ids.isEmpty()) {
            return false;
         }

         ServerUtils.INSTANCE
            .getLOGGER()
            .info(
               "RCT detectado. TrainerType ids disponÃ­veis (pra bossTrainerTypeIds): {}",
               String.join(", ", ids)
            );
         $this$logTrainerTypesIfReady_u24lambda_u240 = (true);
      } catch (Throwable var14) {
         $this$logTrainerTypesIfReady_u24lambda_u240 = (ResultKt.createFailure(var14));
      }

      Boolean var17 = false;
      return (Boolean)(($this$logTrainerTypesIfReady_u24lambda_u240 instanceof kotlin.Result.Failure) ? var17 : $this$logTrainerTypesIfReady_u24lambda_u240);
   }
}
