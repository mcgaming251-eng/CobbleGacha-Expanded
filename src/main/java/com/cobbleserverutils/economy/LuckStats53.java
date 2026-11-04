package com.cobbleserverutils.economy;
import java.util.*;import java.nio.file.*;import com.cobbleserverutils.banner.BannerTestRuntime;
/** Counts observed outcomes only; guaranteed featured pulls never count as a 50/50 trial. */
public final class LuckStats53 {
 public static final class Stats {public long wins,trials,early,legends;}
 static final Map<String,Map<String,Stats>> all=new HashMap<>();static Path path;
 static final class Pending {boolean legendary,early,eligible;int fifty=-1;String wish;}
 static final ThreadLocal<Pending> pending=ThreadLocal.withInitial(Pending::new);
 public static void init(Path bank){all.clear();path=bank.resolve("luck53.json");if(Files.isRegularFile(path))try{var type=new com.google.gson.reflect.TypeToken<Map<String,Map<String,Stats>>>(){}.getType();Map<String,Map<String,Stats>> loaded=Economy67.JSON.fromJson(Files.readString(path),type);if(loaded!=null){for(var map:loaded.values())for(var s:map.values())if(s==null||s.wins<0||s.trials<s.wins||s.early<0||s.legends<s.early)throw new IllegalArgumentException("Invalid luck counters");all.putAll(loaded);}}catch(Exception e){path=null;System.err.println("[CobbleGacha] Luck data unreadable; tracking disabled to preserve file");}}
 public static void stop(){all.clear();path=null;pending.remove();}
 public static void begin(String wish,int tier,int pulls,int threshold){Pending p=new Pending();p.wish=wish;p.legendary=tier==4;p.early=p.legendary&&pulls*2L<threshold;pending.set(p);}
 public static void candidates(List<?> pool,int index,String tier){Pending p=pending.get();p.eligible=false;var b=BannerTestRuntime.byIndex(index);if(b==null||!b.fiftyFifty||!b.fiftyFiftyTier.equalsIgnoreCase(tier))return;
  try{var id=BannerTestRuntime.class.getDeclaredMethod("fullSpeciesId",Object.class);id.setAccessible(true);boolean featured=false,other=false;for(Object species:pool){if(BannerTestRuntime.isRateUp(b,(String)id.invoke(null,species)))featured=true;else other=true;}p.eligible=featured&&other;}catch(Exception ignored){}
 }
 public static void fifty(Object player,BannerTestRuntime.BannerDef banner,boolean loss){Pending p=pending.get();if(p.eligible&&!BannerTestRuntime.isGuaranteedForPlayer(player,banner))p.fifty=loss?0:1;}
 public static void complete(UUID player){Pending p=pending.get();pending.remove();if(path==null||p.wish==null||(!p.legendary&&p.fifty<0))return;Stats s=all.computeIfAbsent(player.toString(),k->new HashMap<>()).computeIfAbsent(p.wish,k->new Stats());record(s,p.legendary,p.early,p.fifty);try{BankStore67.atomic(path,Economy67.JSON.toJson(all));}catch(Exception e){System.err.println("[CobbleGacha] Could not persist luck counters: "+e);}}
 public static void record(Stats s,boolean legendary,boolean early,int fifty){if(legendary){s.legends++;if(early)s.early++;}if(fifty>=0){s.trials++;if(fifty==1)s.wins++;}}
 public static Map<String,Map<String,Stats>> snapshot(){Map<String,Map<String,Stats>> copy=new HashMap<>();all.forEach((id,map)->{Map<String,Stats> v=new HashMap<>();map.forEach((k,s)->{Stats n=new Stats();n.wins=s.wins;n.trials=s.trials;n.early=s.early;n.legends=s.legends;v.put(k,n);});copy.put(id,v);});return copy;}
 public static Stats sum(Map<String,Stats> map,String currency){if(map==null)return new Stats();if(Set.of("GACHA","SOLAR","LUNAR","VERDANT").contains(currency))return map.getOrDefault(currency,new Stats());Stats n=new Stats();for(Stats s:map.values()){n.wins+=s.wins;n.trials+=s.trials;n.early+=s.early;n.legends+=s.legends;}return n;}
 public static String rate(long successes,long samples){return samples==0?"NO DATA":String.format(Locale.ROOT,"%.0f%% (%d/%d)",100d*successes/samples,successes,samples);}
}
