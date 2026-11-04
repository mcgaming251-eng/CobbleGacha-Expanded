package com.cobbleserverutils;

import kotlin.Metadata;
import kotlin.jvm.internal.DefaultConstructorMarker;
import kotlin.jvm.internal.Intrinsics;
import org.jetbrains.annotations.NotNull;

public final class DailyResultS2C implements net.minecraft.network.protocol.common.custom.CustomPacketPayload {
   @NotNull
   public static final DailyResultS2C.Companion Companion = new DailyResultS2C.Companion(null);
   private final boolean success;
   @NotNull
   private final String rewardText;
   private final int streak;
   private final boolean milestone;
   @NotNull
   private final String bonusText;
   @NotNull
   private static final net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type<DailyResultS2C> TYPE = new net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type(Ids.INSTANCE.getDAILY_RESULT());
   @NotNull
   private static final net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, DailyResultS2C> CODEC;

   public DailyResultS2C(boolean success, @NotNull String rewardText, int streak, boolean milestone, @NotNull String bonusText) {
      Intrinsics.checkNotNullParameter(rewardText, "rewardText");
      Intrinsics.checkNotNullParameter(bonusText, "bonusText");
      this.success = success;
      this.rewardText = rewardText;
      this.streak = streak;
      this.milestone = milestone;
      this.bonusText = bonusText;
   }

   public final boolean getSuccess() {
      return this.success;
   }

   @NotNull
   public final String getRewardText() {
      return this.rewardText;
   }

   public final int getStreak() {
      return this.streak;
   }

   public final boolean getMilestone() {
      return this.milestone;
   }

   @NotNull
   public final String getBonusText() {
      return this.bonusText;
   }

   @NotNull
   public net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type<DailyResultS2C> type() {
      return TYPE;
   }

   private final void write(net.minecraft.network.RegistryFriendlyByteBuf buf) {
      buf.writeBoolean(this.success);
      buf.writeUtf(this.rewardText);
      buf.writeVarInt(this.streak);
      buf.writeBoolean(this.milestone);
      buf.writeUtf(this.bonusText);
   }

   private static final DailyResultS2C CODEC$lambda$0(net.minecraft.network.RegistryFriendlyByteBuf buf) {
      boolean var10002 = buf.readBoolean();
      String var10003 = buf.readUtf();
      Intrinsics.checkNotNullExpressionValue(var10003, "readUtf(...)");
      int var10004 = buf.readVarInt();
      boolean var10005 = buf.readBoolean();
      String var10006 = buf.readUtf();
      Intrinsics.checkNotNullExpressionValue(var10006, "readUtf(...)");
      return new DailyResultS2C(var10002, var10003, var10004, var10005, var10006);
   }

   static {
      net.minecraft.network.codec.StreamCodec var10000 = net.minecraft.network.codec.StreamCodec.ofMember(DailyResultS2C::write, DailyResultS2C::CODEC$lambda$0);
      Intrinsics.checkNotNullExpressionValue(var10000, "ofMember(...)");
      CODEC = var10000;
   }

   @Metadata(
      mv = {2, 2, 0},
      k = 1,
      xi = 48,
      d1 = "\u0000$\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0002\b\u0002\n\u0002\u0018\u0002\n\u0002\u0018\u0002\n\u0002\b\u0004\n\u0002\u0018\u0002\n\u0002\u0018\u0002\n\u0002\b\u0005\b\u0086\u0003\u0018\u00002\u00020\u0001B\t\b\u0002Â¢\u0006\u0004\b\u0002\u0010\u0003R\u001d\u0010\u0006\u001a\b\u0012\u0004\u0012\u00020\u00050\u00048\u0006Â¢\u0006\f\n\u0004\b\u0006\u0010\u0007\u001a\u0004\b\b\u0010\tR#\u0010\f\u001a\u000e\u0012\u0004\u0012\u00020\u000b\u0012\u0004\u0012\u00020\u00050\n8\u0006Â¢\u0006\f\n\u0004\b\f\u0010\r\u001a\u0004\b\u000e\u0010\u000fÂ¨\u0006\u0010",
      d2 = {
            "Lcom/cobbleserverutils/DailyResultS2C$Companion;",
            "",
            "<init>",
            "()V",
            "Lnet/minecraft/network/protocol/common/custom/CustomPacketPayload$Type;",
            "Lcom/cobbleserverutils/DailyResultS2C;",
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
      public final net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type<DailyResultS2C> getTYPE() {
         return DailyResultS2C.TYPE;
      }

      @NotNull
      public final net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, DailyResultS2C> getCODEC() {
         return DailyResultS2C.CODEC;
      }

      // $VF: synthetic method
      public Companion(DefaultConstructorMarker $constructor_marker) {
         this();
      }
   }
}
