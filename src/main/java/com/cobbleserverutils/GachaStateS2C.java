package com.cobbleserverutils;

import java.util.ArrayList;
import java.util.List;
import kotlin.Metadata;
import kotlin.jvm.internal.DefaultConstructorMarker;
import kotlin.jvm.internal.Intrinsics;
import kotlin.jvm.internal.SourceDebugExtension;
import org.jetbrains.annotations.NotNull;

public final class GachaStateS2C implements net.minecraft.network.protocol.common.custom.CustomPacketPayload {
   @NotNull
   public static final GachaStateS2C.Companion Companion = new GachaStateS2C.Companion(null);
   @NotNull
   private final String money;
   private final int wishes;
   private final long gachaCooldownMs;
   private final boolean dailyReady;
   private final long dailyTimerMs;
   private final int streak;
   private final int pityEpic;
   private final int pityEpicMax;
   private final int pityUltra;
   private final int pityUltraMax;
   private final int pityLegendary;
   private final int pityLegendaryMax;
   private final double chanceCommon;
   private final double chanceRare;
   private final double chanceEpic;
   private final double chanceUltra;
   private final double chanceLegendary;
   private final long costMoney;
   private final int costWishes;
   private final int pokemonLevel;
   private final int multiPullCount;
   private final long totalPulls;
   private final long totalCommon;
   private final long totalRare;
   private final long totalEpic;
   private final long totalUltra;
   private final long totalLegendary;
   @NotNull
   private final List<HistoryDto> history;
   @NotNull
   private static final net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type<GachaStateS2C> TYPE = new net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type(Ids.INSTANCE.getSTATE());
   @NotNull
   private static final net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, GachaStateS2C> CODEC;

   public GachaStateS2C(
      @NotNull String money,
      int wishes,
      long gachaCooldownMs,
      boolean dailyReady,
      long dailyTimerMs,
      int streak,
      int pityEpic,
      int pityEpicMax,
      int pityUltra,
      int pityUltraMax,
      int pityLegendary,
      int pityLegendaryMax,
      double chanceCommon,
      double chanceRare,
      double chanceEpic,
      double chanceUltra,
      double chanceLegendary,
      long costMoney,
      int costWishes,
      int pokemonLevel,
      int multiPullCount,
      long totalPulls,
      long totalCommon,
      long totalRare,
      long totalEpic,
      long totalUltra,
      long totalLegendary,
      @NotNull List<HistoryDto> history
   ) {
      Intrinsics.checkNotNullParameter(money, "money");
      Intrinsics.checkNotNullParameter(history, "history");
      this.money = money;
      this.wishes = wishes;
      this.gachaCooldownMs = gachaCooldownMs;
      this.dailyReady = dailyReady;
      this.dailyTimerMs = dailyTimerMs;
      this.streak = streak;
      this.pityEpic = pityEpic;
      this.pityEpicMax = pityEpicMax;
      this.pityUltra = pityUltra;
      this.pityUltraMax = pityUltraMax;
      this.pityLegendary = pityLegendary;
      this.pityLegendaryMax = pityLegendaryMax;
      this.chanceCommon = chanceCommon;
      this.chanceRare = chanceRare;
      this.chanceEpic = chanceEpic;
      this.chanceUltra = chanceUltra;
      this.chanceLegendary = chanceLegendary;
      this.costMoney = costMoney;
      this.costWishes = costWishes;
      this.pokemonLevel = pokemonLevel;
      this.multiPullCount = multiPullCount;
      this.totalPulls = totalPulls;
      this.totalCommon = totalCommon;
      this.totalRare = totalRare;
      this.totalEpic = totalEpic;
      this.totalUltra = totalUltra;
      this.totalLegendary = totalLegendary;
      this.history = history;
   }

   @NotNull
   public final String getMoney() {
      return this.money;
   }

   public final int getWishes() {
      return this.wishes;
   }

   public final long getGachaCooldownMs() {
      return this.gachaCooldownMs;
   }

   public final boolean getDailyReady() {
      return this.dailyReady;
   }

