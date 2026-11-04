package com.cobbleserverutils.economy;

import com.cobbleserverutils.banner.BannerTestRuntime;
import java.time.*;
import java.time.temporal.TemporalAdjusters;
import java.util.*;
import static com.cobbleserverutils.economy.ShopModel67.*;

/** Built-in exchange catalogue, weekly cap clock and live limited-banner offers. */
public final class ShopDefaults86 {
    private ShopDefaults86() {}
    private static AutoShopSettings SETTINGS=new AutoShopSettings();

    public static synchronized void configure(AutoShopSettings in){SETTINGS=copySettings(in);}
    public static synchronized AutoShopSettings settings(){return copySettings(SETTINGS);}
    public static AutoShopSettings copySettings(AutoShopSettings in){
        AutoShopSettings a=new AutoShopSettings();if(in==null)return a;
        a.bannerPokemonEnabled=in.bannerPokemonEnabled;a.bannerPokemonMaxIvs=in.bannerPokemonMaxIvs;a.bannerPokemonShiny=in.bannerPokemonShiny;
        a.bannerPokemonPrice=in.bannerPokemonPrice<1||in.bannerPokemonPrice>1_000_000?350:in.bannerPokemonPrice;
        a.weeklyResetDay=in.weeklyResetDay<1||in.weeklyResetDay>7?1:in.weeklyResetDay;return a;
    }
    public static String resetDayName(){return DayOfWeek.of(settings().weeklyResetDay).name();}
    public static long weekStart(long epochMs){
        ZonedDateTime z=Instant.ofEpochMilli(epochMs).atZone(ZoneOffset.UTC);
        DayOfWeek day=DayOfWeek.of(settings().weeklyResetDay);
        return z.with(TemporalAdjusters.previousOrSame(day)).toLocalDate().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli();
    }
    public static long nextReset(long epochMs){return weekStart(epochMs)+7L*24*60*60*1000;}
    public static void normalizeWeek(Wallet w,long now){
        long start=weekStart(now);
        if(w.weeklyPurchases==null)w.weeklyPurchases=new HashMap<>();
        if(w.purchaseWeekStart!=start){w.purchaseWeekStart=start;w.weeklyPurchases.clear();}
    }
    public static int bought(Wallet w,Offer o,long now){normalizeWeek(w,now);return w.weeklyPurchases.getOrDefault(o.id,0);}
    public static int remaining(Wallet w,Offer o,long now){return o.weeklyLimit<=0?-1:Math.max(0,o.weeklyLimit-bought(w,o,now));}
    public static boolean canBuy(Wallet w,Offer o,long now){return o.weeklyLimit<=0||remaining(w,o,now)>0;}
    public static void increment(Wallet w,Offer o,long now){if(o.weeklyLimit<=0)return;normalizeWeek(w,now);w.weeklyPurchases.merge(o.id,1,Integer::sum);}
    public static void decrement(Wallet w,Offer o,long now){if(o.weeklyLimit<=0)return;normalizeWeek(w,now);int n=w.weeklyPurchases.getOrDefault(o.id,0);if(n<=1)w.weeklyPurchases.remove(o.id);else w.weeklyPurchases.put(o.id,n-1);}

    private static Offer item(String id,String name,String value,String currency,int price,int quantity,int weeklyLimit){
        Offer o=new Offer();o.id=id;o.name=name;o.kind="ITEM";o.value=value;o.currency=currency;o.price=price;o.quantity=quantity;o.weeklyLimit=weeklyLimit;o.builtin=true;return o;
    }
    public static List<Offer> builtins(){
        ArrayList<Offer> out=new ArrayList<>();
        PotentialPrismSettings prism=PotentialPrismRules25.settings();
        for(var k:WishKind27.values())if(k!=WishKind27.GACHA){
            out.add(item("builtin_wl_"+k.itemId,k.label,"cobbleserverutils:"+k.itemId,"WISHLIGHT",20,1,20));
            out.add(item("builtin_wp_"+k.itemId,k.label,"cobbleserverutils:"+k.itemId,"WISHPRISM",10,1,0));
        }
        // Wishlight page 1: fixed weekly catalogue entries. Potential Prism values are server-configurable.
        out.add(item("builtin_wl_wish","Gacha Wish","cobbleserverutils:desejo_de_arceus","WISHLIGHT",20,1,20));
        if(prism.wishlightShopEnabled)out.add(item("builtin_wl_prism","Potential Prism","cobbleserverutils:iv_prism","WISHLIGHT",prism.wishlightPrice,1,prism.wishlightWeeklyStock));
        out.add(item("builtin_wl_rare_candy","Rare Candy","cobblemon:rare_candy","WISHLIGHT",70,1,5));
        out.add(item("builtin_wl_exp_l","L EXP Candy","cobblemon:exp_candy_l","WISHLIGHT",20,1,5));
        out.add(item("builtin_wl_exp_xl","XL EXP Candy","cobblemon:exp_candy_xl","WISHLIGHT",45,1,5));
        // Cobblemon has no XXL candy, so this default is a two-XL bundle.
        out.add(item("builtin_wl_exp_xxl","XXL EXP Candy","cobblemon:exp_candy_xl","WISHLIGHT",70,2,5));
        // Wishprism fixed catalogue.
        if(prism.wishprismShopEnabled)out.add(item("builtin_wp_prism","Potential Prism","cobbleserverutils:iv_prism","WISHPRISM",prism.wishprismPrice,1,prism.wishprismWeeklyStock));
        out.add(item("builtin_wp_wish","Gacha Wish","cobbleserverutils:desejo_de_arceus","WISHPRISM",10,1,0));
        return out;
    }

