package com.cobbleserverutils.platform.event.lifecycle.v1;
import com.cobbleserverutils.platform.event.Event;import net.minecraft.server.MinecraftServer;
public final class ServerTickEvents{public interface EndTick{void onEndTick(MinecraftServer server);}public static final Event<EndTick> END_SERVER_TICK=new Event<>(EndTick.class);}