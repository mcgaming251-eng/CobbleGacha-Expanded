package com.cobbleserverutils.alpha;

import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

@Mod("general_gacha_alpha")
public final class NeoForgeAlpha {
    public NeoForgeAlpha() {
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent event) -> AlphaCommands.register(event.getDispatcher()));
    }
}