   public final long getDailyTimerMs() {
      return this.dailyTimerMs;
   }

   public final int getStreak() {
      return this.streak;
   }

   public final int getPityEpic() {
      return this.pityEpic;
   }

   public final int getPityEpicMax() {
      return this.pityEpicMax;
   }

   public final int getPityUltra() {
      return this.pityUltra;
   }

   public final int getPityUltraMax() {
      return this.pityUltraMax;
   }

   public final int getPityLegendary() {
      return this.pityLegendary;
   }

   public final int getPityLegendaryMax() {
      return this.pityLegendaryMax;
   }

   public final double getChanceCommon() {
      return this.chanceCommon;
   }

   public final double getChanceRare() {
      return this.chanceRare;
   }

   public final double getChanceEpic() {
      return this.chanceEpic;
   }

   public final double getChanceUltra() {
      return this.chanceUltra;
   }

   public final double getChanceLegendary() {
      return this.chanceLegendary;
   }

   public final long getCostMoney() {
      return this.costMoney;
   }

   public final int getCostWishes() {
      return this.costWishes;
   }

   public final int getPokemonLevel() {
      return this.pokemonLevel;
   }

   public final int getMultiPullCount() {
      return this.multiPullCount;
   }

   public final long getTotalPulls() {
      return this.totalPulls;
   }

   public final long getTotalCommon() {
      return this.totalCommon;
   }

   public final long getTotalRare() {
      return this.totalRare;
   }

   public final long getTotalEpic() {
      return this.totalEpic;
   }

   public final long getTotalUltra() {
      return this.totalUltra;
   }

   public final long getTotalLegendary() {
      return this.totalLegendary;
   }

   @NotNull
   public final List<HistoryDto> getHistory() {
      return this.history;
   }

   @NotNull
   public net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type<GachaStateS2C> type() {
      return TYPE;
   }

   private final void write(net.minecraft.network.RegistryFriendlyByteBuf buf) {
      buf.writeUtf(this.money);
      buf.writeVarInt(this.wishes);
      buf.writeLong(this.gachaCooldownMs);
      buf.writeBoolean(this.dailyReady);
      buf.writeLong(this.dailyTimerMs);
      buf.writeVarInt(this.streak);
      buf.writeVarInt(this.pityEpic);
      buf.writeVarInt(this.pityEpicMax);
      buf.writeVarInt(this.pityUltra);
      buf.writeVarInt(this.pityUltraMax);
      buf.writeVarInt(this.pityLegendary);
      buf.writeVarInt(this.pityLegendaryMax);
      buf.writeDouble(this.chanceCommon);
      buf.writeDouble(this.chanceRare);
      buf.writeDouble(this.chanceEpic);
      buf.writeDouble(this.chanceUltra);
      buf.writeDouble(this.chanceLegendary);
      buf.writeLong(this.costMoney);
      buf.writeVarInt(this.costWishes);
      buf.writeVarInt(this.pokemonLevel);
      buf.writeVarInt(this.multiPullCount);
      buf.writeLong(this.totalPulls);
      buf.writeLong(this.totalCommon);
      buf.writeLong(this.totalRare);
      buf.writeLong(this.totalEpic);
      buf.writeLong(this.totalUltra);
      buf.writeLong(this.totalLegendary);
      buf.writeVarInt(this.history.size());

      for (HistoryDto h : this.history) {
         buf.writeLong(h.getTime());
         buf.writeVarInt(h.getTierOrdinal());
         buf.writeUtf(h.getDesc());
      }
   }