    public static List<Offer> rotatingLimited(){
        AutoShopSettings cfg=settings();if(!cfg.bannerPokemonEnabled)return List.of();
        long now=System.currentTimeMillis();
        LinkedHashMap<String,Offer> bySpecies=new LinkedHashMap<>();
        for(BannerTestRuntime.BannerDef b:BannerTestRuntime.visibleBanners()){
            if(b==null||b.permanent||b.rateUpIds.isEmpty())continue;
            long remain=BannerTestRuntime.remainingMs(b);if(remain<=0)continue;
            long end=now+remain;
            for(String raw:b.rateUpIds){
                String species=canonicalSpecies(raw);if(species.isBlank())continue;
                Offer old=bySpecies.get(species);
                if(old!=null&&old.endsAtEpochMs>=end)continue;
                Offer o=new Offer();
                o.id="limited_"+Integer.toUnsignedString(species.hashCode(),36);
                o.name=pretty(species.substring(species.indexOf(':')+1));
                o.kind="POKEMON";o.value=species;o.currency="WISHPRISM";o.price=cfg.bannerPokemonPrice;o.quantity=1;o.level=5;
                o.shiny=cfg.bannerPokemonShiny;o.statMode=cfg.bannerPokemonMaxIvs?"EXACT":"RANDOM";
                java.util.Arrays.fill(o.ivs,cfg.bannerPokemonMaxIvs?31:-1);
                o.builtin=true;o.rotatingLimited=true;o.endsAtEpochMs=end;o.bannerName=b.name;o.weeklyLimit=0;
                bySpecies.put(species,o);
            }
        }
        return new ArrayList<>(bySpecies.values());
    }

    public static List<Offer> playerOffers(List<Offer> custom,Wallet w,long now){
        normalizeWeek(w,now);
        ArrayList<Offer> result=new ArrayList<>();
        List<Offer> base=builtins();
        // Wishlight defaults first so the six standard items fill page 1.
        for(Offer o:base)if(o.currency.equals("WISHLIGHT"))result.add(annotate(o,w,now));
        // Live rate-ups are the headline Wishprism offers.
        for(Offer o:rotatingLimited())result.add(annotate(o,w,now));
        for(Offer o:base)if(o.currency.equals("WISHPRISM"))result.add(annotate(o,w,now));
        if(custom!=null)for(Offer o:custom)result.add(annotate(copy(o),w,now));
        return result;
    }
    private static Offer annotate(Offer o,Wallet w,long now){Offer c=copy(o);c.remaining=remaining(w,c,now);return c;}
    public static Offer copy(Offer o){
        Offer c=new Offer();c.id=o.id;c.name=o.name;c.kind=o.kind;c.value=o.value;c.currency=o.currency;c.quantity=o.quantity;c.price=o.price;c.level=o.level;c.shiny=o.shiny;c.statMode=o.statMode;c.form=o.form;c.nature=o.nature;c.ability=o.ability;c.gender=o.gender;c.heldItem=o.heldItem;c.ivs=o.ivs==null?new int[]{-1,-1,-1,-1,-1,-1}:o.ivs.clone();c.previewStats=o.previewStats==null?null:o.previewStats.clone();c.weeklyLimit=o.weeklyLimit;c.remaining=o.remaining;c.builtin=o.builtin;c.rotatingLimited=o.rotatingLimited;c.endsAtEpochMs=o.endsAtEpochMs;c.bannerName=o.bannerName==null?"":o.bannerName;return c;
    }
    public static String canonicalSpecies(String raw){
        if(raw==null)return "";String s=raw.trim().toLowerCase(Locale.ROOT);if(s.isBlank())return "";if(!s.contains(":"))s="cobblemon:"+s;return s.matches("[a-z0-9_]+:[a-z0-9_./-]+")?s:"";
    }
    private static String pretty(String s){
        String[] parts=s.replace('-','_').split("_");StringBuilder b=new StringBuilder();for(String p:parts){if(p.isBlank())continue;if(!b.isEmpty())b.append(' ');b.append(Character.toUpperCase(p.charAt(0))).append(p.substring(1));}return b.toString();
    }
}
