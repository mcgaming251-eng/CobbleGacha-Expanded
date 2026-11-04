package com.cobbleserverutils.banner;

import com.cobbleserverutils.Ids;
public final class BannerEditorC2S implements net.minecraft.network.protocol.common.custom.CustomPacketPayload {
   public static final net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type<BannerEditorC2S> TYPE = new net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type(Ids.INSTANCE.of("banner_editor_action"));
   public static final net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, BannerEditorC2S> CODEC = net.minecraft.network.codec.StreamCodec.ofMember((var0, var1) -> var0.write(var1), BannerEditorC2S::read);
   private final String data;

   public BannerEditorC2S(String var1) {
      this.data = var1 == null ? "" : var1;
   }

   public String getData() {
      return this.data;
   }

   public net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type<BannerEditorC2S> type() {
      return TYPE;
   }

   private void write(net.minecraft.network.RegistryFriendlyByteBuf var1) {
      var1.writeUtf(this.data);
   }

   private static BannerEditorC2S read(net.minecraft.network.RegistryFriendlyByteBuf var0) {
      return new BannerEditorC2S(var0.readUtf());
   }
}
