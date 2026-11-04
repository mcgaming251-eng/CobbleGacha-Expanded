package com.cobbleserverutils.neoforge;
import com.cobbleserverutils.*;import com.cobbleserverutils.economy.*;import com.cobbleserverutils.quest.*;import net.neoforged.bus.api.SubscribeEvent;import net.neoforged.fml.common.EventBusSubscriber;import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
@EventBusSubscriber(modid=CobbleGachaNeoForge.ID)
public final class NativeBootstrap {
 private static boolean initialized;
 public static synchronized void initialize(){if(initialized)return;initialized=true;NativeEvents.install();ServerUtils.INSTANCE.onInitialize();new Economy67().onInitialize();new QuestBootstrap().onInitialize();}
 @SubscribeEvent public static void common(FMLCommonSetupEvent event){event.enqueueWork(NativeBootstrap::initialize);}
 @SubscribeEvent public static void packets(RegisterPayloadHandlersEvent event){initialize();com.cobbleserverutils.platform.networking.v1.PayloadTypeRegistry.registerNative(event);}
}
