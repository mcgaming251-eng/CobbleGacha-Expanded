package com.cobbleserverutils.machine.fabric;

import com.cobbleserverutils.machine.MachineEntity;
import com.cobbleserverutils.machine.client.MachineRenderer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;

public final class FabricMachineClient implements ClientModInitializer {
    @Override public void onInitializeClient() {
        net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents.ALLOW_GAME.register((message, overlay) -> com.cobbleserverutils.client.GachaOptions.shows(message));
        com.cobbleserverutils.machine.client.MachineScreen.sender=r->net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new com.cobbleserverutils.machine.MachineWire.Action(com.cobbleserverutils.machine.MachineWire.JSON.toJson(r)));
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(com.cobbleserverutils.machine.MachineWire.Reply.TYPE,(packet,context)->context.client().execute(()->com.cobbleserverutils.machine.client.MachineScreen.receive(packet.json())));
        net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback.EVENT.register((graphics, delta) -> com.cobbleserverutils.client.GogglesHud.render(graphics));
        for (var kind : com.cobbleserverutils.economy.WishKind27.values())
            net.fabricmc.fabric.api.client.rendering.v1.BuiltinItemRendererRegistry.INSTANCE.register(com.cobbleserverutils.economy.WishTypes27.item(kind),
                (stack, mode, poses, buffers, light, overlay) -> com.cobbleserverutils.client.WishModels.render(stack, poses, buffers, light, overlay));
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(client -> com.cobbleserverutils.client.BannerArt.install());
        BlockEntityRendererRegistry.register(MachineEntity.TYPE, MachineRenderer::new); }
}
