package com.cobbleserverutils.economy;

import java.util.*;

public final class ShopModel67 {
    public static final class Offer {
        public String id="",name="",kind="ITEM",value="minecraft:diamond",currency="WISHLIGHT";
        public int quantity=1,price=25,level=5;
        public boolean shiny;
        public String statMode="RANDOM",form="",nature="",ability="",gender="",heldItem="";
        public int[] ivs={-1,-1,-1,-1,-1,-1};
        public int[] previewStats;
        // Shop runtime metadata. weeklyLimit=0 means uncapped.
        public int weeklyLimit=0,remaining=-1;
        public boolean builtin,rotatingLimited,wishOffer;
        public long endsAtEpochMs;
        public String bannerName="";
    }
    public static final class Wallet {
        public long wishes,wishlight,wishprism,wishstone; public long solarWishes,lunarWishes,verdantWishes;
        transient long databaseRevision;
        public long purchaseWeekStart;
        public Map<Long,Map<String,Integer>> wishPurchases;
        public Set<String> questReceipts=new HashSet<>();
        public Map<String,Integer> weeklyPurchases=new HashMap<>();
        // Potential Prism use-limit state. Kept in the same durable per-player bank file.
        public String prismUsePeriod="NONE";
        public long prismUsePeriodStart;
        public int prismUseCount;
    }
    public static final class PartyEntry {public String uuid,name;public int[] ivs;}
    public static final class AutoShopSettings {
        public boolean bannerPokemonEnabled=true;
        public boolean bannerPokemonMaxIvs=false;
        public boolean bannerPokemonShiny=false;
        /** Price charged for each automatic live-banner Pokemon. */
        public int bannerPokemonPrice=350;
        /** ISO day number: Monday=1 ... Sunday=7. */
        public int weeklyResetDay=1;
        public String wishCycle="WEEKLY";
        public int wishlightBudget,wishprismBudget,wishResetDay;
        public Map<String,WishOfferSetting> wishOffers=new HashMap<>();
    }
    public static final class WishOfferSetting {
        public boolean enabled=true;
        public int price=20,limit=20;
    }
    public static final class PotentialPrismSettings {
        /** Master switch for actually using the Potential Prism. */
        public boolean enabled=true;
        /** Every affected IV is raised to this value. */
        public int targetIv=31;
        /** Number of eligible stats changed by one activation. */
        public int statsPerUse=1;
        /** Number of Potential Prism items consumed per activation. */
        public int prismsPerUse=1;
        /** RANDOM preserves the original behaviour; LOWEST upgrades the weakest eligible IVs first. */
        public String statSelection="RANDOM";
        /** NONE, WEEKLY or MONTHLY. */
        public String useLimitPeriod="NONE";
        /** Per-player uses in the selected period. 0 is unlimited only when period is NONE. */
        public int useLimit=0;
        public boolean wishlightShopEnabled=true;
        public int wishlightPrice=200;
        /** 0 means unlimited weekly stock. */
        public int wishlightWeeklyStock=2;
        public boolean wishprismShopEnabled=true;
        public int wishprismPrice=150;
        /** 0 means unlimited weekly stock. */
        public int wishprismWeeklyStock=5;
    }
    public static final class State {
        public String nonce="",mode="SHOP",message=""; public Map<String,Long> wishBanks=new HashMap<>();
        public long wishes,wishlight,wishprism,wishstone,bankedWishes;
        public long serverEpochMs,weeklyResetAtEpochMs,wishResetAtEpochMs;
        public boolean admin;public boolean regularWishOnly;public boolean pokemonAvailable=true;
        public AutoShopSettings autoShop=new AutoShopSettings();
        public PotentialPrismSettings prismSettings=new PotentialPrismSettings();
        public int prismUsesThisPeriod,prismUsesRemaining=-1;
        public long prismUseResetAtEpochMs;
        public List<Offer> offers=new ArrayList<>();
        public List<PartyEntry> party=new ArrayList<>();
        public Purchase purchase;
    }
    public static final class Purchase {public Offer pokemon;public int[] stats,ivs,evs;public String uuid;public List<String> moves=new ArrayList<>();public boolean animated;}
    public static final class Request {public String wishType="GACHA";public int amount=1;public String action="OPEN",nonce="",id="";public Offer offer;public AutoShopSettings autoShop;public PotentialPrismSettings prismSettings;}
    public static int premium(String tier){return switch(tier){case "RARO","RARE"->5;case "EPICO","EPIC"->10;case "ULTRA"->20;case "LENDARIO","LEGENDARY"->60;default->0;};}
    public static List<Integer> eligible(int[] ivs){return eligible(ivs,31);}
    public static List<Integer> eligible(int[] ivs,int target){List<Integer> out=new ArrayList<>();for(int i=0;i<ivs.length;i++)if(ivs[i]<target)out.add(i);return out;}
    public static long[] debit(long bank,int inventory,int amount){if(bank<0||inventory<0||amount<=0||bank+inventory<amount)return null;long used=Math.min(bank,amount);return new long[]{bank-used,amount-used};}
    public static void validate(Offer o){
        if(o==null||o.id==null||!o.id.matches("[a-z0-9_-]{1,40}")||o.name==null||o.name.isBlank()||o.name.length()>60)throw new IllegalArgumentException("Give the offer a short ID and name.");
        if(!Set.of("ITEM","POKEMON").contains(o.kind)||!Set.of("WISHLIGHT","WISHPRISM").contains(o.currency))throw new IllegalArgumentException("Choose an item or Pokemon and a shop currency.");
        if(o.value==null||!o.value.matches("[a-z0-9_]+:[a-z0-9_./-]+")||o.value.length()>120)throw new IllegalArgumentException("Use a namespaced item/species ID, e.g. minecraft:diamond or cobblemon:eevee.");
        if(o.price<1||o.price>1_000_000||o.quantity<1||o.quantity>64||o.level<1||o.level>100)throw new IllegalArgumentException("Price: 1-1,000,000; quantity: 1-64; level: 1-100.");
        if(o.kind.equals("POKEMON")&&o.quantity!=1)throw new IllegalArgumentException("Pokemon offers must have quantity 1.");
        if(!Set.of("RANDOM","EXACT").contains(o.statMode)||o.ivs==null||o.ivs.length!=6)throw new IllegalArgumentException("Choose an exact or random Pokemon with six IV settings.");
        for(int iv:o.ivs)if(iv< -1||iv>31)throw new IllegalArgumentException("IVs must be 0-31, or Randomised.");
        for(String s:List.of(o.form,o.nature,o.ability,o.gender,o.heldItem))if(s.length()>120||!s.matches("[a-zA-Z0-9_:/ .-]*"))throw new IllegalArgumentException("Invalid Pokemon setting.");
        if(!Set.of("","MALE","FEMALE","GENDERLESS").contains(o.gender))throw new IllegalArgumentException("Invalid gender.");
    }
}
