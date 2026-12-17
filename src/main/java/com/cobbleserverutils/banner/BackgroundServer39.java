package com.cobbleserverutils.banner;

import java.io.IOException;
import java.util.*;
import java.util.concurrent.*;
import com.cobbleserverutils.platform.event.lifecycle.v1.*;
import com.cobbleserverutils.platform.networking.v1.*;
import net.minecraft.*;
import net.minecraft.server.MinecraftServer;

/** Images travel through bounded mod packets, so no public file server is required. */
public final class BackgroundServer39 {
    private static BackgroundStore39 store;
    private static MinecraftServer activeServer;
    private static final Map<UUID,BackgroundTransfer39.Incoming> incoming=new HashMap<>();
    private static final Map<UUID,Deque<BackgroundTransfer39.Message>> outgoing=new HashMap<>();
    private static final Set<UUID> processing=new HashSet<>();
    private static final Set<UUID> downloading=new HashSet<>();
    private static final Map<UUID,Long> requests=new HashMap<>();
    private static final ExecutorService IO=Executors.newSingleThreadExecutor(r->{Thread t=new Thread(r,"CobbleGacha-background-library");t.setDaemon(true);return t;});
    private BackgroundServer39() {}
    public static void register() {
        PayloadTypeRegistry.playC2S().register(BackgroundRequest39.TYPE,BackgroundRequest39.CODEC);
        PayloadTypeRegistry.playS2C().register(BackgroundReply39.TYPE,BackgroundReply39.CODEC);
        ServerLifecycleEvents.SERVER_STARTED.register(server->{
            activeServer=server;
            try { store=new BackgroundStore39(server.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT)); }
            catch(IOException e) { store=null;System.err.println("[CobbleGacha] Background library could not open: "+e); }
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server->{store=null;activeServer=null;incoming.clear();outgoing.clear();processing.clear();downloading.clear();requests.clear();});
        ServerPlayConnectionEvents.JOIN.register((handler,sender,server)->catalog(handler.player));
        ServerPlayConnectionEvents.DISCONNECT.register((handler,server)->{
            UUID id=handler.player.getUUID();incoming.remove(id);outgoing.remove(id);processing.remove(id);downloading.remove(id);requests.remove(id);
        });
        ServerPlayNetworking.registerGlobalReceiver(BackgroundRequest39.TYPE,(packet,context)->context.server().execute(()->{
            BackgroundTransfer39.Message message=null;
            try {
                message=Backgrounds39.JSON.fromJson(packet.json(),BackgroundTransfer39.Message.class);
                if(message==null || message.op==null)throw new IOException("Invalid background request.");
                net.minecraft.server.level.ServerPlayer player=context.player();UUID playerId=player.getUUID();
                if(store==null)throw new IOException("The server background library is unavailable.");
                switch(message.op) {
                    case "LIST" -> {
                        long now=System.currentTimeMillis();if(now-requests.getOrDefault(playerId,0L)<250)return;requests.put(playerId,now);catalog(player);
                    }
                    case "GET" -> {
                        if(outgoing.containsKey(playerId)||downloading.contains(playerId))throw new IOException("Background download is busy. Try again shortly.");
                        String imageId=message.id;BackgroundStore39 current=store;downloading.add(playerId);
                        IO.execute(()->{
                            byte[] bytes=null;String failure=null;
                            try{bytes=current.bytes(imageId);}catch(IOException e){failure=e.getMessage();}
                            byte[] result=bytes;String error=failure;
                            context.server().execute(()->{
                                downloading.remove(playerId);if(store!=current||!context.server().getPlayerList().getPlayers().contains(player))return;
                                if(error!=null)error(player,imageId,error);else outgoing.put(playerId,new ArrayDeque<>(BackgroundTransfer39.chunks("IMAGE",imageId,"",result)));
                            });
                        });
                    }
                    case "UPLOAD" -> {
                        if(!player.hasPermissions(2))throw new IOException("Only server operators can upload backgrounds.");
                        if(processing.contains(playerId))throw new IOException("Your previous background is still being processed.");
                        var transfer=incoming.get(playerId);
                        if(message.offset==0){transfer=new BackgroundTransfer39.Incoming(message);incoming.put(playerId,transfer);}
                        if(transfer==null)throw new IOException("Start the image upload again.");
                        transfer.append(message);
                        if(transfer.complete()) {
                            byte[] image=transfer.finish();String name=transfer.name;incoming.remove(playerId);processing.add(playerId);
                            BackgroundStore39 current=store;
                            IO.execute(()->{
                                Backgrounds39.Image added=null;String failure=null;
                                try { added=current.add(name,image); }catch(Exception e){failure=e.getMessage();}
                                // The picture is safe by now; the portable copies are only an extra.
                                if(failure==null)try { current.export(); }catch(Exception e){System.err.println("[CobbleGacha] The background library's copies could not be written: "+e);}
                                Backgrounds39.Image result=added;String error=failure;
                                context.server().execute(()->{
                                    processing.remove(playerId);if(store!=current)return;
                                    if(error!=null){error(player,"", "The picture could not be saved: "+error);catalog(player);return;}
                                    var reply=new BackgroundTransfer39.Message();reply.op="UPLOADED";reply.id=result.id();reply.name=result.name();send(player,reply);
                                    for(var online:context.server().getPlayerList().getPlayers())catalog(online);
                                });
                            });
                        }
                    }
                    default -> throw new IOException("Unknown background request.");
                }
            } catch(Exception e) {
                UUID id=context.player().getUUID();incoming.remove(id);
                error(context.player(),message==null?"":message.id,e instanceof IOException?e.getMessage():"Invalid background request.");
            }
        }));
        ServerTickEvents.END_SERVER_TICK.register(server->{
            for(var player:server.getPlayerList().getPlayers()){
                UUID id=player.getUUID();Deque<BackgroundTransfer39.Message> queue=outgoing.get(id);
                if(queue!=null){for(int i=0;i<4&&!queue.isEmpty();i++)send(player,queue.removeFirst());if(queue.isEmpty())outgoing.remove(id);}
            }
            incoming.entrySet().removeIf(entry->System.currentTimeMillis()-entry.getValue().started>60000);
        });
    }
    public static void bannerSaved(String id){
        MinecraftServer server=activeServer;if(server==null||id==null)return;
        server.execute(()->{if(activeServer==server)for(var player:server.getPlayerList().getPlayers())com.cobbleserverutils.economy.WishTypes27.sync(player);});
    }
    public static void validateAssets(String[] payload) {
        for(String part:payload)if(part.startsWith("BACKGROUND39=")) {
            var settings=Backgrounds39.decode(part.substring(13));
            for(var view:List.of(settings.modern,settings.legacy))if(view.asset.startsWith("upload:")&&(store==null||!store.contains(view.asset.substring(7))))
                throw new IllegalArgumentException("Upload this custom image to the server before saving the banner.");
        }
    }
    private static void catalog(net.minecraft.server.level.ServerPlayer player) {
        if(store==null)return;for(var message:BackgroundTransfer39.catalog(store.catalog()))send(player,message);
    }
    private static void error(net.minecraft.server.level.ServerPlayer player,String id,String error) {var message=new BackgroundTransfer39.Message();message.op="ERROR";message.id=id;message.error=error;send(player,message);}
    private static void send(net.minecraft.server.level.ServerPlayer player,BackgroundTransfer39.Message message) {
        if(ServerPlayNetworking.canSend(player,BackgroundReply39.TYPE))ServerPlayNetworking.send(player,new BackgroundReply39(Backgrounds39.JSON.toJson(message)));
    }
}
