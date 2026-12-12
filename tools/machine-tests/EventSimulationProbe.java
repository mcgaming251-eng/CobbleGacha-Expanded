package machinetest;
import com.cobbleserverutils.*;
import com.cobbleserverutils.banner.*;
import com.cobbleserverutils.economy.*;
import com.cobbleserverutils.machine.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.*;
import net.minecraft.server.network.*;
import net.minecraft.network.*;
import net.minecraft.network.protocol.PacketFlow;
import java.nio.file.*;
import java.util.*;
public final class EventSimulationProbe {
    private static int checks;
    private static void check(boolean ok,String message){checks++;if(!ok)throw new AssertionError(message);}
    private static void due(MinecraftServer server)throws Exception{var f=EventManager.class.getDeclaredField("store");f.setAccessible(true);var store=(EventStore)f.get(null);var j=EventStore.class.getDeclaredField("journal");j.setAccessible(true);((EventStore.Journal)j.get(store)).endsAt=System.currentTimeMillis()-1;var tick=EventManager.class.getDeclaredField("nextTick");tick.setAccessible(true);tick.setLong(null,0);EventManager.tick(server);}
    public static void run(MinecraftServer server)throws Exception{
        var profile=new com.mojang.authlib.GameProfile(UUID.randomUUID(),"EventModerator");var p=new ServerPlayer(server,server.overworld(),profile,ClientInformation.createDefault());p.connection=new ServerGamePacketListenerImpl(server,new Connection(PacketFlow.SERVERBOUND),p,CommonListenerCookie.createInitial(profile,false)){@Override public void send(net.minecraft.network.protocol.Packet<?> packet){}};
        Path root=Path.of("config/cobblegacha");var policy=root.resolve("permissions.json");String oldPolicy=Files.readString(policy);var backups=new HashMap<Path,String>();
        for(String name:List.of("events.json","event-runtime.json","cobbleserverutils-banners.properties","cobbleserverutils-auto-rotation.properties","cobblegacha-auto-shop.json","cobblegacha-shop.json","cobblegacha-quests.json")){Path file=root.resolve(name);backups.put(file,Files.exists(file)?Files.readString(file):null);}
        try{
            EventManager.attach(server);var response=new java.util.concurrent.atomic.AtomicReference<MachineWire.View>();MachineWire.reply=(player,view)->response.set(view);var r=new MachineWire.Request();r.action="EVENT_LIST";EventManager.handle(p,r);check(response.get().events==null,"ordinary player cannot read event library");
            ModPermissions.assign(p.getUUID(),"role","manager",true);ModPermissions.assign(p.getUUID(),"grant","cobblegacha.events.manage",true);ModPermissions.assign(p.getUUID(),"grant","cobblegacha.banners.simulate",true);
            Path banners=root.resolve("cobbleserverutils-banners.properties");String id=BannerTestRuntime.byIndex(0).id,prefix="banner."+id+".";String text=backups.get(banners)+"\n"+prefix+"customPools=true\n"+prefix+"fiftyFifty=false\n";
            for(int t=0;t<5;t++)text+=prefix+"rarityEnabled."+BannerTuning.TIERS[t]+"="+(t==0)+"\n"+prefix+"items."+BannerTuning.TIERS[t]+"="+(t==0?"minecraft:diamond":"minecraft:air")+"\n"+prefix+"pokemon."+BannerTuning.TIERS[t]+"=\n";
            Files.writeString(banners,text);BannerTestRuntime.reload();var data=PlayerDataStore.INSTANCE.get(p);data.setPitySinceEpic(49);data.setPitySinceUltra(179);data.setPitySinceLegendary(349);long pulls=data.getTotalPulls();
            var model=BannerSimulation.model(id,p.registryAccess());var report=BannerSimulation.submit(model,100_000,10,44).get(10,java.util.concurrent.TimeUnit.SECONDS);
            check(report.valid&&report.tiers[0]==100_000,"actual configured Common-only banner simulates 100,000 draws");check(p.getInventory().isEmpty()&&data.getTotalPulls()==pulls&&data.getPitySinceLegendary()==349,"simulation changes no inventory, history total or saved pity");
            var invalid=model;invalid.pools.get(0).clear();check(!PullSimulation.run(invalid,100,1,3).valid,"invalid enabled prize pool warns without draws");
            var d=new EventStore.Draft();d.id="integration_event";d.name="Integration Event";d.categories=List.of("banners","shop","quests","templates");d.durationMs=60_000;
            var captured=EventManager.run("EVENT_CAPTURE","","",d,false);var e=captured.events.stream().filter(a->a.id.equals(d.id)).findFirst().orElseThrow();check(EventManager.view(d.id).preview.stream().anyMatch(a->a.contains("entries")),"preview includes bundle contents");check(captured.active.isEmpty(),"capture does not activate event");
            var activeSync=SettingsSync.class.getDeclaredField("active");activeSync.setAccessible(true);Object previousSync=activeSync.get(null);var ctor=SettingsSync.class.getDeclaredConstructors()[0];ctor.setAccessible(true);var bindings=new HashMap<String,Object>();bindings.put("banners",null);try{activeSync.set(null,ctor.newInstance(null,bindings));boolean blocked=false;try{EventManager.run("EVENT_START",e.id,e.revision,null,false);}catch(IllegalStateException expected){blocked=expected.getMessage().contains("SQL-shared");}check(blocked&&EventManager.view(e.id).active.isEmpty(),"local event cannot overwrite SQL-shared settings");}finally{activeSync.set(null,previousSync);}
            Path auto=root.resolve("cobblegacha-auto-shop.json");var settings=com.google.gson.JsonParser.parseString(Files.readString(auto)).getAsJsonObject();settings.addProperty("bannerPokemonPrice",999);Files.writeString(auto,settings.toString());
            var started=EventManager.run("EVENT_START",e.id,e.revision,null,false);check(started.active.equals(e.id)&&EventManager.pausesBanners(),"event starts and pauses automatic rotation");check(ShopDefaults86.settings().bannerPokemonPrice==750,"captured shop configuration applied in memory");
            EventManager.detach();check(EventManager.pausesBanners(),"persisted active journal protects banner maintenance before server attachment");EventManager.attach(server);check(EventManager.view(e.id).active.equals(e.id),"active event survives service restart");
            settings.addProperty("bannerPokemonPrice",888);Files.writeString(auto,settings.toString());var active=EventManager.view(e.id);var stopped=EventManager.run("EVENT_FINISH",e.id,active.runtimeRevision,null,false);check(stopped.phase.equals("RECOVERY"),"end preserves conflicting newer edit");check(Files.readString(auto).contains("888"),"newer shop price is not overwritten");
            EventManager.run("EVENT_FINISH",e.id,stopped.runtimeRevision,null,true);check(EventManager.view(e.id).active.isEmpty()&&!EventManager.pausesBanners(),"reviewed keep-newer completes recovery");
            e=EventManager.view(e.id).events.stream().filter(a->a.id.equals(d.id)).findFirst().orElseThrow();EventManager.run("EVENT_START",e.id,e.revision,null,false);due(server);check(EventManager.view(e.id).active.isEmpty(),"scheduled-end tick restores automatically");check(ShopDefaults86.settings().bannerPokemonPrice==888,"automatic restoration reloads previous live shop setting");
            e=EventManager.view(e.id).events.stream().filter(a->a.id.equals(d.id)).findFirst().orElseThrow();d.expected=e.revision;d.startsAt=System.currentTimeMillis()+60_000;EventManager.run("EVENT_SCHEDULE",e.id,e.revision,d,false);
            var sf=EventManager.class.getDeclaredField("store");sf.setAccessible(true);Object store=sf.get(null);var dbf=EventStore.class.getDeclaredField("db");dbf.setAccessible(true);Object db=dbf.get(store);var ef=db.getClass().getDeclaredField("events");ef.setAccessible(true);((EventStore.Event)((Map<?,?>)ef.get(db)).get(d.id)).startsAt=System.currentTimeMillis()-1000;var nt=EventManager.class.getDeclaredField("nextTick");nt.setAccessible(true);nt.setLong(null,0);EventManager.tick(server);check(EventManager.view(d.id).active.equals(d.id),"scheduler tick starts a due saved event");due(server);check(EventManager.view(d.id).active.isEmpty(),"scheduled event finishes and restores automatically");
            check(data.getPitySinceEpic()==49&&data.getPitySinceUltra()==179&&data.getPitySinceLegendary()==349,"event lifecycle preserves player pity");
            boolean refused=false;try{EventManager.web("{\"action\":\"EVENT_DELETE\",\"id\":\"integration_event\"}","fixture");}catch(IllegalArgumentException expected){refused=true;}check(refused,"web mutations require activity reason");
            Files.writeString(Path.of("event-simulation-result.txt"),"PASS: "+checks+" live checks: non-op access boundaries, 100,000 configured read-only pulls, invalid-pool warnings, capture/preview, shop application, scheduler pause, service restart, conflict recovery, automatic restoration and player pity preservation.\n");
        }finally{
            for(var b:backups.entrySet())if(b.getValue()==null)Files.deleteIfExists(b.getKey());else Files.writeString(b.getKey(),b.getValue());Files.writeString(policy,oldPolicy);ModPermissions.reload();EventManager.detach();EventManager.attach(server);BannerTestRuntime.reload();
            var apply=Economy67.class.getDeclaredMethod("applySharedAutoShop",String.class);apply.setAccessible(true);apply.invoke(null,Files.readString(root.resolve("cobblegacha-auto-shop.json")));
        }
    }
}
