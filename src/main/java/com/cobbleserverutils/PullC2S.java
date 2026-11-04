package com.cobbleserverutils;

import java.util.List;
import kotlin.Metadata;
import kotlin.jvm.internal.DefaultConstructorMarker;
import kotlin.jvm.internal.Intrinsics;
import kotlin.jvm.internal.SourceDebugExtension;
import org.jetbrains.annotations.NotNull;

public final class PullC2S implements net.minecraft.network.protocol.common.custom.CustomPacketPayload {
   @NotNull
   public static final PullC2S.Companion Companion = new PullC2S.Companion(null);
   @NotNull
   private final PaymentType payment;
   private final int count;
   @NotNull
   private static final net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type<PullC2S> TYPE = new net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type(Ids.INSTANCE.getPULL());
   @NotNull
   private static final net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, PullC2S> CODEC;

   public PullC2S(@NotNull PaymentType payment, int count) {
      Intrinsics.checkNotNullParameter(payment, "payment");
      this.payment = payment;
      this.count = count;
   }

   @NotNull
   public final PaymentType getPayment() {
      return this.payment;
   }

   public final int getCount() {
      return this.count;
   }

   @NotNull
   public net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type<PullC2S> type() {
      return TYPE;
   }

   private final void write(net.minecraft.network.RegistryFriendlyByteBuf buf) {
      buf.writeVarInt(this.payment.ordinal());
      buf.writeVarInt(this.count);
   }

   private static final PullC2S CODEC$lambda$0(net.minecraft.network.RegistryFriendlyByteBuf buf) {
      List var1 = (List)PaymentType.getEntries();
      int var2 = buf.readVarInt();
      Object var10000;
      if (0 <= var2 ? var2 < var1.size() : false) {
         var10000 = var1.get(var2);
      } else {
         int $i$a$_getOrElse_PullC2S$Companion$CODEC$2$1 = 0;
         var10000 = PaymentType.WISH;
      }

      var10000 = (PaymentType)var10000;
      int var5 = buf.readVarInt();
      PaymentType var6 = (PaymentType)var10000;
      return new PullC2S(var6, var5);
   }

   static {
      net.minecraft.network.codec.StreamCodec var10000 = net.minecraft.network.codec.StreamCodec.ofMember(PullC2S::write, PullC2S::CODEC$lambda$0);
      Intrinsics.checkNotNullExpressionValue(var10000, "ofMember(...)");
      CODEC = var10000;
   }

   @Metadata(
      mv = {2, 2, 0},
      k = 1,
      xi = 48,
      d1 = "\u0000$\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0002\b\u0002\n\u0002\u0018\u0002\n\u0002\u0018\u0002\n\u0002\b\u0004\n\u0002\u0018\u0002\n\u0002\u0018\u0002\n\u0002\b\u0005\b\u0086\u0003\u0018\u00002\u00020\u0001B\t\b\u0002Â¢\u0006\u0004\b\u0002\u0010\u0003R\u001d\u0010\u0006\u001a\b\u0012\u0004\u0012\u00020\u00050\u00048\u0006Â¢\u0006\f\n\u0004\b\u0006\u0010\u0007\u001a\u0004\b\b\u0010\tR#\u0010\f\u001a\u000e\u0012\u0004\u0012\u00020\u000b\u0012\u0004\u0012\u00020\u00050\n8\u0006Â¢\u0006\f\n\u0004\b\f\u0010\r\u001a\u0004\b\u000e\u0010\u000fÂ¨\u0006\u0010",
      d2 = {
            "Lcom/cobbleserverutils/PullC2S$Companion;",
            "",
            "<init>",
            "()V",
            "Lnet/minecraft/network/protocol/common/custom/CustomPacketPayload$Type;",
            "Lcom/cobbleserverutils/PullC2S;",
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
      public final net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type<PullC2S> getTYPE() {
         return PullC2S.TYPE;
      }

      @NotNull
      public final net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, PullC2S> getCODEC() {
         return PullC2S.CODEC;
      }

      // $VF: synthetic method
      public Companion(DefaultConstructorMarker $constructor_marker) {
         this();
      }
   }
}
