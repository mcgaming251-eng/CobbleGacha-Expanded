package com.cobbleserverutils.machine;

import com.cobblemon.mod.common.Cobblemon;
import com.cobblemon.mod.common.pokemon.Pokemon;
import com.cobblemon.mod.common.api.pokemon.PokemonProperties;
import com.cobblemon.mod.common.api.pokemon.stats.Stats;
import com.cobblemon.mod.common.api.storage.PokemonStore;
import com.cobblemon.mod.common.item.PokemonItem;
import net.minecraft.nbt.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import java.util.*;

/** Cobblemon escrow adapter. Stocks exact Pokemon, never a lossy species-only copy. */
public final class MachinePokemon {
    public record Stored(PokemonStore<?> store,Pokemon pokemon) {}
    public static List<Stored> available(ServerPlayer p) {
        List<Stored> out=new ArrayList<>();
        for(var store:List.of(Cobblemon.INSTANCE.getStorage().getParty(p),Cobblemon.INSTANCE.getStorage().getPC(p)))
            for(Pokemon mon:store)out.add(new Stored(store,mon));
        return out;
    }
    public static Pokemon read(ServerPlayer p,String payload,boolean clone) throws Exception {
        Pokemon mon=new Pokemon().loadFromNBT(p.registryAccess(),TagParser.parseTag(payload));
        if(clone)mon.setUuid(UUID.randomUUID());return mon;
    }
    public static String save(ServerPlayer p,Pokemon mon) {return mon.saveToNBT(p.registryAccess(),new CompoundTag()).toString();}
    public static ItemStack icon(Pokemon mon) {return PokemonItem.from(mon);}
    public static String identity(Pokemon mon) {return mon.getSpecies().getResourceIdentifier()+"|"+mon.getForm().getName()+"|"+mon.getShiny()+"|"+new TreeSet<>(mon.getAspects());}
    public static Map<String,Integer> stats(Pokemon mon) {
        Map<String,Integer> result=new LinkedHashMap<>();
        Stats[] stats={Stats.HP,Stats.ATTACK,Stats.DEFENCE,Stats.SPECIAL_ATTACK,Stats.SPECIAL_DEFENCE,Stats.SPEED};
        String[] names={"HP","ATK","DEF","SpA","SpD","SPE"};
        for(int i=0;i<stats.length;i++){result.put(names[i],mon.getStat(stats[i]));result.put(names[i]+" IV",mon.getIvs().get(stats[i]));result.put(names[i]+" EV",mon.getEvs().get(stats[i]));}
        return result;
    }
    public static String details(Pokemon mon) {return "Lv. "+mon.getLevel()+" / "+mon.getForm().getName()+" / "+mon.getNature().getName()+" / "+mon.getAbility().getName()+(mon.getShiny()?" / Shiny":"");}
    public static boolean deliver(ServerPlayer p,Pokemon mon) {
        var party=Cobblemon.INSTANCE.getStorage().getParty(p);
        if(party.getFirstAvailablePosition()!=null && party.add(mon))return true;
        var pc=Cobblemon.INSTANCE.getStorage().getPC(p);
        return pc.getFirstAvailablePosition()!=null && pc.add(mon);
    }
    private static final Stats[] SIX={Stats.HP,Stats.ATTACK,Stats.DEFENCE,Stats.SPECIAL_ATTACK,Stats.SPECIAL_DEFENCE,Stats.SPEED};
    private static com.cobblemon.mod.common.pokemon.Species species(String id) {
        if(id==null || id.isBlank())throw new IllegalArgumentException("Choose a Pokemon species first");
        var species=com.cobblemon.mod.common.api.pokemon.PokemonSpecies.getByIdentifier(net.minecraft.resources.ResourceLocation.parse(id.contains(":")?id:"cobblemon:"+id));
        if(species==null)throw new IllegalArgumentException("Unknown Pokemon species");return species;
    }
    private static com.cobblemon.mod.common.pokemon.FormData form(com.cobblemon.mod.common.pokemon.Species species,String name) {
        if(name==null || name.isBlank())return species.getStandardForm();
        return species.getForms().stream().filter(f->f.getName().equalsIgnoreCase(name)).findFirst().orElseThrow(()->new IllegalArgumentException("Unknown form for this species"));
    }
    public static List<String> options(MachineWire.PokemonDraft d,String type) {
        var species=species(d.species);List<String> options=new ArrayList<>();options.add("");
        switch(type) {
            case "FORM" -> species.getForms().forEach(f->options.add(f.getName()));
            case "NATURE" -> options.addAll(List.of("hardy","lonely","brave","adamant","naughty","bold","docile","relaxed","impish","lax","timid","hasty","serious","jolly","naive","modest","mild","quiet","bashful","rash","calm","gentle","sassy","careful","quirky"));
            case "ABILITY" -> {for(var ability:form(species,d.form).getAbilities())options.add(ability.getTemplate().getName());}
            default -> throw new IllegalArgumentException("Unknown Pokemon option");
        }
        return options.stream().distinct().toList();
    }
    public static Pokemon create(MachineWire.PokemonDraft d) {
        if(d==null || d.level<1 || d.level>100)throw new IllegalArgumentException("Level must be between 1 and 100");
        if(d.ivs==null||d.evs==null||d.ivs.length!=6||d.evs.length!=6)throw new IllegalArgumentException("Six IV and EV values are required");
        int total=0;for(int i=0;i<6;i++){if(d.ivs[i]<-1||d.ivs[i]>31)throw new IllegalArgumentException("IVs must be -1 (random) or 0-31");if(d.evs[i]<0||d.evs[i]>252)throw new IllegalArgumentException("EVs must be 0-252");total+=d.evs[i];}if(total>510)throw new IllegalArgumentException("Total EVs cannot exceed 510");
        var species=species(d.species);var form=form(species,d.form);
        PokemonProperties properties=new PokemonProperties();properties.setSpecies(species.getResourceIdentifier().toString());properties.setLevel(d.level);properties.setShiny(d.shiny);properties.setForm(form.getName());properties.setAspects(new LinkedHashSet<>(form.getAspects()));
        if(!d.nature.isBlank()){if(!options(d,"NATURE").contains(d.nature.toLowerCase(Locale.ROOT)))throw new IllegalArgumentException("Choose a valid nature");properties.setNature(d.nature);}
        if(!d.ability.isBlank()){if(!options(d,"ABILITY").contains(d.ability))throw new IllegalArgumentException("Choose an ability available to this form");properties.setAbility(d.ability);}
        if(!d.gender.isBlank())properties.setGender(com.cobblemon.mod.common.pokemon.Gender.valueOf(d.gender));
        if(!d.heldItem.isBlank()){
            var id=net.minecraft.resources.ResourceLocation.parse(d.heldItem);if(!net.minecraft.core.registries.BuiltInRegistries.ITEM.containsKey(id)||net.minecraft.core.registries.BuiltInRegistries.ITEM.get(id)==net.minecraft.world.item.Items.AIR)throw new IllegalArgumentException("Unknown held item ID");properties.setHeldItem(d.heldItem);
        }
        Pokemon mon=properties.create();mon.setForcedAspects(new LinkedHashSet<>(form.getAspects()));mon.updateAspects();mon.updateForm();
        if(!d.ability.isBlank()){PokemonProperties override=new PokemonProperties();override.setAbility(d.ability);override.apply(mon);}
        if(!d.gender.isBlank()&&!mon.getGender().name().equals(d.gender))throw new IllegalArgumentException("This species does not support the selected gender");
        for(int i=0;i<6;i++){if(d.ivs[i]>=0)mon.setIV(SIX[i],d.ivs[i]);mon.setEV(SIX[i],d.evs[i]);}
        mon.initializeMovesetFromDefault();return mon;
    }
    public static Pokemon create(String spec) {return PokemonProperties.Companion.parse(spec).create();}
}
