package com.cobbleserverutils.neoforge;

import com.google.gson.Gson;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** A separately versioned native channel; a Fabric client cannot accidentally negotiate it. */
public final class NativeNetwork {
    private static final java.util.Map<ServerPlayer, Integer> LAST_READ = new java.util.WeakHashMap<>();
    private record Balances(long wishes, long solarWishes, long lunarWishes, long verdantWishes,
                            long wishstone, long wishlight, long wishprism) {
        static Balances from(com.cobbleserverutils.economy.ShopModel67.Wallet w) {
            return new Balances(w.wishes, w.solarWishes, w.lunarWishes, w.verdantWishes, w.wishstone, w.wishlight, w.wishprism);
        }
    }
    public record BankRead() implements CustomPacketPayload {
        public static final Type<BankRead> TYPE = new Type<>(NativeItems.id("native_bank_read"));
        public static final StreamCodec<RegistryFriendlyByteBuf, BankRead> CODEC = StreamCodec.unit(new BankRead());
        public Type<BankRead> type() { return TYPE; }
    }
    public record BankView(String json) implements CustomPacketPayload {
        public static final Type<BankView> TYPE = new Type<>(NativeItems.id("native_bank_view"));
        public static final StreamCodec<RegistryFriendlyByteBuf, BankView> CODEC = StreamCodec.ofMember(
            (value, buffer) -> buffer.writeUtf(value.json, 16384), buffer -> new BankView(buffer.readUtf(16384)));
        public Type<BankView> type() { return TYPE; }
    }
    public static void register(RegisterPayloadHandlersEvent event) {
        com.cobbleserverutils.machine.MachineWire.reply=(p,v)->PacketDistributor.sendToPlayer(p,new com.cobbleserverutils.machine.MachineWire.Reply(com.cobbleserverutils.machine.MachineWire.JSON.toJson(v)));
        var machines=event.registrar("machines-1");
        machines.playToServer(com.cobbleserverutils.machine.MachineWire.Action.TYPE,com.cobbleserverutils.machine.MachineWire.Action.CODEC,(packet,context)->context.enqueueWork(()->{
            if(context.player() instanceof ServerPlayer p)com.cobbleserverutils.machine.MachineService.request(p,packet.json());
        }));
        machines.playToClient(com.cobbleserverutils.machine.MachineWire.Reply.TYPE,com.cobbleserverutils.machine.MachineWire.Reply.CODEC,(packet,context)->context.enqueueWork(()->com.cobbleserverutils.machine.MachineWire.clientReply.accept(packet.json())));
        var registrar = event.registrar("cobblegacha-native-2");
        registrar.playToServer(BankRead.TYPE, BankRead.CODEC, (packet, context) -> {
            // No client UUID/path, no client balances and no write operation.
            if (context.player() instanceof ServerPlayer player) {
                Integer last = LAST_READ.get(player);
                if (last != null && player.tickCount - last < 20) return;
                LAST_READ.put(player, player.tickCount);
                try { PacketDistributor.sendToPlayer(player, new BankView(new Gson().toJson(Balances.from(NativeBankCommands.read(player))))); }
                catch (Exception e) { player.sendSystemMessage(Component.literal("Bank could not be read; existing data was preserved.")); }
            }
        });
        registrar.playToClient(BankView.TYPE, BankView.CODEC, (packet, context) -> {
            // Temporary development response, replaced by the migrated customer UI.
            context.player().displayClientMessage(Component.literal("CobbleGacha native bank response received."), false);
        });
    }
    private NativeNetwork() {}
}
