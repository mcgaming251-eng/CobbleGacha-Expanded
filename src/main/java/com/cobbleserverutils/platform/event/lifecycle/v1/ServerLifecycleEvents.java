package com.cobbleserverutils.platform.event.lifecycle.v1;
import com.cobbleserverutils.platform.event.Event;import net.minecraft.server.MinecraftServer;import net.minecraft.server.packs.resources.ResourceManager;
public final class ServerLifecycleEvents {
 public interface ServerStarted{void onServerStarted(MinecraftServer server);}public interface ServerStopped{void onServerStopped(MinecraftServer server);}
 public interface StartDataPackReload{void startDataPackReload(MinecraftServer server,ResourceManager resources);}public interface EndDataPackReload{void endDataPackReload(MinecraftServer server,ResourceManager resources,boolean success);}
 public static final Event<ServerStarted> SERVER_STARTED=new Event<>(ServerStarted.class);public static final Event<ServerStopped> SERVER_STOPPED=new Event<>(ServerStopped.class);
 public static final Event<StartDataPackReload> START_DATA_PACK_RELOAD=new Event<>(StartDataPackReload.class);public static final Event<EndDataPackReload> END_DATA_PACK_RELOAD=new Event<>(EndDataPackReload.class);
}