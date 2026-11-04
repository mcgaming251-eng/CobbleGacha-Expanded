package com.cobbleserverutils;

import java.util.ArrayList;
import java.util.List;
import kotlin.Metadata;
import kotlin.Pair;
import kotlin.TuplesKt;
import kotlin.jvm.internal.DefaultConstructorMarker;
import kotlin.jvm.internal.Intrinsics;
import kotlin.jvm.internal.SourceDebugExtension;
import org.jetbrains.annotations.NotNull;

public final class PullResultS2C implements net.minecraft.network.protocol.common.custom.CustomPacketPayload {
   @NotNull
   public static final PullResultS2C.Companion Companion = new PullResultS2C.Companion(null);
   private final boolean success;
   @NotNull
   private final String failureKey;
   @NotNull
   private final List<Pair<Integer, String>> results;
   @NotNull
   private static final net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type<PullResultS2C> TYPE = new net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type(Ids.INSTANCE.getPULL_RESULT());
   @NotNull
   private static final net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, PullResultS2C> CODEC;

   public PullResultS2C(boolean success, @NotNull String failureKey, @NotNull List<Pair<Integer, String>> results) {
      Intrinsics.checkNotNullParameter(failureKey, "failureKey");
      Intrinsics.checkNotNullParameter(results, "results");
      this.success = success;
      this.failureKey = failureKey;
      this.results = results;
   }

   public final boolean getSuccess() {
      return this.success;
   }

   @NotNull
   public final String getFailureKey() {
      return this.failureKey;
   }

   @NotNull
   public final List<Pair<Integer, String>> getResults() {
      return this.results;
   }

   @NotNull
   public net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type<PullResultS2C> type() {
      return TYPE;
   }

   private final void write(net.minecraft.network.RegistryFriendlyByteBuf buf) {
      buf.writeBoolean(this.success);
      buf.writeUtf(this.failureKey);
      buf.writeVarInt(this.results.size());

      for (Pair r : this.results) {
         buf.writeVarInt(((Number)r.getFirst()).intValue());
         buf.writeUtf((String)r.getSecond());
      }
   }

   private static final PullResultS2C CODEC$lambda$0(net.minecraft.network.RegistryFriendlyByteBuf buf) {
      boolean success = buf.readBoolean();
      String failureKey = buf.readUtf();
      int n = buf.readVarInt();
      ArrayList results = new ArrayList(n);

      for (int var5 = 0; var5 < n; var5++) {
         int $i$a$_repeat_PullResultS2C$Companion$CODEC$2$1 = 0;
         results.add(TuplesKt.to(buf.readVarInt(), buf.readUtf()));
      }

      Intrinsics.checkNotNull(failureKey);
      return new PullResultS2C(success, failureKey, results);
   }

   static {
      net.minecraft.network.codec.StreamCodec var10000 = net.minecraft.network.codec.StreamCodec.ofMember(PullResultS2C::write, PullResultS2C::CODEC$lambda$0);
      Intrinsics.checkNotNullExpressionValue(var10000, "ofMember(...)");
      CODEC = var10000;
   }

   @Metadata(
      mv = {2, 2, 0},
      k = 1,
      xi = 48,
      d1 = "\u0000$\n\u0002\u0018\u0002\n\u0002\u0010\u0000\n\u0002\b\u0002\n\u0002\u0018\u0002\n\u0002\u0018\u0002\n\u0002\b\u0004\n\u0002\u0018\u0002\n\u0002\u0018\u0002\n\u0002\b\u0005\b\u0086\u0003\u0018\u00002\u00020\u0001B\t\b\u0002Â¢\u0006\u0004\b\u0002\u0010\u0003R\u001d\u0010\u0006\u001a\b\u0012\u0004\u0012\u00020\u00050\u00048\u0006Â¢\u0006\f\n\u0004\b\u0006\u0010\u0007\u001a\u0004\b\b\u0010\tR#\u0010\f\u001a\u000e\u0012\u0004\u0012\u00020\u000b\u0012\u0004\u0012\u00020\u00050\n8\u0006Â¢\u0006\f\n\u0004\b\f\u0010\r\u001a\u0004\b\u000e\u0010\u000fÂ¨\u0006\u0010",
      d2 = {
            "Lcom/cobbleserverutils/PullResultS2C$Companion;",
            "",
            "<init>",
            "()V",
            "Lnet/minecraft/network/protocol/common/custom/CustomPacketPayload$Type;",
            "Lcom/cobbleserverutils/PullResultS2C;",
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
      public final net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type<PullResultS2C> getTYPE() {
         return PullResultS2C.TYPE;
      }

      @NotNull
      public final net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, PullResultS2C> getCODEC() {
         return PullResultS2C.CODEC;
      }

      // $VF: synthetic method
      public Companion(DefaultConstructorMarker $constructor_marker) {
         this();
      }
   }
}
