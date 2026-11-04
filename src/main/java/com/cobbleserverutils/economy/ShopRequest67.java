package com.cobbleserverutils.economy;
import net.minecraft.*;
public record ShopRequest67(String json) implements net.minecraft.network.protocol.common.custom.CustomPacketPayload {
    public static final net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type<ShopRequest67> TYPE=new net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type<>(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("cobbleserverutils","shop_action67"));
    public static final net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf,ShopRequest67> CODEC=net.minecraft.network.codec.StreamCodec.ofMember((v,b)->b.writeUtf(v.json()),b->new ShopRequest67(b.readUtf()));
    public net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type<ShopRequest67> type(){return TYPE;}
}

