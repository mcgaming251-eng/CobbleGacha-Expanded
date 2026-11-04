package com.cobbleserverutils.economy;
import net.minecraft.*;
public record PityRequest28(String json) implements net.minecraft.network.protocol.common.custom.CustomPacketPayload {
 public static final net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type<PityRequest28> TYPE=new net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type<>(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("cobbleserverutils","pity28"));
 public static final net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf,PityRequest28> CODEC=net.minecraft.network.codec.StreamCodec.ofMember((v,b)->b.writeUtf(v.json()),b->new PityRequest28(b.readUtf()));
 public net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type<PityRequest28> type(){return TYPE;}
}
