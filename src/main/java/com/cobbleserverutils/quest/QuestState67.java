package com.cobbleserverutils.quest;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;

public record QuestState67(String json) implements CustomPacketPayload {
   public static final Type<QuestState67> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("cobbleserverutils", "quest_state67"));
   public static final StreamCodec<RegistryFriendlyByteBuf, QuestState67> CODEC = StreamCodec.ofMember(
      (var0, var1) -> var1.writeUtf(QuestWire17.pack(var0.json())), var0 -> new QuestState67(QuestWire17.unpack(var0.readUtf()))
   );

   public Type<QuestState67> type() {
      return TYPE;
   }
}
