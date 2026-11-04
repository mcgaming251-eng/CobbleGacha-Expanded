package com.cobbleserverutils.economy;
import net.minecraft.*;
public record BankRequest52(String json) implements net.minecraft.network.protocol.common.custom.CustomPacketPayload {
 public static final net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type<BankRequest52> TYPE=new net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type<>(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("cobbleserverutils","bank_request52"));
 public static final net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf,BankRequest52> CODEC=net.minecraft.network.codec.StreamCodec.ofMember((v,b)->b.writeUtf(v.json()),b->new BankRequest52(b.readUtf()));
 public net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type<BankRequest52> type(){return TYPE;}
}
