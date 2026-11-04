package com.cobbleserverutils.loot;
import net.minecraft.*;
public record LootRequest55(String json) implements net.minecraft.network.protocol.common.custom.CustomPacketPayload {
 public static final net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type<LootRequest55> TYPE=new net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type<>(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("cobbleserverutils","loot_request55"));
 public static final net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf,LootRequest55> CODEC=net.minecraft.network.codec.StreamCodec.ofMember((v,b)->b.writeUtf(v.json()),b->new LootRequest55(b.readUtf()));
 public net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type<LootRequest55> type(){return TYPE;}
}
