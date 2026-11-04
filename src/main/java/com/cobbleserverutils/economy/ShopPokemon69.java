package com.cobbleserverutils.economy;

import com.cobblemon.mod.common.api.pokemon.PokemonProperties;
import com.cobblemon.mod.common.api.pokemon.stats.Stats;
import com.cobblemon.mod.common.pokemon.*;
import net.minecraft.*;
import static com.cobbleserverutils.economy.ShopModel67.*;

/** Shared offer settings; purchase outcomes are resolved only on the server. */
public final class ShopPokemon69 {
    public static final Stats[] STATS={Stats.HP,Stats.ATTACK,Stats.DEFENCE,Stats.SPECIAL_ATTACK,Stats.SPECIAL_DEFENCE,Stats.SPEED};
    public static final String[] LABELS={"HP","ATK","DEF","SpA","SpD","SPE"};
    public static Pokemon create(Offer o){
        FormData selected=null;
        PokemonProperties p=new PokemonProperties();p.setSpecies(o.value);p.setLevel(o.level);p.setShiny(o.shiny);
        if(!o.form.isBlank()){
            var species=com.cobblemon.mod.common.api.pokemon.PokemonSpecies.getByIdentifier(net.minecraft.resources.ResourceLocation.parse(o.value));
            if(species==null)throw new IllegalArgumentException("Unknown Pokemon species.");
            selected=species.getStandardForm();
            if(!ShopForm71.key(o.form).isEmpty()){
                selected=null;for(FormData candidate:species.getForms())if(ShopForm71.matches(candidate.getName(),o.form)){selected=candidate;break;}
                if(selected==null)throw new IllegalArgumentException("Unknown form for this Pokemon.");
            }
            p.setForm(selected.getName());
            // Keep the requested aspect data alongside the display form name.
            p.setAspects(new java.util.LinkedHashSet<>(selected.getAspects()));
        }
        if(!o.nature.isBlank())p.setNature(o.nature);
        if(!o.ability.isBlank())p.setAbility(o.ability);
        if(!o.gender.isBlank())p.setGender(Gender.valueOf(o.gender));
        if(!o.heldItem.isBlank())p.setHeldItem(o.heldItem);
        Pokemon mon=p.create();
        if(selected!=null){
            // PokemonProperties.create can discard form/aspects. Pin the selected form
            // on the Pokemon itself and let Cobblemon refresh its regional ability.
            mon.setForcedAspects(new java.util.LinkedHashSet<>(selected.getAspects()));
            mon.updateAspects();mon.updateForm();
            if(!o.ability.isBlank()){PokemonProperties override=new PokemonProperties();override.setAbility(o.ability);override.apply(mon);}
            mon.initializeMovesetFromDefault();
        }
        for(int i=0;i<6;i++)if(o.ivs[i]>=0)mon.setIV(STATS[i],o.ivs[i]);
        return mon;
    }
    public static void validatePokemon(Offer o, Pokemon p){
        if(!p.getSpecies().getResourceIdentifier().toString().equals(o.value))throw new IllegalArgumentException("Unknown Pokemon species.");
        if(!o.form.isBlank()&&!ShopForm71.matches(p.getForm().getName(),o.form))throw new IllegalArgumentException("Unknown form for this Pokemon.");
        if(!o.nature.isBlank()&&!shortId(p.getNature().getName().toString()).equals(shortId(o.nature)))throw new IllegalArgumentException("Unknown nature.");
        if(!o.ability.isBlank()&&!p.getAbility().getName().equalsIgnoreCase(o.ability))throw new IllegalArgumentException("Unknown ability.");
        if(!o.gender.isBlank()&&!p.getGender().name().equals(o.gender))throw new IllegalArgumentException("This species cannot have the selected gender.");
        if(!o.heldItem.isBlank()&&(!net.minecraft.core.registries.BuiltInRegistries.ITEM.containsKey(net.minecraft.resources.ResourceLocation.parse(o.heldItem))||net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse(o.heldItem))==net.minecraft.world.item.Items.AIR))throw new IllegalArgumentException("Unknown held item.");
    }
    private static String shortId(String s){return s.substring(s.indexOf(':')+1).toLowerCase(java.util.Locale.ROOT);}
    public static void exact(Offer o,Pokemon p){
        o.form=p.getForm().getName();o.nature=p.getNature().getName().toString();o.ability=p.getAbility().getName();o.gender=p.getGender().name();
        o.previewStats=new int[6];for(int i=0;i<6;i++){o.ivs[i]=p.getIvs().get(STATS[i]);o.previewStats[i]=p.getStat(STATS[i]);}
    }
    public static Purchase receipt(Offer o,Pokemon p){
        Purchase r=new Purchase();r.pokemon=Economy67.JSON.fromJson(Economy67.JSON.toJson(o),Offer.class);exact(r.pokemon,p);
        r.uuid=p.getUuid().toString();r.animated=o.statMode.equals("RANDOM");r.stats=new int[6];r.ivs=new int[6];r.evs=new int[6];
        for(int i=0;i<6;i++){r.stats[i]=p.getStat(STATS[i]);r.ivs[i]=p.getIvs().get(STATS[i]);r.evs[i]=p.getEvs().get(STATS[i]);}
        for(var move:p.getMoveSet())r.moves.add(move.getName());
        return r;
    }
}
