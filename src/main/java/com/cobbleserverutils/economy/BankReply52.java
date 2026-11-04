package com.cobbleserverutils.economy;
import net.minecraft.*;
public record BankReply52(String json) implements net.minecraft.network.protocol.common.custom.CustomPacketPayload {
 public static final net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type<BankReply52> TYPE=new net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type<>(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("cobbleserverutils","bank_reply52"));
 public static final net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf,BankReply52> CODEC=net.minecraft.network.codec.StreamCodec.ofMember((v,b)->b.writeUtf(v.json()),b->new BankReply52(b.readUtf()));
 public net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type<BankReply52> type(){return TYPE;}
}
