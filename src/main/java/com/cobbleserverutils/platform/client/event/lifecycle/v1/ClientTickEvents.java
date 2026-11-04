package com.cobbleserverutils.platform.client.event.lifecycle.v1;
import net.minecraft.client.Minecraft;import com.cobbleserverutils.platform.event.Event;
public final class ClientTickEvents{public interface EndTick{void onEndTick(Minecraft client);}public static final Event<EndTick> END_CLIENT_TICK=new Event<>(EndTick.class);}