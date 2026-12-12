package com.cobbleserverutils.machine.fabric;

import com.cobbleserverutils.machine.MachineEntity;
import com.cobbleserverutils.machine.client.MachineRenderer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;

public final class FabricMachineClient implements ClientModInitializer {
    @Override public void onInitializeClient() { com.cobbleserverutils.machine.client.MachineScreen.sender=r->net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new com.cobbleserverutils.machine.MachineWire.Action(com.cobbleserverutils.machine.MachineWire.JSON.toJson(r)));
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(com.cobbleserverutils.machine.MachineWire.Reply.TYPE,(packet,context)->context.client().execute(()->com.cobbleserverutils.machine.client.MachineScreen.receive(packet.json())));
        BlockEntityRendererRegistry.register(MachineEntity.TYPE, MachineRenderer::new); }
}
