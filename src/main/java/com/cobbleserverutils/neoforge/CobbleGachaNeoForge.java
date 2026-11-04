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
        NativeItems.ITEMS.register(modBus);
        NativeItems.TABS.register(modBus);
        NativeItems.SOUNDS.register(modBus);
        NativeItems.SERIALIZERS.register(modBus);
        modBus.addListener(NativeNetwork::register);
        NeoForge.EVENT_BUS.addListener(NativeBankCommands::register);
        System.getLogger("CobbleGacha/NeoForge").log(System.Logger.Level.INFO,
            "Native NeoForge port initialized: banners, wallets, quests, shops, loot and client UI.");
    }
}
