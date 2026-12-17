package com.cobbleserverutils.machine;

import com.cobbleserverutils.banner.*;
import com.cobbleserverutils.economy.*;
import com.cobbleserverutils.quest.QuestFrameworkConfig;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import java.nio.file.*;
import java.time.Clock;
import java.util.*;

/** Game-thread event orchestration. Local settings only; SQL-shared categories are explicitly refused. */
public final class EventManager {
    public static final class Summary {
        public String id,name,revision,status,message;public List<String> categories;public long startsAt,durationMs;public int files;
        Summary(EventStore.Event e){id=e.id;name=e.name;revision=e.revision;status=e.status;message=e.message;categories=e.categories;startsAt=e.startsAt;durationMs=e.durationMs;files=e.files.size();}
    }
    public static final class View {
        public List<Summary> events=new ArrayList<>();public List<String> preview=new ArrayList<>();
        public String selected="",message="",active="",phase="",runtimeRevision="";public long endsAt,serverTime;
    }
    private static EventStore store;private static MinecraftServer server;private static long nextTick;private static String failure="";
    private EventManager(){}
    public static void attach(MinecraftServer running){server=running;store=null;failure="";nextTick=0;try{library();if(store.runtime()!=null&&store.runtime().phase.equals("APPLYING")){store.restore(false);refresh();}}catch(Exception ex){failure=ex.getMessage();log(ex);}
        ServerSettings.reload();Constellations.started(running);ActivityLog.tidy(running);ServerBackups.start(running);}
    public static void detach(){server=null;store=null;PacketWatch.clear();Constellations.forget();ActivityLog.finish();}
    static MinecraftServer running(){if(server==null)throw new IllegalStateException("Event/simulator service is not attached to a running server");return server;}
    private static EventStore library()throws Exception{if(store==null)store=new EventStore(Path.of("config/cobblegacha"),Clock.systemUTC());return store;}
    public static boolean pausesBanners(){try{return library().pauses("banners");}catch(Exception ex){return true;}}
    private static void scope(EventStore.Event e){for(String c:e.categories)if(c.equals("shop")?(SettingsSync.shared("shop")||SettingsSync.shared("auto-shop")):SettingsSync.shared(c))throw new IllegalStateException("Event section "+c+" is SQL-shared. Events currently run on this server; select a local section or disable its settings sync first.");}
    private static void permissions(ServerPlayer p,List<String> categories){
        ModPermissions.require(p,"events.manage");for(String c:categories)switch(c){case "banners"->{for(String n:List.of("banners.create","banners.edit","banners.delete","banners.rotation","banners.balance"))ModPermissions.require(p,n);}case "shop"->ModPermissions.require(p,"shop.edit");case "quests"->ModPermissions.require(p,"quests.edit");case "templates"->ModPermissions.require(p,"machines.manage");default->throw new IllegalArgumentException("Unknown event section");}
    }
    public static View run(String action,String id,String expected,EventStore.Draft draft,boolean keepNewer)throws Exception{
        EventStore s=library();String message="";
        switch(action){
            case "EVENT_LIST","EVENT_PREVIEW"->{}
            case "EVENT_CAPTURE"->{if(draft==null)throw new IllegalArgumentException("Missing event settings");validateFiles(s.capture(draft));id=draft.id;message="Current settings captured. No event was started.";}
            case "EVENT_SAVE"->{s.edit(draft);id=draft.id;message="Event details saved; captured settings unchanged.";}
            case "EVENT_SCHEDULE"->{var e=draft==null?s.get(id):s.edit(draft);validateFiles(e);scope(e);s.schedule(id,draft==null?expected:e.revision);message="Event scheduled.";}
            case "EVENT_START"->{var e=draft==null?s.get(id):s.edit(draft);validateFiles(e);scope(e);start(e,draft==null?expected:e.revision,Math.addExact(System.currentTimeMillis(),e.durationMs));message="Event started.";}
            case "EVENT_CANCEL"->{s.cancel(id,expected);message="Schedule cancelled.";}
            case "EVENT_DELETE"->{s.delete(id,expected);id="";message="Event deleted.";}
            case "EVENT_FINISH"->{var j=s.runtime();if(j==null||!Objects.equals(j.revision,expected))throw new IllegalStateException("Active event changed. Refresh and review again.");var conflicts=s.restore(keepNewer);refresh();message=conflicts.isEmpty()?"Previous settings restored.":keepNewer?"Newer edits kept. Original snapshot saved in event-history.":"Newer edits preserved. Review recovery before starting another event.";}
            default->throw new IllegalArgumentException("Unknown event action");
        }
        View v=view(id);v.message=message;return v;
    }
    public static View view(String selected)throws Exception{
        var s=library();var v=new View();v.selected=selected==null?"":selected;v.serverTime=System.currentTimeMillis();v.events=s.headers().stream().map(Summary::new).toList();var j=s.runtime();if(j!=null){v.active=j.event;v.phase=j.phase;v.runtimeRevision=j.revision;v.endsAt=j.endsAt;v.preview.addAll(j.conflicts.stream().map(f->"Newer edit retained: "+f).toList());}
        if(!v.selected.isEmpty()){
            var e=s.get(v.selected);v.preview.add("Sections: "+String.join(", ",e.categories)+" | "+e.files.size()+" captured files");v.preview.add("Duration: "+e.durationMs/60_000+" minutes | Scope: this server");
            if(e.categories.contains("banners"))v.preview.add("Automatic banner rotation pauses during the event. Previous active banners resume their remaining time.");
            if(e.categories.contains("templates"))v.preview.add("Shared template definitions only. No machines are placed and no stock, payments or Pokemon are copied.");
            String bannerText=e.files.get("cobbleserverutils-banners.properties");if(bannerText!=null){var props=new Properties();props.load(new java.io.StringReader(bannerText));var active=props.stringPropertyNames().stream().filter(k->k.startsWith("active.")&&k.endsWith(".endEpochMs")&&!props.getProperty(k,"0").equals("0")).map(k->k.substring(7,k.length()-11)).toList();v.preview.add("Event active banners: "+(active.isEmpty()?"permanent banners only":String.join(", ",active)));v.preview.add("Banner order: "+props.getProperty("banner.order",""));}
            for(String file:List.of("cobblegacha-shop.json","cobblegacha-quests.json")){String text=e.files.get(file);if(text!=null){var json=com.google.gson.JsonParser.parseString(text);var entries=json.isJsonArray()?json.getAsJsonArray():json.getAsJsonObject().has("quests")?json.getAsJsonObject().getAsJsonArray("quests"):new com.google.gson.JsonArray();v.preview.add(file+": "+entries.size()+" entries");for(int i=0;i<Math.min(5,entries.size());i++){var entry=entries.get(i).getAsJsonObject();String label=entry.has("name")?entry.get("name").getAsString():entry.has("id")?entry.get("id").getAsString():"entry";v.preview.add("  "+label+(entry.has("price")?" / "+entry.get("price").getAsString()+" "+entry.get("currency").getAsString():""));}}}
            for(var f:e.files.entrySet())v.preview.add(f.getKey()+" / "+(f.getValue()==null?"absent":f.getValue().length()+" characters"));
            try{validateFiles(e);scope(e);}catch(Exception ex){v.preview.add("Cannot start: "+ex.getMessage());}
        }
        if(!failure.isEmpty())v.preview.add("Event service: "+failure);return v;
    }
    private static void validateFiles(EventStore.Event e)throws Exception{
        for(var f:e.files.entrySet())if(f.getValue()!=null){
            if(f.getKey().endsWith(".properties")){var p=new Properties();p.load(new java.io.StringReader(f.getValue()));if(f.getKey().endsWith("banners.properties")&&!p.containsKey("banner.order"))throw new IllegalArgumentException("Captured banner order is missing");}
            else{var json=com.google.gson.JsonParser.parseString(f.getValue());if(f.getKey().equals("cobblegacha-shop.json")&&!json.isJsonArray())throw new IllegalArgumentException("Shop settings must be a list");if(f.getKey().equals("cobblegacha-quests.json")){var q=MachineWire.JSON.fromJson(json,QuestFrameworkConfig.class);if(q==null||q.quests==null)throw new IllegalArgumentException("Invalid quest settings");}
                if(f.getKey().startsWith("machine-templates/")){var template=MachineWire.JSON.fromJson(json,MachineLedger.class);if(template==null||template.rewards==null||template.rewards.size()>256||template.pending!=null||template.proceeds!=0||template.rewards.stream().anyMatch(r->!r.stock.isEmpty()))throw new IllegalArgumentException("Templates must contain definitions only");}}
        }
    }
    public static void tick(MinecraftServer running){
        BannerReminders.tick(running);
        if(server!=running)attach(running);ServerBackups.tick(running);com.cobbleserverutils.mode.BannerSets.tick(running);com.cobbleserverutils.mode.CardCollection.tick(running);long now=System.currentTimeMillis();if(now<nextTick||!failure.isEmpty())return;nextTick=now+1000;
        try{
            var s=library();var j=s.runtime();if(j!=null){if(j.phase.equals("ACTIVE")&&now>=j.endsAt){s.restore(false);refresh();}return;}
            for(String dueId:s.dueIds(now)){var e=s.get(dueId);long end=Math.addExact(e.startsAt,e.durationMs);if(end<=now){s.mark(e.id,"SKIPPED","Server was offline for the entire event window");continue;}try{scope(e);validateFiles(e);start(e,e.revision,end);}catch(Exception ex){s.mark(e.id,"FAILED",ex.getMessage());log(ex);}break;}
        }catch(Exception ex){failure=ex.getMessage();log(ex);}
    }
    private static void log(Exception ex){System.getLogger("CobbleGacha/Events").log(System.Logger.Level.ERROR,"Event manager: "+ex.getMessage(),ex);}
    private static void start(EventStore.Event e,String expected,long end)throws Exception{library().start(e.id,expected,end);try{refresh();}catch(Exception failure){library().restore(false);try{refresh();}catch(Exception rollback){failure.addSuppressed(rollback);}throw failure;}}
    public static Object web(String json,String identity)throws Exception{
        var o=com.google.gson.JsonParser.parseString(json).getAsJsonObject();String action=o.get("action").getAsString();
        if(!Set.of("EVENT_LIST","EVENT_PREVIEW").contains(action)){String reason=o.has("reason")?o.get("reason").getAsString():"";if(reason.isBlank()||reason.length()>160)throw new IllegalArgumentException("Enter an event activity reason (1-160 characters)");System.getLogger("CobbleGacha/Events").log(System.Logger.Level.INFO,"Web "+identity+" / "+action+" / "+reason);}
        try{return run(action,o.has("id")?o.get("id").getAsString():"",o.has("expected")?o.get("expected").getAsString():"",o.has("draft")?MachineWire.JSON.fromJson(o.get("draft"),EventStore.Draft.class):null,o.has("keepNewer")&&o.get("keepNewer").getAsBoolean());}catch(IllegalStateException conflict){throw new IllegalArgumentException(conflict.getMessage(),conflict);}
    }
    private static void invoke(String type,String name,Object...args)throws Exception{for(var m:Class.forName("com.cobbleserverutils."+type).getDeclaredMethods())if(m.getName().equals(name)&&m.getParameterCount()==args.length){m.setAccessible(true);m.invoke(null,args);return;}}
    private static void refresh()throws Exception{
        BannerTestRuntime.reload();AutoSchedulerSettings.reload();var state=AutoRotationHooks.class.getDeclaredField("stateLoaded");state.setAccessible(true);state.setBoolean(null,false);
        Path root=Path.of("config/cobblegacha");for(var pair:List.of(new String[]{"cobblegacha-shop.json","applySharedShop"},new String[]{"cobblegacha-auto-shop.json","applySharedAutoShop"}))if(Files.exists(root.resolve(pair[0])))invoke("economy.Economy67",pair[1],Files.readString(root.resolve(pair[0])));
        if(Files.exists(root.resolve("cobblegacha-quests.json")))QuestFrameworkConfig.applyShared(Files.readString(root.resolve("cobblegacha-quests.json")));
        if(server!=null)for(var p:server.getPlayerList().getPlayers()){try{WishTypes27.sync(p);BannerPoolServerNet.send(p);}catch(Exception ex){log(ex);}}
    }
    public static boolean handle(ServerPlayer p,MachineWire.Request request){
        if(request==null||!request.action.startsWith("EVENT_"))return false;var response=new MachineWire.View();response.section="EVENT_MANAGER";response.session="events";
        try{ModPermissions.require(p,"events.manage");List<String> categories=request.event!=null?request.event.categories:request.id.isEmpty()?List.of():library().get(request.id).categories;
            if(request.action.equals("EVENT_FINISH")&&library().runtime()!=null)categories=library().get(library().runtime().event).categories;
            if(!Set.of("EVENT_LIST","EVENT_PREVIEW").contains(request.action))permissions(p,categories);response.events=run(request.action,request.id,request.value,request.event,request.group);
        }catch(Exception ex){response.message=ex.getMessage();try{if(ModPermissions.has(p,"events.manage"))response.events=view("");}catch(Exception ignored){}}
        MachineWire.reply.accept(p,response);return true;
    }
}
