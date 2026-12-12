package com.cobbleserverutils.neoforge;

import com.cobbleserverutils.ConfigFiles56;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.NeoForge;

/** Native loader boundary. Never loads Fabric initializers or the historical baseline JAR. */
@Mod(CobbleGachaNeoForge.ID)
public final class CobbleGachaNeoForge {
    public static final String ID = "cobbleserverutils";
    public CobbleGachaNeoForge(IEventBus modBus) {
        ConfigFiles56.prepare(FMLPaths.CONFIGDIR.get());
        com.cobbleserverutils.economy.ModPermissions.init();
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.server.ServerStartedEvent event)->com.cobbleserverutils.machine.EventManager.attach(event.getServer()));
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.tick.ServerTickEvent.Post event)->com.cobbleserverutils.machine.EventManager.tick(event.getServer()));
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.server.ServerStoppedEvent event)->com.cobbleserverutils.machine.EventManager.detach());
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.RegisterCommandsEvent event)->com.cobbleserverutils.machine.PermissionCommands.register(event.getDispatcher()));
        NativeMachines.BLOCKS.register(modBus);
        NativeMachines.ENTITIES.register(modBus);
        NativeItems.ITEMS.register(modBus);
        NativeItems.TABS.register(modBus);
        NativeItems.SOUNDS.register(modBus);
        NativeItems.SERIALIZERS.register(modBus);
        modBus.addListener(NativeNetwork::register);
        NeoForge.EVENT_BUS.addListener(NativeBankCommands::register);
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.level.BlockEvent.BreakEvent event)->{
            if(event.getState().getBlock() instanceof com.cobbleserverutils.machine.MachineBlock && event.getLevel().getBlockEntity(com.cobbleserverutils.machine.MachineBlock.anchor(event.getPos(),event.getState())) instanceof com.cobbleserverutils.machine.MachineEntity machine && !com.cobbleserverutils.machine.MachineService.canBreak(event.getPlayer(),machine)) {
                event.setCanceled(true);event.getPlayer().displayClientMessage(net.minecraft.network.chat.Component.literal("Withdraw stock, collect the prize and empty payments before removing this machine."),true);
            }
        });
        System.getLogger("CobbleGacha/NeoForge").log(System.Logger.Level.INFO,
            "Native NeoForge port initialized: banners, wallets, quests, shops, loot and client UI.");
    }
}
