package com.cobbleserverutils.economy;

import java.time.*;
import java.time.temporal.TemporalAdjusters;
import java.util.*;
import static com.cobbleserverutils.economy.ShopModel67.*;

/** Server-owned balancing rules for the Potential Prism. */
public final class PotentialPrismRules25 {
    private PotentialPrismRules25() {}
    private static PotentialPrismSettings SETTINGS=new PotentialPrismSettings();

    public static synchronized void configure(PotentialPrismSettings in){SETTINGS=copySettings(in);}
    public static synchronized PotentialPrismSettings settings(){return copySettings(SETTINGS);}

    public static PotentialPrismSettings copySettings(PotentialPrismSettings in){
        PotentialPrismSettings p=new PotentialPrismSettings();
        if(in==null)return p;
        p.enabled=in.enabled;
        p.targetIv=in.targetIv;
        p.statsPerUse=in.statsPerUse;
        p.prismsPerUse=in.prismsPerUse;
        p.statSelection=normSelection(in.statSelection);
        p.useLimitPeriod=normPeriod(in.useLimitPeriod);
        p.useLimit=in.useLimit;
        p.wishlightShopEnabled=in.wishlightShopEnabled;
        p.wishlightPrice=in.wishlightPrice;
        p.wishlightWeeklyStock=in.wishlightWeeklyStock;
        p.wishprismShopEnabled=in.wishprismShopEnabled;
        p.wishprismPrice=in.wishprismPrice;
        p.wishprismWeeklyStock=in.wishprismWeeklyStock;
        return p;
    }

    public static void validate(PotentialPrismSettings p){
        if(p==null)throw new IllegalArgumentException("Missing Potential Prism settings.");
        if(p.targetIv<1||p.targetIv>31)throw new IllegalArgumentException("Target IV must be 1-31.");
        if(p.statsPerUse<1||p.statsPerUse>6)throw new IllegalArgumentException("Stats per use must be 1-6.");
        if(p.prismsPerUse<1||p.prismsPerUse>64)throw new IllegalArgumentException("Prisms consumed per use must be 1-64.");
        String selection=p.statSelection==null?"":p.statSelection.toUpperCase(Locale.ROOT);
        if(!Set.of("RANDOM","LOWEST").contains(selection))throw new IllegalArgumentException("Invalid stat selection mode.");
        String period=p.useLimitPeriod==null?"":p.useLimitPeriod.toUpperCase(Locale.ROOT);
        if(!Set.of("NONE","WEEKLY","MONTHLY").contains(period))throw new IllegalArgumentException("Invalid use limit period.");
        if(p.useLimit<0||p.useLimit>100000)throw new IllegalArgumentException("Use limit must be 0-100,000.");
        if(!period.equals("NONE")&&p.useLimit<1)throw new IllegalArgumentException("Weekly/monthly use limit must be at least 1.");
        if(p.wishlightPrice<1||p.wishlightPrice>1_000_000)throw new IllegalArgumentException("Wishlight price must be 1-1,000,000.");
        if(p.wishprismPrice<1||p.wishprismPrice>1_000_000)throw new IllegalArgumentException("Wishprism price must be 1-1,000,000.");
        if(p.wishlightWeeklyStock<0||p.wishlightWeeklyStock>100000||p.wishprismWeeklyStock<0||p.wishprismWeeklyStock>100000)throw new IllegalArgumentException("Weekly shop stock must be 0-100,000. Use 0 for unlimited.");
    }

    private static String normSelection(String s){return "LOWEST".equalsIgnoreCase(s)?"LOWEST":"RANDOM";}
    private static String normPeriod(String s){if("WEEKLY".equalsIgnoreCase(s))return "WEEKLY";if("MONTHLY".equalsIgnoreCase(s))return "MONTHLY";return "NONE";}
    public static String selectionName(){return settings().statSelection;}
    public static String periodName(){return settings().useLimitPeriod;}

    public static long usePeriodStart(long epochMs){
        PotentialPrismSettings p=settings();
        if(p.useLimit<=0||p.useLimitPeriod.equals("NONE"))return 0L;
        if(p.useLimitPeriod.equals("WEEKLY"))return ShopDefaults86.weekStart(epochMs);
        ZonedDateTime z=Instant.ofEpochMilli(epochMs).atZone(ZoneOffset.UTC);
        return z.with(TemporalAdjusters.firstDayOfMonth()).toLocalDate().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli();
    }
    public static long nextUseReset(long epochMs){
        PotentialPrismSettings p=settings();
        if(p.useLimit<=0||p.useLimitPeriod.equals("NONE"))return 0L;
        long start=usePeriodStart(epochMs);
        if(p.useLimitPeriod.equals("WEEKLY"))return start+7L*24*60*60*1000;
        return Instant.ofEpochMilli(start).atZone(ZoneOffset.UTC).plusMonths(1).toInstant().toEpochMilli();
    }
    public static boolean normalizeUse(Wallet w,long now){
        if(w==null)return false;
        PotentialPrismSettings p=settings();String kind=p.useLimit<=0?"NONE":p.useLimitPeriod;long start=usePeriodStart(now);
        if(w.prismUseCount<0)w.prismUseCount=0;
        if(!Objects.equals(w.prismUsePeriod,kind)||w.prismUsePeriodStart!=start){w.prismUsePeriod=kind;w.prismUsePeriodStart=start;w.prismUseCount=0;return true;}
        return false;
    }
    public static int remainingUses(Wallet w,long now){
        PotentialPrismSettings p=settings();normalizeUse(w,now);
        if(p.useLimit<=0||p.useLimitPeriod.equals("NONE"))return -1;
        return Math.max(0,p.useLimit-w.prismUseCount);
    }
    public static boolean canUse(Wallet w,long now){int r=remainingUses(w,now);return r<0||r>0;}
    public static void incrementUse(Wallet w,long now){normalizeUse(w,now);PotentialPrismSettings p=settings();if(p.useLimit>0&&!p.useLimitPeriod.equals("NONE"))w.prismUseCount++;}
    public static void decrementUse(Wallet w,long now){normalizeUse(w,now);if(w.prismUseCount>0)w.prismUseCount--;}
    public static void resetUse(Wallet w,long now){PotentialPrismSettings p=settings();w.prismUsePeriod=p.useLimit<=0?"NONE":p.useLimitPeriod;w.prismUsePeriodStart=usePeriodStart(now);w.prismUseCount=0;}

    public static List<Integer> chooseStats(int[] ivs){
        PotentialPrismSettings p=settings();List<Integer> eligible=eligible(ivs,p.targetIv);
        if(p.statSelection.equals("LOWEST"))eligible.sort(Comparator.comparingInt(i->ivs[i]));
        else Collections.shuffle(eligible,java.util.concurrent.ThreadLocalRandom.current());
        int n=Math.min(p.statsPerUse,eligible.size());return new ArrayList<>(eligible.subList(0,n));
    }
}