   private static final GachaStateS2C CODEC$lambda$0(net.minecraft.network.RegistryFriendlyByteBuf buf) {
      String money = buf.readUtf();
      int wishes = buf.readVarInt();
      long cd = buf.readLong();
      boolean dready = buf.readBoolean();
      long dtimer = buf.readLong();
      int streak = buf.readVarInt();
      int pe = buf.readVarInt();
      int pem = buf.readVarInt();
      int pu = buf.readVarInt();
      int pum = buf.readVarInt();
      int pl = buf.readVarInt();
      int plm = buf.readVarInt();
      double cc = buf.readDouble();
      double cr = buf.readDouble();
      double ce = buf.readDouble();
      double cu = buf.readDouble();
      double cleg = buf.readDouble();
      long cm = buf.readLong();
      int cw = buf.readVarInt();
      int lvl = buf.readVarInt();
      int mpc = buf.readVarInt();
      long tp = buf.readLong();
      long tc = buf.readLong();
      long tr = buf.readLong();
      long te = buf.readLong();
      long tu = buf.readLong();
      long tl = buf.readLong();
      int n = buf.readVarInt();
      ArrayList hist = new ArrayList(n);

      for (int var44 = 0; var44 < n; var44++) {
         int $i$a$_repeat_GachaStateS2C$Companion$CODEC$2$1 = 0;
         long var10003 = buf.readLong();
         int var10004 = buf.readVarInt();
         String var10005 = buf.readUtf();
         Intrinsics.checkNotNullExpressionValue(var10005, "readUtf(...)");
         hist.add(new HistoryDto(var10003, var10004, var10005));
      }

      Intrinsics.checkNotNull(money);
      return new GachaStateS2C(
         money, wishes, cd, dready, dtimer, streak, pe, pem, pu, pum, pl, plm, cc, cr, ce, cu, cleg, cm, cw, lvl, mpc, tp, tc, tr, te, tu, tl, hist
      );
   }

   static {
      net.minecraft.network.codec.StreamCodec var10000 = net.minecraft.network.codec.StreamCodec.ofMember(GachaStateS2C::write, GachaStateS2C::CODEC$lambda$0);
      Intrinsics.checkNotNullExpressionValue(var10000, "ofMember(...)");
      CODEC = var10000;
   }

   @Metadata(
      mv = {2, 2, 0},
      k = 1,
      xi = 48,
      d1 = "\u0000$\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0002\b\u0002\n\u0002\u0018\u0002\n\u0002\u0018\u0002\n\u0002\b\u0004\n\u0002\u0018\u0002\n\u0002\u0018\u0002\n\u0002\b\u0005\b\u0086\u0003\u0018\u00002\u00020\u0001B\t\b\u0002Â¢\u0006\u0004\b\u0002\u0010\u0003R\u001d\u0010\u0006\u001a\b\u0012\u0004\u0012\u00020\u00050\u00048\u0006Â¢\u0006\f\n\u0004\b\u0006\u0010\u0007\u001a\u0004\b\b\u0010\tR#\u0010\f\u001a\u000e\u0012\u0004\u0012\u00020\u000b\u0012\u0004\u0012\u00020\u00050\n8\u0006Â¢\u0006\f\n\u0004\b\f\u0010\r\u001a\u0004\b\u000e\u0010\u000fÂ¨\u0006\u0010",
      d2 = {
            "Lcom/cobbleserverutils/GachaStateS2C$Companion;",
            "",
            "<init>",
            "()V",
            "Lnet/minecraft/network/protocol/common/custom/CustomPacketPayload$Type;",
            "Lcom/cobbleserverutils/GachaStateS2C;",
            "TYPE",
            "Lnet/minecraft/network/protocol/common/custom/CustomPacketPayload$Type;",
            "getTYPE",
            "()Lnet/minecraft/network/protocol/common/custom/CustomPacketPayload$Type;",
            "Lnet/minecraft/network/codec/StreamCodec;",
            "Lnet/minecraft/network/RegistryFriendlyByteBuf;",
            "CODEC",
            "Lnet/minecraft/network/codec/StreamCodec;",
            "getCODEC",
            "()Lnet/minecraft/network/codec/StreamCodec;",
            "GachaAndServerUtils"
      }
   )
   public static final class Companion {
      private Companion() {
      }

      @NotNull
      public final net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type<GachaStateS2C> getTYPE() {
         return GachaStateS2C.TYPE;
      }

      @NotNull
      public final net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, GachaStateS2C> getCODEC() {
         return GachaStateS2C.CODEC;
      }

      // $VF: synthetic method
      public Companion(DefaultConstructorMarker $constructor_marker) {
         this();
      }
   }
}
