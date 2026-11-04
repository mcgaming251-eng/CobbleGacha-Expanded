package com.cobbleserverutils.quest;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.ResourceLocation;

public record QuestRequest67(String action) implements CustomPacketPayload {
   public static final Type<QuestRequest67> TYPE = new Type(ResourceLocation.fromNamespaceAndPath("cobbleserverutils", "quest_request67"));
   public static final StreamCodec<RegistryFriendlyByteBuf, QuestRequest67> CODEC = StreamCodec.ofMember(
      (var0, var1) -> var1.writeUtf(QuestWire17.pack(var0.action())), var0 -> new QuestRequest67(QuestWire17.unpack(var0.readUtf()))
   );

   public Type<QuestRequest67> type() {
      return TYPE;
   }
}
