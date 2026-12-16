package com.cobbleserverutils.economy;
import com.cobbleserverutils.*;
import com.cobbleserverutils.banner.BannerTestRuntime;
import net.minecraft.*;
import com.cobbleserverutils.platform.networking.v1.*;
import java.nio.file.*;
import java.util.*;

/** Separate persistent pity buckets; the old fields remain the global bucket. */
public final class Pity28 {
 public static final class Settings {
  public long networkRevision=-1;
  public String mode="GLOBAL";
  public boolean regularWishOnly=false;
  public Map<String,int[]> thresholds=new LinkedHashMap<>();
 }
 public static final class View {
  public Settings settings;
  public Map<String,int[]> counters=new LinkedHashMap<>();
  public Map<String,List<GachaEntry>> history=new LinkedHashMap<>();
  /** Epic and better pulls from before the latest ones in history, oldest first, for the rarity filter. */
  public List<GachaEntry> older=new ArrayList<>();
  public Map<String,Long> totals=new LinkedHashMap<>();
  public Map<String,long[]> tally=new LinkedHashMap<>();
  public String message="";
 }
 private static Path path(){try{var f=BannerTestRuntime.class.getDeclaredField("CONFIG_FILE");f.setAccessible(true);return ((Path)f.get(null)).resolveSibling("wish-pity28.json");}catch(Exception e){throw new IllegalStateException(e);}}
 public static Settings settings(){
  Path p=path();if(!Files.exists(p))return new Settings();
  try(var r=Files.newBufferedReader(p)){Settings s=Economy67.JSON.fromJson(r,Settings.class);validate(s);return s;}catch(Exception e){throw new IllegalStateException("Cannot read wish pity settings",e);}
 }
 public static boolean enabled(Settings s,WishKind27 kind){return !s.regularWishOnly||kind==WishKind27.GACHA;}
 public static WishKind27 effective(Settings s,WishKind27 kind){return s.regularWishOnly?WishKind27.GACHA:kind;}
 public static boolean offerEnabled(Settings s,ShopModel67.Offer offer){if(!s.regularWishOnly||!offer.kind.equals("ITEM"))return true;for(var kind:WishKind27.values())if(kind!=WishKind27.GACHA&&offer.value.equals("cobbleserverutils:"+kind.itemId))return false;return true;}
 public static void validate(Settings s){
  if(s==null||!Set.of("GLOBAL","WISH_TYPE").contains(s.mode)||s.thresholds==null)throw new IllegalArgumentException("Invalid pity mode");
  for(var e:s.thresholds.entrySet()){
   if(!e.getKey().equals("GLOBAL"))WishKind27.valueOf(e.getKey());
   if(e.getValue()==null||e.getValue().length!=3)throw new IllegalArgumentException("Three thresholds required");
   for(int n:e.getValue())if(n<1||n>100000)throw new IllegalArgumentException("Thresholds must be 1 to 100000");
  }
 }
 public static int[] limits(Settings s,String key,int[] fallback){return s.thresholds.getOrDefault(key,s.thresholds.getOrDefault("GLOBAL",fallback)).clone();}
 public static int[] fallback(){var c=ServerUtils.INSTANCE.getConfig();return new int[]{c.getPityEpicPulls(),c.getPityUltraPulls(),c.getPityLegendaryPulls()};}
 static void maps(PlayerData d){if(d.wishPity28==null)d.wishPity28=new HashMap<>();if(d.wishHistory28==null)d.wishHistory28=new HashMap<>();if(d.wishPulls28==null)d.wishPulls28=new HashMap<>();}
 public static int[] counters(PlayerData d,String key){maps(d);return key.equals("GLOBAL")?new int[]{d.getPitySinceEpic(),d.getPitySinceUltra(),d.getPitySinceLegendary()}:d.wishPity28.getOrDefault(key,new int[3]).clone();}
 public static int advance(PlayerData d,Settings s,String wish,int[] defaults,double random,double epic,double rare){
  String key=s.mode.equals("GLOBAL")?"GLOBAL":wish;int[] c=counters(d,key),m=limits(s,key,defaults);
  double[] rates=bannerRates();
  int[] result=rollBanner(c,m,random,rates==null?new double[]{Math.max(0,100-2.7-epic-rare),rare,epic,1.8,.9}:rates);
  LuckStats53.begin(wish,result[0],c[2]+1,m[2]);
  if(key.equals("GLOBAL")){d.setPitySinceEpic(result[1]);d.setPitySinceUltra(result[2]);d.setPitySinceLegendary(result[3]);}
  else d.wishPity28.put(key,new int[]{result[1],result[2],result[3]});
  return result[0];
 }
 public static double[] bannerRates(){try{return (double[])Class.forName("com.cobbleserverutils.machine.BannerTuning").getMethod("currentWeights").invoke(null);}catch(ReflectiveOperationException e){throw new IllegalStateException("Cannot resolve banner rates",e);}}
 public static int[] rollBanner(int[] counters,int[] limits,double random,double[] rates){try{return (int[])Class.forName("com.cobbleserverutils.machine.BannerTierRules").getMethod("rollCurrent",int[].class,int[].class,double.class,double[].class).invoke(null,counters,limits,random,rates);}catch(ReflectiveOperationException e){throw new IllegalStateException("Cannot resolve enabled banner tiers",e);}}
 public static GachaTier roll(PlayerData d){var c=ServerUtils.INSTANCE.getConfig();return GachaTier.Companion.byOrdinal(advance(d,settings(),WishTypes27.selected().name(),fallback(),java.util.concurrent.ThreadLocalRandom.current().nextDouble()*100,c.getChanceEpicPercent(),c.getChanceRarePercent()));}
 public static void record(PlayerData d,GachaEntry e,String wish,int cap){maps(d);e.wishType28=wish;var list=d.wishHistory28.computeIfAbsent(wish,k->new ArrayList<>());list.add(e);while(list.size()>Math.max(1,cap))list.remove(0);d.wishPulls28.merge(wish,1L,Long::sum);}
 /** Pulls kept per player and wish. */
 public static int kept(){return com.cobbleserverutils.machine.ServerSettings.get().historyEntries;}
 public static boolean shiny(String desc){return desc!=null&&desc.contains(") SHINY");}
 /** Starts the lifetime counts from what older versions saved. now is the pull being recorded, already in the totals. */
 private static void tally(PlayerData d,UUID id,GachaEntry now){
  if(d.wishTally28!=null)return;
  maps(d);Map<String,long[]> out=new HashMap<>();boolean legend=now!=null&&now.getTier().equals("LENDARIO"),ultra=now!=null&&now.getTier().equals("ULTRA");
  Map<String,LuckStats53.Stats> luck=LuckStats53.all.getOrDefault(id.toString(),Map.of());boolean shared=settings().mode.equals("GLOBAL");
  List<String> keys=new ArrayList<>(List.of("GLOBAL"));for(var k:WishKind27.values())keys.add(k.name());
  for(String key:keys){
   boolean all=key.equals("GLOBAL");List<GachaEntry> list=all?d.getHistory():d.wishHistory28.getOrDefault(key,List.of());
   long total=all?d.getTotalPulls()-(now==null?0:1):d.wishPulls28.getOrDefault(key,0L);long[] t=new long[4];
   for(int i=0;i<list.size();i++){var e=list.get(i);if(e.getTier().equals("LENDARIO")){t[0]++;t[3]=total-(list.size()-1-i);}if(e.getTier().equals("ULTRA"))t[1]++;if(shiny(e.getDesc()))t[2]++;}
   if(all){t[0]=Math.max(t[0],d.getTotalLegendary()-(legend?1:0));t[1]=Math.max(t[1],d.getTotalUltra()-(ultra?1:0));}
   else if(luck.containsKey(key))t[0]=Math.max(t[0],luck.get(key).legends);
   // Pity remembers the last legendary for longer than the old history did.
   if(now==null&&t[3]==0&&t[0]>0&&all==shared)t[3]=Math.max(0,total-counters(d,key)[2]);
   out.put(key,t);
  }
  d.wishTally28=out;
 }
 private static void count(PlayerData d,String key,GachaEntry e,long total){
  long[] t=d.wishTally28.computeIfAbsent(key,k->new long[4]);
  if(e.getTier().equals("LENDARIO")){t[0]++;t[3]=total;}if(e.getTier().equals("ULTRA"))t[1]++;if(shiny(e.getDesc()))t[2]++;
 }
 public static void tag(GachaEntry e,net.minecraft.server.level.ServerPlayer p){var d=PlayerDataStore.INSTANCE.get(p);String wish=WishTypes27.selected().name();tally(d,p.getUUID(),e);LuckStats53.complete(p.getUUID());record(d,e,wish,kept());count(d,"GLOBAL",e,d.getTotalPulls());count(d,wish,e,d.wishPulls28.get(wish));}
 public static final int SENT=140,SENT_OLDER=60;
 private static GachaEntry brief(GachaEntry e){String desc=e.getDesc();var copy=new GachaEntry(e.getTime(),e.getTier(),desc.substring(0,Math.min(512,desc.length())));copy.wishType28=e.wishType28;return copy;}
 public static List<GachaEntry> historyView(List<GachaEntry> source){
  // Bound network size independently of an administrator's on-disk retention setting.
  List<GachaEntry> out=new ArrayList<>();
  for(int i=Math.max(0,source.size()-SENT);i<source.size();i++)out.add(brief(source.get(i)));return out;
 }
 /** The latest pulls of each rarity worth looking for that historyView leaves out, oldest first. */
 public static List<GachaEntry> olderView(List<GachaEntry> source){
  List<GachaEntry> out=new ArrayList<>();Map<String,Integer> kept=new HashMap<>();
  for(int i=source.size()-SENT-1;i>=0;i--){var e=source.get(i);String tier=e.getTier();if(!Set.of("EPICO","ULTRA","LENDARIO").contains(tier)||kept.merge(tier,1,Integer::sum)>SENT_OLDER)continue;out.add(brief(e));}
  Collections.reverse(out);return out;
 }
 public static View view(PlayerData d,UUID id){
  maps(d);tally(d,id,null);View v=new View();v.settings=settings();v.settings.thresholds.putIfAbsent("GLOBAL",fallback());v.counters.put("GLOBAL",counters(d,"GLOBAL"));v.history.put("GLOBAL",historyView(d.getHistory()));v.older=olderView(d.getHistory());v.totals.put("GLOBAL",d.getTotalPulls());v.tally.putAll(d.wishTally28);
  for(var k:WishKind27.values()){v.counters.put(k.name(),counters(d,k.name()));v.history.put(k.name(),historyView(d.wishHistory28.getOrDefault(k.name(),List.of())));v.totals.put(k.name(),d.wishPulls28.getOrDefault(k.name(),0L));}return v;
 }
 public static void register(){
  PayloadTypeRegistry.playC2S().register(PityRequest28.TYPE,PityRequest28.CODEC);
  ServerPlayNetworking.registerGlobalReceiver(PityRequest28.TYPE,(packet,ctx)->ctx.server().execute(()->{
   var p=ctx.player();if(!p.hasPermissions(2))return;
   String message;
   try{
    if(packet.json().length()>4096)throw new IllegalArgumentException("Settings too large");
    var s=Economy67.JSON.fromJson(packet.json(),Settings.class);validate(s);Path dest=path();Files.createDirectories(dest.getParent());Path tmp=Files.createTempFile(dest.getParent(),"wish-pity-",".tmp");
    try{Files.writeString(tmp,Economy67.JSON.toJson(s));Files.move(tmp,dest,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}finally{Files.deleteIfExists(tmp);}
    message="Pity settings saved. Existing progress is preserved.";
    for(var online:ctx.server().getPlayerList().getPlayers())if(online!=p)WishTypes27.sync(online);
   }catch(Exception e){message="Could not save pity settings: "+e.getMessage();}
   WishTypes27.sync(p);p.displayClientMessage(net.minecraft.network.chat.Component.literal(message),false);
  }));
 }
}
