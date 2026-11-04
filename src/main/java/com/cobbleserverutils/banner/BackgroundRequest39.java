package com.cobbleserverutils.banner;
import net.minecraft.*;
public record BackgroundRequest39(String json) implements net.minecraft.network.protocol.common.custom.CustomPacketPayload {
    public static final net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type<BackgroundRequest39> TYPE = new net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type<>(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("cobbleserverutils","background_request39"));
    public static final net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf,BackgroundRequest39> CODEC = net.minecraft.network.codec.StreamCodec.ofMember((value,buffer)->buffer.writeUtf(value.json(),30000),buffer->new BackgroundRequest39(buffer.readUtf(30000)));
    public net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type<BackgroundRequest39> type() { return TYPE; }
}
