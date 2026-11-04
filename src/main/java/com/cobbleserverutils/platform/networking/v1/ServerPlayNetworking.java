package com.cobbleserverutils.platform.networking.v1;
import java.util.function.*;import net.minecraft.server.MinecraftServer;import net.minecraft.server.level.ServerPlayer;import net.minecraft.network.protocol.common.custom.CustomPacketPayload;import net.neoforged.neoforge.network.PacketDistributor;import net.neoforged.neoforge.network.handling.IPayloadContext;
public final class ServerPlayNetworking {public record Context(IPayloadContext nativeContext){public ServerPlayer player(){return (ServerPlayer)nativeContext.player();}public MinecraftServer server(){return player().server;}}
public static <T extends CustomPacketPayload> void registerGlobalReceiver(CustomPacketPayload.Type<T> type,BiConsumer<T,Context> handler){PayloadTypeRegistry.receiver(type,false,(p,c)->handler.accept(p,new Context(c)));}
public static boolean canSend(ServerPlayer player,CustomPacketPayload.Type<?> type){return player.connection.hasChannel(type.id());}
public static void send(ServerPlayer player,CustomPacketPayload payload){PacketDistributor.sendToPlayer(player,payload);}}
