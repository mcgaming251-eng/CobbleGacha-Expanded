package com.cobbleserverutils;

import kotlin.Metadata;
import kotlin.jvm.internal.DefaultConstructorMarker;
import kotlin.jvm.internal.Intrinsics;
import org.jetbrains.annotations.NotNull;

public final class ClaimDailyC2S implements net.minecraft.network.protocol.common.custom.CustomPacketPayload {
   @NotNull
   public static final ClaimDailyC2S.Companion Companion = new ClaimDailyC2S.Companion(null);
   @NotNull
   private static final net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type<ClaimDailyC2S> TYPE = new net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type(Ids.INSTANCE.getCLAIM_DAILY());
   @NotNull
   private static final net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, ClaimDailyC2S> CODEC;

   @NotNull
   public net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type<ClaimDailyC2S> type() {
      return TYPE;
   }

   private static final void CODEC$lambda$0(net.minecraft.network.RegistryFriendlyByteBuf var0, ClaimDailyC2S var1) {
   }

   private static final ClaimDailyC2S CODEC$lambda$1(net.minecraft.network.RegistryFriendlyByteBuf it) {
      return new ClaimDailyC2S();
   }

   static {
      net.minecraft.network.codec.StreamCodec var10000 = net.minecraft.network.codec.StreamCodec.of(ClaimDailyC2S::CODEC$lambda$0, ClaimDailyC2S::CODEC$lambda$1);
      Intrinsics.checkNotNullExpressionValue(var10000, "of(...)");
      CODEC = var10000;
   }

   @Metadata(
      mv = {2, 2, 0},
      k = 1,
      xi = 48,
      d1 = "\u0000$\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0002\b\u0002\n\u0002\u0018\u0002\n\u0002\u0018\u0002\n\u0002\b\u0004\n\u0002\u0018\u0002\n\u0002\u0018\u0002\n\u0002\b\u0005\b\u0086\u0003\u0018\u00002\u00020\u0001B\t\b\u0002Â¢\u0006\u0004\b\u0002\u0010\u0003R\u001d\u0010\u0006\u001a\b\u0012\u0004\u0012\u00020\u00050\u00048\u0006Â¢\u0006\f\n\u0004\b\u0006\u0010\u0007\u001a\u0004\b\b\u0010\tR#\u0010\f\u001a\u000e\u0012\u0004\u0012\u00020\u000b\u0012\u0004\u0012\u00020\u00050\n8\u0006Â¢\u0006\f\n\u0004\b\f\u0010\r\u001a\u0004\b\u000e\u0010\u000fÂ¨\u0006\u0010",
      d2 = {
            "Lcom/cobbleserverutils/ClaimDailyC2S$Companion;",
            "",
            "<init>",
            "()V",
            "Lnet/minecraft/network/protocol/common/custom/CustomPacketPayload$Type;",
            "Lcom/cobbleserverutils/ClaimDailyC2S;",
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
      public final net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type<ClaimDailyC2S> getTYPE() {
         return ClaimDailyC2S.TYPE;
      }

      @NotNull
      public final net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, ClaimDailyC2S> getCODEC() {
         return ClaimDailyC2S.CODEC;
      }

      // $VF: synthetic method
      public Companion(DefaultConstructorMarker $constructor_marker) {
         this();
      }
   }
}
