package com.cobbleserverutils;

import com.cobbleserverutils.banner.BannerEditorServerNet;
import com.cobbleserverutils.banner.BannerPoolServerNet;
import com.cobbleserverutils.banner.BannerTestRuntime;
import com.cobbleserverutils.banner.DailyRewardSettings21;
import com.cobbleserverutils.economy.WishTypes27;
import java.util.ArrayList;
import java.util.List;
import kotlin.ResultKt;
import kotlin.TuplesKt;
import kotlin.Result.Failure;
import kotlin.collections.CollectionsKt;
import kotlin.jvm.internal.Intrinsics;
import com.cobbleserverutils.platform.networking.v1.PayloadTypeRegistry;
import com.cobbleserverutils.platform.networking.v1.ServerPlayNetworking;
import com.cobbleserverutils.platform.networking.v1.ServerPlayNetworking.Context;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.NotNull;

public final class ServerNetworking {
   @NotNull
   public static final ServerNetworking INSTANCE = new ServerNetworking();

   private ServerNetworking() {
   }

   public final void register() {
      PayloadTypeRegistry.playC2S().register(OpenGachaC2S.Companion.getTYPE(), OpenGachaC2S.Companion.getCODEC());
      PayloadTypeRegistry.playC2S().register(PullC2S.Companion.getTYPE(), PullC2S.Companion.getCODEC());
      PayloadTypeRegistry.playC2S().register(ClaimDailyC2S.Companion.getTYPE(), ClaimDailyC2S.Companion.getCODEC());
      PayloadTypeRegistry.playS2C().register(GachaStateS2C.Companion.getTYPE(), GachaStateS2C.Companion.getCODEC());
      PayloadTypeRegistry.playS2C().register(PullResultS2C.Companion.getTYPE(), PullResultS2C.Companion.getCODEC());
      PayloadTypeRegistry.playS2C().register(DailyResultS2C.Companion.getTYPE(), DailyResultS2C.Companion.getCODEC());
      ServerPlayNetworking.registerGlobalReceiver(OpenGachaC2S.Companion.getTYPE(), ServerNetworking::register$lambda$0);
      ServerPlayNetworking.registerGlobalReceiver(PullC2S.Companion.getTYPE(), ServerNetworking::register$lambda$1);
      ServerPlayNetworking.registerGlobalReceiver(ClaimDailyC2S.Companion.getTYPE(), ServerNetworking::register$lambda$2);
      BannerPoolServerNet.registerType();
      BannerEditorServerNet.register();
   }

   public final void sendState(@NotNull ServerPlayer var1) {
      Intrinsics.checkNotNullParameter(var1, "player");
      UtilsConfig var2 = ServerUtils.INSTANCE.getConfig();
      PlayerData var3 = PlayerDataStore.INSTANCE.get(var1);
      List var4 = CollectionsKt.takeLast(var3.getHistory(), Math.min(100, var2.getGachaHistorySize()));
      boolean var5 = false;
      ArrayList var6 = new ArrayList(CollectionsKt.collectionSizeOrDefault(var4, 10));
      boolean var7 = false;

      for (Object var9 : var4) {
         GachaEntry var10 = (GachaEntry)var9;
         boolean var11 = false;
         var6.add(new HistoryDto(var10.getTime(), INSTANCE.tierOrdinal(var10.getTier()), var10.getDesc()));
      }

      boolean var12 = DailyRewardSettings21.isEnabled();
      GachaStateS2C var13 = new GachaStateS2C(
         "0",
         GachaLogic.INSTANCE.countWishes(var1),
         BannerTestRuntime.encodeState(GachaLogic.INSTANCE.cooldownRemainingMillis(var3)),
         var12 && DailyLogic.INSTANCE.isReady(var3),
         var12 ? DailyLogic.INSTANCE.millisUntilReset() : -1L,
         var3.getDailyStreak(),
         var3.getPitySinceEpic(),
         var2.getPityEpicPulls(),
         var3.getPitySinceUltra(),
         var2.getPityUltraPulls(),
         var3.getPitySinceLegendary(),
         var2.getPityLegendaryPulls(),
         var2.getChanceCommonPercent(),
         var2.getChanceRarePercent(),
         var2.getChanceEpicPercent(),
         1.8,
         0.9,
         0L,
         var2.getGachaWishCostCount(),
         var2.getGachaPokemonLevel(),
         var2.getMultiPullCount(),
         var3.getTotalPulls(),
         var3.getTotalCommon(),
         var3.getTotalRare(),
         var3.getTotalEpic(),
         var3.getTotalUltra(),
         var3.getTotalLegendary(),
         var6
      );
      ServerPlayNetworking.send(var1, var13);
      BannerPoolServerNet.send(var1);
      WishTypes27.sync(var1);
   }

   private final int tierOrdinal(String var1) {
      Object var3;
      try {
         boolean var4 = false;
         var3 = GachaTier.valueOf(var1).ordinal();
      } catch (Throwable var5) {
         var3 = ResultKt.createFailure(var5);
      }

      Integer var6 = 0;
      return ((Number)(var3 instanceof Failure ? var6 : var3)).intValue();
   }

   private static final void register$lambda$0(OpenGachaC2S var0, Context var1) {
      ServerPlayer var2 = var1.player();
      var2.server.execute(() -> register$lambda$0$0(var2));
   }

   private static final void register$lambda$0$0(ServerPlayer var0) {
      ServerNetworking var1 = INSTANCE;
      Intrinsics.checkNotNull(var0);
      var1.sendState(var0);
   }

   private static final void register$lambda$1(PullC2S var0, Context var1) {
      ServerPlayer var2 = var1.player();
      var2.server.execute(() -> register$lambda$1$0(var2, var0));
   }

   private static final void register$lambda$1$0(ServerPlayer var0, PullC2S var1) {
      GachaLogic var2 = GachaLogic.INSTANCE;
      Intrinsics.checkNotNull(var0);
      PullOutcome var3 = var2.attemptPull(var0, var1.getPayment(), var1.getCount());
      boolean var4 = var3.getSuccess();
      List var5 = var3.getResults();
      String var6 = var3.getFailureKey();
      boolean var8 = false;
      ArrayList var9 = new ArrayList(CollectionsKt.collectionSizeOrDefault(var5, 10));
      boolean var10 = false;

      for (Object var12 : var5) {
         ResultEntry var13 = (ResultEntry)var12;
         boolean var14 = false;
         var9.add(TuplesKt.to(var13.getTier().ordinal(), var13.getDescription()));
      }

      ServerPlayNetworking.send(var0, new PullResultS2C(var4, var6, var9));
      INSTANCE.sendState(var0);
   }

   private static final void register$lambda$2(ClaimDailyC2S var0, Context var1) {
      ServerPlayer var2 = var1.player();
      var2.server.execute(() -> register$lambda$2$0(var2));
   }

   private static final void register$lambda$2$0(ServerPlayer var0) {
      Intrinsics.checkNotNull(var0);
      if (!DailyRewardSettings21.isEnabled()) {
         PlayerData var3 = PlayerDataStore.INSTANCE.get(var0);
         ServerPlayNetworking.send(var0, new DailyResultS2C(false, "", var3.getDailyStreak(), false, ""));
         INSTANCE.sendState(var0);
      } else {
         DailyLogic var1 = DailyLogic.INSTANCE;
         DailyResult var2 = var1.claim(var0);
         ServerPlayNetworking.send(
            var0, new DailyResultS2C(var2.getSuccess(), var2.getRewardText(), var2.getStreak(), var2.getMilestone(), var2.getBonusText())
         );
         INSTANCE.sendState(var0);
      }
   }
}
