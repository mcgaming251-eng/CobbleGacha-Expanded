package com.cobbleserverutils.mode;

import com.cobbleserverutils.ServerUtils;
import com.cobbleserverutils.banner.PokemonVariantCatalog24;
import com.cobbleserverutils.machine.MachineWire;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** The Cobblemon add-ons and companion mods whose rewards work in banners, and which of them this server has. */
public final class CompatibleMods {
    public record Info(String id, String name, boolean companion, String adds) {}

    /** Each has a logo in textures/mods, taken from its CurseForge page; a mod without one shows its first letter. */
    public static final List<Info> ALL = List.of(
        new Info("cobblemon", "Cobblemon", false, "All Pokémon and Cobblemon items."),
        new Info("mega_showdown", "Mega Showdown", false, "Mega forms, extra Pokémon forms and Mega Stones."),
        new Info("zamega", "Navas ZA Megas", false, "Legends Z-A Mega forms."),
        new Info("starlightfusion", "Starlight Fusion", false, "Fusion forms and their splicers."),
        new Info("fusionmon", "Fusionmon", false, "The Fusion Injector item."),
        new Info("cobblemon_project_fusion", "Project Fusion", false, "The Fuser, Chimerite gear and Fusion Balls."),
        new Info("cobblemonpokefusion", "Poke Fusion", false, "The Fusion Chamber and its pedestals."),
        new Info("cob_fusion", "Brecher's Fusion", false, "Pokémon souls, catalysts and the Fusion Station."),
        new Info("lost_lore", "Lost Lore", false, "Clone, Champion and other special forms, plus items."),
        new Info("legendarymonuments", "Legendary Monuments", false, "Items and blocks for finding Legendary Pokémon."),
        new Info("ultraspace", "Ultraspace", false, "Ultra Space forms and items."),
        new Info("ashpikachu_reborn", "Ash Pikachu True Form", false, "Ash's Pikachu."),
        new Info("rocket_mons", "Rocket Mons", false, "The Aptrumi Celesteela form."),
        new Info("z_atm_x_msd", "AllTheMons x Mega Showdown", false, "AllTheMons forms that work with Mega Showdown."),
        new Info("alphacandy", "Alpha Candy", false, "Alpha Candy items."),
        new Info("cobblemonarmory", "Cobblemon Armory", false, "Pokémon armour and weapons."),
        new Info("gachawaifus", "Gacha Odyssey", true, "Companion tokens."),
        new Info("touhou_little_maid", "Touhou Little Maid", true, "Maid companions."),
        new Info("waifucraft", "WaifuCraft", true, "Character totems and mob-waifu spawn eggs. NeoForge only."),
        new Info(CompanionRewards.EVO, "Evo Waifu Companions", true, "Companion spawn eggs. NeoForge only."),
        new Info("armourers_workshop", "Armourer's Workshop", true, "Custom outfits for companion rewards.")
    );

    private CompatibleMods() {}

    /** Listed mods first, then any other installed mod that adds Pokémon or forms. */
    public static List<MachineWire.Mod> detected() {
        var loader = com.cobbleserverutils.platform.loader.PlatformLoader.getInstance();
        var found = new ArrayList<MachineWire.Mod>();
        Set<String> listed = new HashSet<>();
        for (Info info : ALL) {
            listed.add(info.id);
            if (loader.isModLoaded(info.id)) found.add(mod(info.id, info.name, info.companion));
        }
        if (ServerUtils.hasCobblemon()) {
            Set<String> sources = new HashSet<>();
            for (var entry : PokemonVariantCatalog24.entries()) sources.add(entry.source());
            for (var installed : loader.getAllMods()) {
                String id = installed.getMetadata().getId();
                if (!listed.contains(id) && sources.contains(id.toLowerCase(Locale.ROOT))) found.add(mod(id, installed.getMetadata().getName(), false));
            }
        }
        return found;
    }

    private static MachineWire.Mod mod(String id, String name, boolean companion) {
        var mod = new MachineWire.Mod();
        mod.id = id;
        mod.name = name;
        mod.companion = companion;
        return mod;
    }
}
