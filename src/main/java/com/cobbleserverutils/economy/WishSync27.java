package com.cobbleserverutils.economy;
import net.minecraft.*;
public record WishSync27(String json) implements net.minecraft.network.protocol.common.custom.CustomPacketPayload {
    public static final net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type<WishSync27> TYPE=new net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type<>(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("cobbleserverutils","wish_sync27"));
    public static final net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf,WishSync27> CODEC=net.minecraft.network.codec.StreamCodec.ofMember((v,b)->b.writeUtf(v.json(),2000000),b->new WishSync27(b.readUtf(2000000)));
    public net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type<WishSync27> type(){return TYPE;}
}
