package com.cobbleserverutils.mixin;

import com.cobbleserverutils.machine.PacketWatch;
import net.minecraft.network.Connection;
import net.minecraft.network.PacketListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The one place every packet from a player passes on both loaders, before any handler. */
@Mixin(Connection.class)
abstract class ServerPacketInMixin {
    @Inject(method = "genericsFtw", at = @At("HEAD"), cancellable = true, remap = false)
    private static void cobblegacha$receive(Packet<?> packet, PacketListener listener, CallbackInfo callback) {
        if (packet instanceof ServerboundCustomPayloadPacket custom && listener instanceof ServerGamePacketListenerImpl game
                && !PacketWatch.receive(game.player, custom.payload())) callback.cancel();
    }
}
