package com.cobbleserverutils.economy;
import net.minecraft.*;
public record ShopState67(String json) implements net.minecraft.network.protocol.common.custom.CustomPacketPayload {
    public static final net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type<ShopState67> TYPE=new net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type<>(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("cobbleserverutils","shop_state67"));
    public static final net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf,ShopState67> CODEC=net.minecraft.network.codec.StreamCodec.ofMember((v,b)->b.writeUtf(v.json()),b->new ShopState67(b.readUtf()));
    public net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type<ShopState67> type(){return TYPE;}
}

