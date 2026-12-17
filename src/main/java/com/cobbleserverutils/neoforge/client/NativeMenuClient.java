package com.cobbleserverutils.neoforge.client;
import com.cobbleserverutils.*;import com.cobbleserverutils.client.*;import com.cobbleserverutils.economy.*;import com.cobbleserverutils.quest.*;
import com.cobbleserverutils.platform.client.event.lifecycle.v1.ClientTickEvents;import com.cobbleserverutils.platform.client.networking.v1.ClientPlayConnectionEvents;import com.cobbleserverutils.platform.client.keybinding.v1.KeyBindingHelper;import com.cobbleserverutils.platform.client.item.v1.ItemTooltipCallback;import com.cobbleserverutils.platform.client.rendering.v1.*;import com.cobbleserverutils.platform.client.message.v1.ClientReceiveMessageEvents;
import net.minecraft.client.Minecraft;import net.neoforged.api.distmarker.Dist;import net.neoforged.bus.api.SubscribeEvent;import net.neoforged.fml.common.EventBusSubscriber;import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;import net.neoforged.neoforge.common.NeoForge;import net.neoforged.neoforge.client.event.*;import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
@EventBusSubscriber(modid="cobbleserverutils",value=Dist.CLIENT)
public final class NativeMenuClient {
 private static boolean initialized;
 private static void initialize(){if(initialized)return;initialized=true;ServerUtilsClient.INSTANCE.onInitializeClient();new WishClient27().onInitializeClient();new ShopClient67().onInitializeClient();new QuestClient67().onInitializeClient();var bus=NeoForge.EVENT_BUS;
 bus.addListener((ClientTickEvent.Post e)->com.cobbleserverutils.client.BannerArt.install());
 bus.addListener((ClientTickEvent.Post e)->ClientTickEvents.END_CLIENT_TICK.invoker().onEndTick(Minecraft.getInstance()));
 bus.addListener((ClientPlayerNetworkEvent.LoggingIn e)->{var mc=Minecraft.getInstance();ClientPlayConnectionEvents.JOIN.invoker().onPlayReady(mc.getConnection(),null,mc);});
 bus.addListener((ClientPlayerNetworkEvent.LoggingOut e)->{var mc=Minecraft.getInstance();ClientPlayConnectionEvents.DISCONNECT.invoker().onPlayDisconnect(mc.getConnection(),mc);});
 bus.addListener((ItemTooltipEvent e)->ItemTooltipCallback.EVENT.invoker().getTooltip(e.getItemStack(),e.getContext(),e.getFlags(),e.getToolTip()));
 bus.addListener((RenderGuiEvent.Post e)->com.cobbleserverutils.client.GogglesHud.render(e.getGuiGraphics()));
 bus.addListener((RenderGuiEvent.Post e)->HudRenderCallback.EVENT.invoker().onHudRender(e.getGuiGraphics(),e.getPartialTick()));
 bus.addListener((ClientChatReceivedEvent.System e)->{if(!ClientReceiveMessageEvents.ALLOW_GAME.invoker().allowReceiveGameMessage(e.getMessage(),e.isOverlay()))e.setCanceled(true);});
 }
 @SubscribeEvent public static void setup(FMLClientSetupEvent event){event.enqueueWork(NativeMenuClient::initialize);}
 @SubscribeEvent public static void keys(RegisterKeyMappingsEvent event){initialize();KeyBindingHelper.KEYS.forEach(event::register);}
 @SubscribeEvent public static void colors(RegisterColorHandlersEvent.Item event){initialize();ColorProviderRegistry.ITEM.handlers.forEach((item,color)->event.register(color,item));}
}
