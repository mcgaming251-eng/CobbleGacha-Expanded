package com.cobbleserverutils.banner;
import net.minecraft.*;
public record BackgroundReply39(String json) implements net.minecraft.network.protocol.common.custom.CustomPacketPayload {
    public static final net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type<BackgroundReply39> TYPE = new net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type<>(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("cobbleserverutils","background_reply39"));
    public static final net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf,BackgroundReply39> CODEC = net.minecraft.network.codec.StreamCodec.ofMember((value,buffer)->buffer.writeUtf(value.json(),30000),buffer->new BackgroundReply39(buffer.readUtf(30000)));
    public net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type<BackgroundReply39> type() { return TYPE; }
}
