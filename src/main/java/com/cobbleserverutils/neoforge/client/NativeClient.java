package com.cobbleserverutils.neoforge.client;

import com.cobbleserverutils.neoforge.*;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.world.item.Item;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.extensions.common.*;

/** Discovered only on the physical client. Dedicated servers never link the renderer classes. */
@EventBusSubscriber(modid = CobbleGachaNeoForge.ID, value = Dist.CLIENT)
public final class NativeClient {
    @SubscribeEvent public static void machineNetworking(net.neoforged.fml.event.lifecycle.FMLClientSetupEvent event) {
        event.enqueueWork(()->{
            com.cobbleserverutils.platform.client.message.v1.ClientReceiveMessageEvents.ALLOW_GAME.register((message,overlay)->com.cobbleserverutils.client.GachaOptions.shows(message));
            com.cobbleserverutils.machine.MachineWire.clientReply=com.cobbleserverutils.machine.client.MachineScreen::receive;
            com.cobbleserverutils.machine.client.MachineScreen.sender=r->net.neoforged.neoforge.network.PacketDistributor.sendToServer(new com.cobbleserverutils.machine.MachineWire.Action(com.cobbleserverutils.machine.MachineWire.JSON.toJson(r)));
        });
    }
    @SubscribeEvent
    public static void machines(net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(NativeMachines.TYPE.get(), com.cobbleserverutils.machine.client.MachineRenderer::new);
    }
    @SubscribeEvent
    public static void models(ModelEvent.RegisterAdditional event) {
        for (String name : WishMotion.PARTS) event.register(ModelResourceLocation.standalone(NativeItems.id("item/wish_motion/" + name)));
    }
    @SubscribeEvent
    public static void extensions(RegisterClientExtensionsEvent event) {
        event.registerItem(new IClientItemExtensions() {
            private NativeWishRenderer renderer;
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) renderer = new NativeWishRenderer();
                return renderer;
            }
        }, NativeItems.WISHES.values().stream().map(holder -> holder.get()).toArray(Item[]::new));
    }
    @SubscribeEvent
    public static void colors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, index) -> {
            var kind = NativeItems.kind(stack);
            return 0xff000000 | (kind == null ? 0xffffff : kind.color);
        }, NativeItems.WISHES.values().stream().map(holder -> holder.get()).toArray(Item[]::new));
    }
    private NativeClient() {}
}
