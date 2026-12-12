package com.cobbleserverutils.economy;
import com.cobbleserverutils.platform.loader.PlatformLoader;
import net.minecraft.*;import net.minecraft.server.MinecraftServer;
import com.cobbleserverutils.platform.networking.v1.*;import com.cobbleserverutils.platform.event.lifecycle.v1.ServerLifecycleEvents;import com.cobbleserverutils.platform.command.v2.CommandRegistrationCallback;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.google.gson.*;import java.util.*;import java.util.concurrent.*;import java.nio.file.*;

/** Read-only bank reporting. Never credits/debits wallets and never scans offline inventories. */
public final class BankServer52 {
 public static final String[] CURRENCIES={"GACHA","SOLAR","LUNAR","VERDANT","WISHSTONE","WISHLIGHT","WISHPRISM"};
 public static final class Request {public String query="",currency="GACHA";public int page;public boolean admin;public long sequence;public String action="QUERY",target="",token="",reason="";public long amount,expected;public long expectedLeaderboardRevision=-1;public boolean leaderboardEnabled=true,expectedLeaderboard=true;}
 public static final class Row {public String uuid="",name="";public Map<String,Long> bank=new LinkedHashMap<>(),carried=new LinkedHashMap<>();public boolean online;public int rank;public LuckStats53.Stats luck=new LuckStats53.Stats();}
 public static final class State {public boolean admin;public boolean sharedRankings;public SettingsSync.Status syncStatus;public boolean leaderboardEnabled=true;public long leaderboardRevision=-1;public boolean error,settingsOnly;public String message="",currency="GACHA";public int page,total;public long sequence,at;public List<Row> rows=new ArrayList<>();}
 private static final ExecutorService IO=Executors.newSingleThreadExecutor(r->{Thread t=new Thread(r,"CobbleGacha bank reports");t.setDaemon(true);return t;});
 private static final java.util.concurrent.atomic.AtomicInteger IN_FLIGHT=new java.util.concurrent.atomic.AtomicInteger();
 private static final Map<UUID,Long> requests=new HashMap<>();private static volatile Path directory;
 private static AdminHttp web;
 private static final Map<String,String> names=new ConcurrentHashMap<>();
 public static Map<String,Long> values(ShopModel67.Wallet w){Map<String,Long> out=new LinkedHashMap<>();for(var k:WishKind27.values())out.put(k.name(),k.balance(w));out.put("WISHSTONE",w.wishstone);out.put("WISHLIGHT",w.wishlight);out.put("WISHPRISM",w.wishprism);return out;}
 public static void validate(Request r){if(r!=null&&(!Set.of("QUERY","SET","ADD","REMOVE","LEADERBOARD","STATUS").contains(r.action==null?"":r.action)||(!r.admin&&!"QUERY".equals(r.action))))throw new IllegalArgumentException("Invalid or unauthorized bank action");if(r==null||r.query==null||r.query.length()>64||!Arrays.asList(CURRENCIES).contains(r.currency)||r.page<0||r.page>100000)throw new IllegalArgumentException("Invalid bank query");if(!r.admin&&!Set.of("GACHA","SOLAR","LUNAR","VERDANT").contains(r.currency))throw new IllegalArgumentException("Leaderboard is for wishes only");}
 static Row row(UUID id,String name,ShopModel67.Wallet w){Row r=new Row();r.uuid=id.toString();r.name=name;r.bank=values(w);return r;}
 public static State page(Collection<Row> input,Request request,boolean allowed){
  validate(request);if(request.admin&&!allowed)throw new IllegalArgumentException("OP permission required");State s=new State();s.admin=request.admin&&allowed;s.sharedRankings=SettingsSync.shared("rankings");s.leaderboardEnabled=Rankings58.enabled();s.leaderboardRevision=Rankings58.revision();s.sequence=request.sequence;s.at=System.currentTimeMillis();s.currency=request.currency;
  String q=request.query.toLowerCase(Locale.ROOT).strip();List<Row> ranked=input.stream().sorted(Comparator.<Row>comparingLong(r->r.bank.getOrDefault(request.currency,0L)).reversed().thenComparing(r->r.name,String.CASE_INSENSITIVE_ORDER).thenComparing(r->r.uuid)).toList();Map<Row,Integer> positions=new IdentityHashMap<>();for(int i=0;i<ranked.size();i++)positions.put(ranked.get(i),i+1);
  List<Row> rows=ranked.stream().filter(r->q.isEmpty()||r.name.toLowerCase(Locale.ROOT).contains(q)||(s.admin&&r.uuid.toLowerCase(Locale.ROOT).startsWith(q))).toList();
  s.total=rows.size();s.page=Math.min(request.page,Math.max(0,(s.total-1)/10));for(int i=s.page*10;i<Math.min(rows.size(),s.page*10+10);i++){Row old=rows.get(i),copy=new Row();copy.name=old.name;copy.rank=positions.get(old);copy.online=old.online;copy.luck=old.luck;if(s.admin){copy.uuid=old.uuid;copy.bank=new LinkedHashMap<>(old.bank);copy.carried=new LinkedHashMap<>(old.carried);}else copy.bank.put(s.currency,old.bank.getOrDefault(s.currency,0L));s.rows.add(copy);}return s;
 }
 static String shortName(String name){return name.substring(0,Math.min(name.length(),64));}
 static void knownNames(Path bank){
  for(Path file:List.of(Path.of("usercache.json"),bank.resolve("profiles52.json")))try{if(Files.isRegularFile(file)&&Files.size(file)<8_000_000){JsonElement data=JsonParser.parseString(Files.readString(file));if(data.isJsonArray())for(var e:data.getAsJsonArray()){var o=e.getAsJsonObject();names.putIfAbsent(UUID.fromString(o.get("uuid").getAsString()).toString(),shortName(o.get("name").getAsString()));}else for(var e:data.getAsJsonObject().entrySet())names.putIfAbsent(UUID.fromString(e.getKey()).toString(),shortName(e.getValue().getAsString()));}}catch(Exception ignored){}
 }
 static CompletableFuture<State> query(MinecraftServer server,Request request,boolean allowed){
  validate(request);try{Rankings58.allow(request.admin,allowed);}catch(Exception e){return CompletableFuture.failedFuture(e);}
  Path bank=directory;if(bank==null)return CompletableFuture.failedFuture(new IllegalStateException("Bank unavailable"));Map<UUID,ShopModel67.Wallet> live=Economy67.bankSnapshot52();var luck=LuckStats53.snapshot();Map<String,Map<String,Long>> inventory=new HashMap<>();Set<String> online=new HashSet<>();
  for(var p:server.getPlayerList().getPlayers()){String id=p.getUUID().toString();names.put(id,p.getName().getString());online.add(id);var w=Economy67.bankOnly52(p);live.put(p.getUUID(),w);Map<String,Long> carried=new LinkedHashMap<>();if(request.admin&&allowed)for(String c:CURRENCIES){String currency=c.equals("GACHA")?"WISH":c;carried.put(c,Math.max(0,Economy67.balance(p,currency)-values(w).get(c)));}inventory.put(id,carried);}
  if(IN_FLIGHT.incrementAndGet()>2){IN_FLIGHT.decrementAndGet();return CompletableFuture.failedFuture(new IllegalStateException("Bank reports are busy; try again shortly"));}
  return CompletableFuture.supplyAsync(()->{knownNames(bank);BankReportStore52.Snapshot snapshot;
   try{snapshot=BankReportStore52.read(bank,live,new HashMap<>(names));}catch(Exception ex){throw new CompletionException(ex);}
   snapshot.rows().forEach(r->{r.luck=LuckStats53.sum(luck.get(r.uuid),request.currency);r.online=online.contains(r.uuid);r.carried=inventory.getOrDefault(r.uuid,Map.of());});State s=page(snapshot.rows(),request,allowed);s.message="Banked balances only. "+(snapshot.skipped()>0?snapshot.skipped()+" unreadable wallet(s) skipped; no data changed.":"Offline inventories are not inspected.");
   if(s.admin)s.message+=" Rankings: "+SettingsSync.scope("rankings")+".";
   try{BankStore67.atomic(bank.resolve("profiles52.json"),Economy67.JSON.toJson(new TreeMap<>(names)));}catch(Exception ignored){}return s;
  },IO).whenComplete((value,error)->IN_FLIGHT.decrementAndGet());
 }
 static State settings(net.minecraft.server.level.ServerPlayer p,long sequence){var s=new State();s.admin=p.hasPermissions(2);s.sequence=sequence;s.leaderboardEnabled=Rankings58.enabled();s.leaderboardRevision=Rankings58.revision();return s;}
 static void send(net.minecraft.server.level.ServerPlayer p,State state){ServerPlayNetworking.send(p,new BankReply52(Economy67.JSON.toJson(state)));}
 static void error(net.minecraft.server.level.ServerPlayer p,Request r,Throwable ex){var s=settings(p,r.sequence);s.error=true;s.message=(ex.getCause()==null?ex.getMessage():ex.getCause().getMessage());send(p,s);}
 static void toggle(net.minecraft.server.level.ServerPlayer p,Request r,MinecraftServer server)throws Exception{
  if(!r.admin||!p.hasPermissions(2))throw new IllegalArgumentException("OP permission required");
  if(r.expectedLeaderboardRevision<0)throw new IllegalArgumentException("Refresh before changing rankings");
  Rankings58.set(r.leaderboardEnabled,r.expectedLeaderboard,r.expectedLeaderboardRevision);
  // Push only the public setting; no wallet scan, private rows or expensive full wish snapshot.
  for(var online:server.getPlayerList().getPlayers()){var update=settings(online,0);update.settingsOnly=true;send(online,update);}
  var ack=settings(p,r.sequence);ack.settingsOnly=true;ack.message="Public rankings "+(ack.leaderboardEnabled?"enabled":"disabled")+". Saved.";send(p,ack);
 }
 static void broadcastRankings(MinecraftServer server){
  for(var player:server.getPlayerList().getPlayers()){
   try{var state=settings(player,0);state.settingsOnly=true;send(player,state);}
   catch(RuntimeException e){System.getLogger("CobbleGacha/Admin").log(System.Logger.Level.WARNING,"Could not update a rankings client",e);}
  }
 }
 private static CompletableFuture<?> webRequest(MinecraftServer server, Request r){
  CompletableFuture<Object> result=new CompletableFuture<>();
  server.execute(()->{
   if(result.isDone())return;
   try{
    if(r.action.equals("STATUS")){
     result.complete(SettingsSync.status());
     return;
    }
    if(r.action.equals("QUERY")){
     query(server,r,true).whenComplete((state,error)->{
      if(error==null)result.complete(state);else result.completeExceptionally(error);
     });
     return;
    }
    if(r.action.equals("LEADERBOARD")){
     if(r.expectedLeaderboardRevision<0)throw new IllegalArgumentException("Refresh before changing rankings");
     Rankings58.set(r.leaderboardEnabled,r.expectedLeaderboard,r.expectedLeaderboardRevision);
     if(!SettingsSync.shared("rankings"))broadcastRankings(server);
     result.complete(Map.of("message","Rankings setting saved"));
     return;
    }
    UUID target=UUID.fromString(r.target);
    long balance=Economy67.adminBank53(target,r.currency,r.action,r.amount,r.expected,r.token,"web-admin",r.reason);
    for(var player:server.getPlayerList().getPlayers())if(player.getUUID().equals(target)){
     try{WishTypes27.sync(player);}
     catch(RuntimeException e){System.getLogger("CobbleGacha/Admin").log(System.Logger.Level.WARNING,"Wallet saved but client sync failed",e);}
    }
    result.complete(Map.of("message","Wallet saved","balance",balance));
   }catch(Exception e){result.completeExceptionally(e);}
  });
  return result;
 }
 public static void register(){Rankings58.load();
  PayloadTypeRegistry.playC2S().register(BankRequest52.TYPE,BankRequest52.CODEC);PayloadTypeRegistry.playS2C().register(BankReply52.TYPE,BankReply52.CODEC);
  ServerLifecycleEvents.SERVER_STARTED.register(s->{directory=s.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).resolve("data/cobblegacha-bank");requests.clear();names.clear();LuckStats53.init(directory);
   if(s instanceof net.minecraft.server.dedicated.DedicatedServer)web=AdminHttp.open(PlatformLoader.getInstance().getConfigDir().resolve("cobblegacha"), s::execute, r->webRequest(s,r));
  });
  ServerLifecycleEvents.SERVER_STOPPED.register(s->{if(web!=null){web.close();web=null;}directory=null;requests.clear();names.clear();LuckStats53.stop();});
  ServerPlayNetworking.registerGlobalReceiver(BankRequest52.TYPE,(packet,ctx)->ctx.server().execute(()->{var p=ctx.player();Request r=new Request();try{if(packet.json().length()>1024)throw new IllegalArgumentException("Query too long");r=Economy67.JSON.fromJson(packet.json(),Request.class);validate(r);ModPermissions.bankRequest(p,r);Rankings58.allow(r.admin,p.hasPermissions(2));if(r.action.equals("STATUS")){
     State reply=settings(p,r.sequence);reply.syncStatus=SettingsSync.status();send(p,reply);return;
    }if(r.action.equals("LEADERBOARD")){toggle(p,r,ctx.server());return;}long now=System.currentTimeMillis();if(now-requests.getOrDefault(p.getUUID(),0L)<500)throw new IllegalArgumentException("Please wait a moment, then try again");requests.put(p.getUUID(),now);String outcome="";if(!"QUERY".equals(r.action)){

 if(!r.admin||!p.hasPermissions(2))throw new IllegalArgumentException("OP permission required");
 if(r.reason==null||r.reason.isBlank()||r.reason.length()>120)throw new IllegalArgumentException("An audit reason is required (1-120 characters)");
 long balance=Economy67.adminBank53(UUID.fromString(r.target),r.currency,r.action,r.amount,r.expected,r.token,p.getUUID().toString(),r.reason);outcome="Saved "+r.currency+" bank: "+balance+". ";
 for(var onlinePlayer:ctx.server().getPlayerList().getPlayers())if(onlinePlayer.getUUID().toString().equals(r.target))try{WishTypes27.sync(onlinePlayer);}catch(Exception syncFailure){System.err.println("[CobbleGacha] Bank saved; player sync failed: "+syncFailure);}
 }String resultMessage=outcome;Request sent=r;query(ctx.server(),r,p.hasPermissions(2)).whenComplete((state,ex)->ctx.server().execute(()->{if(!sent.admin&&!Rankings58.enabled()){error(p,sent,new IllegalStateException("Public rankings are disabled by the server"));return;}if(p.hasPermissions(2)||!sent.admin){if(ex!=null){if(resultMessage.isEmpty())error(p,sent,ex);else{State saved=new State();saved.sequence=sent.sequence;saved.admin=true;saved.leaderboardEnabled=Rankings58.enabled();saved.leaderboardRevision=Rankings58.revision();saved.message=resultMessage+"Saved successfully, but the report refresh failed. Refresh to reload.";ServerPlayNetworking.send(p,new BankReply52(Economy67.JSON.toJson(saved)));}}else {state.leaderboardEnabled=Rankings58.enabled();state.leaderboardRevision=Rankings58.revision();state.message=resultMessage+state.message;ServerPlayNetworking.send(p,new BankReply52(Economy67.JSON.toJson(state)));}}else error(p,sent,new IllegalArgumentException("OP permission required"));}));}catch(Exception ex){error(p,r==null?new Request():r,ex);}}));
  CommandRegistrationCallback.EVENT.register((d,access,env)->d.register(net.minecraft.commands.Commands.literal("gachabank")
   .then(net.minecraft.commands.Commands.literal("top").executes(c->command(c.getSource(),false,"GACHA","")).then(net.minecraft.commands.Commands.argument("wish",StringArgumentType.word()).suggests((c,b)->{for(var k:WishKind27.values())b.suggest(k.name());return b.buildFuture();}).executes(c->command(c.getSource(),false,StringArgumentType.getString(c,"wish").toUpperCase(Locale.ROOT),""))))
   .then(net.minecraft.commands.Commands.literal("player").requires(s->s.hasPermission(2)).then(net.minecraft.commands.Commands.argument("name_or_uuid",StringArgumentType.word()).executes(c->command(c.getSource(),true,"GACHA",StringArgumentType.getString(c,"name_or_uuid")))))));
 }
 static int command(net.minecraft.commands.CommandSourceStack source,boolean admin,String currency,String text){Request r=new Request();r.admin=admin;r.currency=currency;r.query=text;try{query(source.getServer(),r,source.hasPermission(2)).whenComplete((s,e)->source.getServer().execute(()->{if(admin&&!source.hasPermission(2))return;if(!admin&&!Rankings58.enabled()){source.sendSuccess(()->net.minecraft.network.chat.Component.literal("Public rankings are disabled by the server"),false);return;}if(e!=null){source.sendSuccess(()->net.minecraft.network.chat.Component.literal("Bank lookup failed: "+e.getMessage()),false);return;}source.sendSuccess(()->net.minecraft.network.chat.Component.literal("Wish bank / "+currency+" / "+s.total+" match(es)"),false);for(var row:s.rows)source.sendSuccess(()->net.minecraft.network.chat.Component.literal(row.name+" / "+(admin?row.uuid+" / "+row.bank:row.bank.get(currency)+" banked wishes")),false);}));return 1;}catch(Exception ex){source.sendSuccess(()->net.minecraft.network.chat.Component.literal(ex.getMessage()),false);return 0;}}
}
