package com.cobbleserverutils.machine;
import java.util.*;
/** Pure validation and relative-weight arithmetic shared with tests. */
public final class BannerBalance {
    /** Same IDs eligible for automatically generated rate-up shop offers. */
    public static String shopSpecies(String raw){
        if(raw==null)return "";String id=raw.trim().toLowerCase(Locale.ROOT);if(id.isEmpty())return "";if(!id.contains(":"))id="cobblemon:"+id;
        return id.matches("[a-z0-9_]+:[a-z0-9_./-]+")?id:"";
    }
    public static List<String> shopPokemon(Collection<String> rateUps){return rateUps.stream().map(BannerBalance::shopSpecies).filter(id->!id.isBlank()).distinct().sorted().toList();}
    public static Map<String,Integer> normalizedPrices(Map<String,Integer> prices){
        var normalized=new LinkedHashMap<String,Integer>();
        prices.forEach((id,price)->{String key=shopSpecies(id);if(!key.isBlank())normalized.putIfAbsent(key,price);});
        prices.forEach((id,price)->{String key=shopSpecies(id);if(id.equals(key))normalized.put(key,price);});
        return normalized;
    }
    public static void validate(BannerTuning.Settings s){
        if(s==null||s.weights==null||s.weights.length!=5||s.tierPrices==null||s.tierPrices.length!=5||s.prices==null||s.prices.size()>512)throw new IllegalArgumentException("Invalid banner settings");
        if(s.enabled==null||s.enabled.length!=5)throw new IllegalArgumentException("Five tier switches required");
        double total=0;boolean any=false;for(int i=0;i<5;i++){double w=s.weights[i];if(!Double.isFinite(w)||w<0||w>1_000_000)throw new IllegalArgumentException("Weights must be finite numbers from 0 to 1,000,000");if(s.enabled[i]){any=true;total+=w;}}
        if(!any)throw new IllegalArgumentException("Enable at least one rarity tier");
        if(s.custom&&total<=0)throw new IllegalArgumentException("An enabled tier needs a positive weight");
        for(int price:s.tierPrices)if(price<0||price>1_000_000)throw new IllegalArgumentException("Price: 0 to inherit, or 1-1,000,000 Wishprism");
        s.prices.forEach((id,price)->{if(id==null||id.length()>200||!id.matches("[a-z0-9_:.=/-]+")||price==null||price<1||price>1_000_000)throw new IllegalArgumentException("Invalid Pokemon price override");});
    }
    public static double[] percentages(double[] weights){double total=Arrays.stream(weights).sum();return Arrays.stream(weights).map(w->w*100/total).toArray();}
}
