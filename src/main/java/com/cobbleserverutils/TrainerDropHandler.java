package com.cobbleserverutils;

import com.cobblemon.mod.common.api.Priority;
import com.cobblemon.mod.common.api.battles.model.actor.BattleActor;
import com.cobblemon.mod.common.api.events.CobblemonEvents;
import com.cobblemon.mod.common.api.events.battles.BattleVictoryEvent;
import com.cobblemon.mod.common.util.PlayerExtensionsKt;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import kotlin.Lazy;
import kotlin.LazyKt;
import kotlin.Metadata;
import kotlin.Unit;
import kotlin.collections.CollectionsKt;
import kotlin.jvm.internal.Intrinsics;
import kotlin.jvm.internal.SourceDebugExtension;
import com.cobbleserverutils.platform.loader.PlatformLoader;
import org.jetbrains.annotations.NotNull;

public final class TrainerDropHandler {
   @NotNull
   public static final TrainerDropHandler INSTANCE = new TrainerDropHandler();
   @NotNull
   private static final Lazy rctLoaded$delegate = LazyKt.lazy(TrainerDropHandler::rctLoaded_delegate$lambda$0);

   private TrainerDropHandler() {
   }

   private final boolean getRctLoaded() {
      Lazy var1 = rctLoaded$delegate;
      return (Boolean)var1.getValue();
   }

   public final void register() {
      CobblemonEvents.BATTLE_VICTORY.subscribe(Priority.NORMAL, TrainerDropHandler::register$lambda$0);
   }

   private final void handle(BattleVictoryEvent event) {
      List<String> defeatedTypes;
      try {
         defeatedTypes = RctBridge.INSTANCE.defeatedTrainerTypeIds(event.getBattle());
      } catch (Throwable var20) {
         ServerUtils.INSTANCE.getLOGGER().error("Falha ao inspecionar batalha do RCT", var20);
         return;
      }

      if (!defeatedTypes.isEmpty()) {
         Iterable config = event.getWinners();
         int $i$f$flatMap = 0;
         var destination$iv$iv = new ArrayList();
         int $i$f$flatMapTo = 0;

         for (Object element$iv$iv : config) {
            BattleActor it = (BattleActor)element$iv$iv;
            int $i$a$_flatMap_TrainerDropHandler$handle$winners$1 = 0;
            Iterable list$iv$iv = it.getPlayerUUIDs();
            CollectionsKt.addAll(destination$iv$iv, list$iv$iv);
         }

         config = (Iterable & List)destination$iv$iv;
         $i$f$flatMap = 0;
         destination$iv$iv = new ArrayList();
         $i$f$flatMapTo = 0;
         int $i$f$forEach = 0;

         for (Object element$iv$iv$iv : config) {
            int $i$a$_forEach_CollectionsKt___CollectionsKt$mapNotNullTo$1$iv$iv = 0;
            UUID it = (UUID)element$iv$iv$iv;
            int $i$a$_mapNotNull_TrainerDropHandler$handle$winners$2 = 0;
            net.minecraft.server.level.ServerPlayer var10000 = PlayerExtensionsKt.getPlayer(it);
            if (var10000 != null) {
               Object it$iv$iv = var10000;
               int $i$a$_let_CollectionsKt___CollectionsKt$mapNotNullTo$1$1$iv$iv = 0;
               destination$iv$iv.add(it$iv$iv);
            }
         }

         List<net.minecraft.server.level.ServerPlayer> winners = (List<net.minecraft.server.level.ServerPlayer>)destination$iv$iv;
         if (!winners.isEmpty()) {
            UtilsConfig configx = ServerUtils.INSTANCE.getConfig();
            Iterable $this$map$iv = configx.getBossTrainerTypeIds();
            int $i$f$map = 0;
            var destination$iv$ivx = new ArrayList(CollectionsKt.collectionSizeOrDefault($this$map$iv, 10));
            $i$f$forEach = 0;

            for (Object item$iv$iv : $this$map$iv) {
               String it = (String)item$iv$iv;
               int $i$a$_map_TrainerDropHandler$handle$bossTypes$1 = 0;
               String var44 = it.toLowerCase(Locale.ROOT);
               Intrinsics.checkNotNullExpressionValue(var44, "toLowerCase(...)");
               destination$iv$ivx.add(var44);
            }

            Set bossTypes = CollectionsKt.toSet((Iterable & List)destination$iv$ivx);

            for (String typeId : defeatedTypes) {
               String var10001 = typeId.toLowerCase(Locale.ROOT);
               Intrinsics.checkNotNullExpressionValue(var10001, "toLowerCase(...)");
               boolean isBoss = bossTypes.contains(var10001);
               int count = isBoss
                  ? configx.getBossDropCount()
                  : (ThreadLocalRandom.current().nextDouble() * 100.0 < configx.getTrainerDropChancePercent() ? configx.getNormalDropCount() : 0);
               if (count > 0) {
                  for (net.minecraft.server.level.ServerPlayer player : (Iterable<net.minecraft.server.level.ServerPlayer>)(Iterable<?>)(winners)) {
                     Util.INSTANCE.giveStack(player, new net.minecraft.world.item.ItemStack((net.minecraft.world.level.ItemLike)ModItems.INSTANCE.getARCEUS_WISH(), count));
                     player.sendSystemMessage((net.minecraft.network.chat.Component)net.minecraft.network.chat.Component.translatable("message.cobbleserverutils.wish_drop").withStyle(net.minecraft.ChatFormatting.GOLD));
                  }
               }
            }
         }
      }
   }

   private static final boolean rctLoaded_delegate$lambda$0() {
      return PlatformLoader.getInstance().isModLoaded("rctmod");
   }

   private static final Unit register$lambda$0(BattleVictoryEvent event) {
      Intrinsics.checkNotNullParameter(event, "event");
      if (!INSTANCE.getRctLoaded()) {
         return Unit.INSTANCE;
      } else {
         INSTANCE.handle(event);
         return Unit.INSTANCE;
      }
   }
}
