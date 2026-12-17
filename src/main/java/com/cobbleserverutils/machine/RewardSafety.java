package com.cobbleserverutils.machine;

import com.cobbleserverutils.PullOutcome;
import com.cobbleserverutils.banner.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
import java.nio.file.*;
import java.util.*;

/** Validate a complete custom draw before payment, RNG, pity or reward side effects. */
public final class RewardSafety {
    private RewardSafety() {}
    public static PullOutcome reject(Object player,int encoded) {
        BannerTestRuntime.setCurrentPlayer(player);
        BannerPack46.decodeAndSelect(encoded);
        var p=(ServerPlayer)player;
        String failure=checkSelected(p);
        if(failure==null)return null;
        p.sendSystemMessage(Component.literal(failure));
        return PullOutcome.Companion.fail("invalid_banner");
    }
    public static String checkSelected(ServerPlayer p) {
        try {
            var field=BannerTestRuntime.class.getDeclaredField("SERVER_BANNER");field.setAccessible(true);
            var banner=BannerTestRuntime.byIndex(((Number)((ThreadLocal<?>)field.get(null)).get()).intValue());
            if(banner==null)return "Banner unavailable. No wishes or pity were spent.";
            var path=BannerTestRuntime.class.getDeclaredField("CONFIG_FILE");path.setAccessible(true);
            var properties=new Properties();try(var reader=Files.newBufferedReader((Path)path.get(null))){properties.load(reader);}
            if (!com.cobbleserverutils.mode.GachaProfiles.usesBanner(properties, banner.id)) {
                return "This banner is unavailable in the current gacha mode. No wishes or pity were spent.";
            }
            String prefix="banner."+banner.id+".";
            var tuning=BannerTuning.live(banner.id);BannerTuning.effectiveWeights(tuning);
            boolean pokemonEnabled = com.cobbleserverutils.mode.GachaProfiles.usesPokemon();
            if (!Boolean.parseBoolean(properties.getProperty(prefix+"customPools","false"))) {
                return pokemonEnabled ? null : "This banner needs an item reward table. No wishes or pity were spent.";
            }
            var missing=new ArrayList<String>();
            for(String tier:BannerTuning.TIERS){
                if(!tuning.enabled[Arrays.asList(BannerTuning.TIERS).indexOf(tier)])continue;
                List<String> mons = pokemonEnabled
                    ? Arrays.stream(properties.getProperty(prefix+"pokemon."+tier,"").split(",")).map(String::trim).filter(s->!s.isEmpty()).toList()
                    : List.of();
                // Unknown items (a mod that is not installed) are skipped at roll time rather than refusing the pull.
                var items=com.cobbleserverutils.banner.BannerCustomRewardHooks.available(p,com.cobbleserverutils.mode.ModeRules.items(properties.getProperty(prefix+"items."+tier,"")));
                if(mons.isEmpty()&&items.isEmpty()){missing.add(tier);continue;}
                for(String mon:mons){String base=PokemonVariantCatalog24.baseId(mon).trim().toLowerCase(Locale.ROOT);String id=base.contains(":")?base:"cobblemon:"+base;
                    if(com.cobblemon.mod.common.api.pokemon.PokemonSpecies.getByIdentifier(net.minecraft.resources.ResourceLocation.parse(id))==null)
                        return "Banner has an unavailable Pokemon in "+tier+". No wishes or pity were spent. Ask an operator to repair its rewards.";
                }
                for(String item:items)try{BannerItemStacks.parse(item,p.registryAccess());}catch(Exception ex){
                    return "Banner has an invalid item in "+tier+". No wishes or pity were spent. Ask an operator to repair its rewards.";
                }
            }
            return missing.isEmpty()?null:"Banner has no rewards for enabled tiers: "+String.join(", ",missing)+". No wishes or pity were spent. Ask an operator to fill or disable these tiers.";
        }catch(Exception ex){
            com.cobbleserverutils.ServerUtils.INSTANCE.getLOGGER().warn("Could not validate banner rewards; refused paid pull",ex);
            return "Banner rewards could not be validated. No wishes or pity were spent. Ask an operator to check the server log.";
        }
    }
}
