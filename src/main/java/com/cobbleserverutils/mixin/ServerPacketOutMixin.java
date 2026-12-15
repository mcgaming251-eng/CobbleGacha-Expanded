package com.cobbleserverutils.mixin;

import com.cobbleserverutils.machine.PacketWatch;
import net.minecraft.network.PacketSendListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.server.network.ServerCommonPacketListenerImpl;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerCommonPacketListenerImpl.class)
abstract class ServerPacketOutMixin {
    @Inject(method = "send(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketSendListener;)V", at = @At("HEAD"), remap = false)
    private void cobblegacha$answer(Packet<?> packet, PacketSendListener listener, CallbackInfo callback) {
        if (packet instanceof ClientboundCustomPayloadPacket custom && (Object) this instanceof ServerGamePacketListenerImpl game)
            PacketWatch.answer(game.player, custom.payload());
    }
}
