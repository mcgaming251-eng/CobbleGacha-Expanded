package com.cobbleserverutils.banner;

import com.cobbleserverutils.Ids;
public final class BannerPoolS2C implements net.minecraft.network.protocol.common.custom.CustomPacketPayload {
   public static final net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type<BannerPoolS2C> TYPE = new net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type(Ids.INSTANCE.of("banner_pool_sync"));
   public static final net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, BannerPoolS2C> CODEC = net.minecraft.network.codec.StreamCodec.ofMember((var0, var1) -> var0.write(var1), BannerPoolS2C::read);
   private final String data;

   public BannerPoolS2C(String var1) {
      this.data = var1 == null ? "" : var1;
   }

   public String getData() {
      return this.data;
   }

   public net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type<BannerPoolS2C> type() {
      return TYPE;
   }

   private void write(net.minecraft.network.RegistryFriendlyByteBuf var1) {
      var1.writeUtf(this.data);
   }

   private static BannerPoolS2C read(net.minecraft.network.RegistryFriendlyByteBuf var0) {
      return new BannerPoolS2C(var0.readUtf());
   }
}
