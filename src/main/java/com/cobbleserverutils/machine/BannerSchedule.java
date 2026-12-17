package com.cobbleserverutils.machine;

import com.cobbleserverutils.banner.*;
import com.cobbleserverutils.economy.*;
import net.minecraft.server.level.ServerPlayer;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import java.io.*;

/** One editor for the real runtime schedule. Presets store relative offsets, not stale calendar dates. */
public final class BannerSchedule {
    public static final class Banner {public String id="",name="",mode="AUTO",texture="";}
    public static final class View {public SchedulePlan.Draft draft=new SchedulePlan.Draft(),presetPreview;public String previewName="";public List<Banner> banners=new ArrayList<>();public List<SchedulePlan.Entry> running=new ArrayList<>(),automatic=new ArrayList<>(),
        /** Banners automatic rotation is running now: shown so they can be stopped, never part of the plan. */
        live=new ArrayList<>();public List<String> presets=new ArrayList<>();public long now;public String message="";}
    private static final class Library {Map<String,SchedulePlan.Draft> presets=new LinkedHashMap<>();}
    private static Path autoPath(){return (Path)SchedulePolicy.get(AutoSchedulerSettings.class,"STATE_FILE");}
    private static Properties props(Path path)throws Exception{var p=new Properties();if(Files.exists(path))try(var r=Files.newBufferedReader(path)){p.load(r);}return p;}
    private static Library library(Properties p){String raw=p.getProperty("schedulePresets","{\"presets\":{}}");if(raw.startsWith("b64:"))raw=new String(Base64.getDecoder().decode(raw.substring(4)),StandardCharsets.UTF_8);var data=MachineWire.JSON.fromJson(raw,Library.class);if(data==null||data.presets==null||data.presets.size()>20)throw new IllegalArgumentException("Schedule preset library is invalid. Restore its backup before saving presets.");return data;}
    private static String digest(String raw)throws Exception{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(raw.getBytes(StandardCharsets.UTF_8)));}
    public static synchronized View view()throws Exception{
        BannerTestRuntime.allBanners();AutoRotationHooks.tick();var v=new View();v.now=System.currentTimeMillis();var d=v.draft;d.enabled=AutoSchedulerSettings.isEnabled();d.catchUp=AutoSchedulerSettings.catchUp();d.slots=AutoSchedulerSettings.getActiveSlots();d.upcoming=AutoSchedulerSettings.getUpcomingCount();d.duration=AutoSchedulerSettings.getDurationMs();
        synchronized(SchedulePolicy.lock()){
            for(var b:BannerTestRuntime.allBanners())if(!b.permanent){var row=new Banner();row.id=b.id;row.name=b.name+(com.cobbleserverutils.mode.ModeRules.fits(b.id)?"":" (other mode)");row.mode=SchedulePolicy.mode(b.id);row.texture=b.texture;v.banners.add(row);
                Long start=SchedulePolicy.map("scheduleStarts").get(b.id);if(start!=null&&start>v.now&&!start.equals(SchedulePolicy.map("scheduleConsumed").get(b.id))){var e=new SchedulePlan.Entry();e.banner=b.id;e.start=start;e.duration=SchedulePolicy.map("scheduleDurations").getOrDefault(b.id,b.defaultDurationMs);d.entries.add(e);}
                Long end=SchedulePolicy.map("activeEnds").get(b.id);if(end!=null&&end>v.now&&!SchedulePolicy.auto().contains(b.id)){var e=new SchedulePlan.Entry();e.banner=b.id;e.start=v.now;e.duration=end-v.now;v.running.add(e);}
            }
            var bannerProperties=props(SchedulePolicy.config());long[] ends=new long[d.slots];for(var e:v.running){int lane=storedLane(bannerProperties,e.banner,d.slots);if(lane<0||ends[lane]>0){lane=0;while(lane<ends.length&&ends[lane]>0)lane++;lane=Math.min(lane,ends.length-1);}e.lane=lane;ends[lane]=e.end();}
            for(String id:SchedulePolicy.auto()){
                Long end=SchedulePolicy.map("activeEnds").get(id);if(end==null||end<=v.now)continue;
                var e=new SchedulePlan.Entry();e.banner=id;e.start=v.now;e.duration=end-v.now;var shown=new ArrayList<>(v.running);shown.addAll(v.live);e.lane=Math.max(0,freeLane(e,d.slots,shown));v.live.add(e);
            }
            d.entries.sort(Comparator.comparingLong(e->e.start));for(var e:d.entries){int lane=storedLane(bannerProperties,e.banner,d.slots);if(lane<0||ends[lane]>e.start){lane=0;while(lane<ends.length&&ends[lane]>e.start)lane++;lane=Math.min(lane,ends.length-1);}e.lane=lane;ends[e.lane]=e.end();}
            var occupied=new ArrayList<>(v.running);occupied.addAll(d.entries);for(var next:BannerTestRuntime.upcomingBanners())if(next.startsInMs>0&&SchedulePolicy.automatic(next.banner.id)&&d.entries.stream().noneMatch(e->e.banner.equals(next.banner.id))){var e=new SchedulePlan.Entry();e.banner=next.banner.id;long boundary=(long)SchedulePolicy.get(AutoRotationHooks.class,"batchEndEpochMs");long rough=v.now+next.startsInMs;e.start=boundary>v.now?boundary+Math.round((rough-boundary)/(double)d.duration)*d.duration:rough;e.duration=next.durationMs;int lane=freeLane(e,d.slots,occupied);if(lane>=0){e.lane=lane;v.automatic.add(e);occupied.add(e);}}
            var p=props(autoPath());v.presets=new ArrayList<>(library(p).presets.keySet());Collections.sort(v.presets);
            var times=new TreeMap<String,Object>();times.put("starts",SchedulePolicy.map("scheduleStarts"));times.put("durations",SchedulePolicy.map("scheduleDurations"));times.put("consumed",SchedulePolicy.map("scheduleConsumed"));times.put("active",SchedulePolicy.map("activeEnds"));
            d.revision=digest(MachineWire.JSON.toJson(d)+MachineWire.JSON.toJson(v.banners)+MachineWire.JSON.toJson(times)+p.getProperty("schedulePresets",""));
        }return v;
    }
    private static void checkRevision(SchedulePlan.Draft d,View current){if(d==null||!Objects.equals(d.revision,current.draft.revision))throw new IllegalArgumentException("The server schedule changed. Reload the board before applying your edits.");}
    private static int storedLane(Properties p,String id,int count){try{int lane=Integer.parseInt(p.getProperty("schedule."+id+".lane","-1"));return lane>=0&&lane<count?lane:-1;}catch(NumberFormatException e){return -1;}}
    private static int freeLane(SchedulePlan.Entry e,int count,List<SchedulePlan.Entry> occupied){for(int lane=0;lane<count;lane++){boolean free=true;for(var previous:occupied)if(previous.lane==lane&&e.start<previous.end()&&previous.start<e.end()){free=false;break;}if(free)return lane;}return -1;}
    public static synchronized View capture()throws Exception{
        var v=view();var occupied=new ArrayList<>(v.running);occupied.addAll(v.draft.entries);for(var predicted:v.automatic){var e=MachineWire.JSON.fromJson(MachineWire.JSON.toJson(predicted),SchedulePlan.Entry.class);v.draft.entries.add(e);occupied.add(e);}
        if(v.draft.entries.isEmpty())for(String id:SchedulePolicy.auto())if(SchedulePolicy.map("activeEnds").getOrDefault(id,0L)>v.now){var e=new SchedulePlan.Entry();e.banner=id;e.start=v.now+60_000;e.duration=v.draft.duration;int lane=freeLane(e,v.draft.slots,occupied);if(lane>=0){e.lane=lane;v.draft.entries.add(e);occupied.add(e);}}
        validate(v.draft,v);v.automatic.clear();v.message=v.draft.entries.isEmpty()?"No future lineup is available. Drag banners onto the board to create one.":"Current schedule captured as editable cards. Save a preset or adjust the cards; Apply schedule publishes it.";return v;
    }
    private static Map<String,String> modes(View v,SchedulePlan.Draft d){var modes=new LinkedHashMap<String,String>();for(var b:v.banners)modes.put(b.id,b.mode);modes.putAll(d.modes);return modes;}
    private static void validate(SchedulePlan.Draft d,View v){var modes=modes(v,d);var running=v.running.stream().filter(e->!modes.getOrDefault(e.banner,"AUTO").equals("DRAFT")).toList();SchedulePlan.validate(d,System.currentTimeMillis(),v.banners.stream().map(b->b.id).collect(java.util.stream.Collectors.toSet()),modes,running);}
    private static void write(Path path,String value)throws Exception{Files.createDirectories(path.getParent());Path tmp=Files.createTempFile(path.getParent(),"schedule-",".tmp");try{Files.writeString(tmp,value,StandardCharsets.UTF_8);Files.move(tmp,path,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);}finally{Files.deleteIfExists(tmp);}}
    private static void saveBundle(String banner,String automatic)throws Exception{
        if(SettingsSync.shared("banners")){var bundle=new LinkedHashMap<String,String>();bundle.put(SchedulePolicy.config().getFileName().toString(),banner);bundle.put(autoPath().getFileName().toString(),automatic);SettingsSync.save("banners",MachineWire.JSON.toJson(bundle));}
        else{String oldBanner=Files.readString(SchedulePolicy.config()),oldAuto=Files.exists(autoPath())?Files.readString(autoPath()):null;try{write(autoPath(),automatic);write(SchedulePolicy.config(),banner);}catch(Exception failure){try{write(SchedulePolicy.config(),oldBanner);if(oldAuto!=null)write(autoPath(),oldAuto);else Files.deleteIfExists(autoPath());}catch(Exception rollback){failure.addSuppressed(rollback);}throw failure;}}
        AutoSchedulerSettings.reload();BannerTestRuntime.reload();var f=AutoRotationHooks.class.getDeclaredField("stateLoaded");f.setAccessible(true);f.setBoolean(null,false);var tick=AutoRotationHooks.class.getDeclaredField("lastTickMs");tick.setAccessible(true);tick.setLong(null,0);
    }
    public static synchronized View apply(SchedulePlan.Draft d)throws Exception{
        SettingsSync.refresh("banners");var v=view();checkRevision(d,v);validate(d,v);var lines=new ArrayList<>(Files.readAllLines(SchedulePolicy.config()));
        for(var mode:d.modes.entrySet()){String key="banner."+mode.getKey()+".rotation=";lines.removeIf(line->line.stripLeading().startsWith(key));lines.add(key+mode.getValue());}
        Set<String> pending=new HashSet<>();for(var e:v.draft.entries)pending.add(e.banner);for(var e:d.entries)pending.add(e.banner);
        for(String id:pending){String prefix="schedule."+id+".";lines.removeIf(line->line.stripLeading().startsWith(prefix)||line.stripLeading().startsWith("banner."+id+".startAt="));}
        for(var e:d.entries){lines.add("schedule."+e.banner+".startEpochMs="+e.start);lines.add("schedule."+e.banner+".durationMs="+e.duration);lines.add("schedule."+e.banner+".consumedStartEpochMs=0");lines.add("schedule."+e.banner+".lane="+e.lane);}
        var p=props(autoPath());p.setProperty("enabled",""+d.enabled);p.setProperty("catchUpMissed",""+d.catchUp);p.setProperty("slots",""+d.slots);p.setProperty("durationMs",""+d.duration);p.setProperty("upcomingAutoCount",""+d.upcoming);
        if(d.duration!=v.draft.duration){p.setProperty("batchEndEpochMs","0");p.setProperty("currentBatch","");}
        var buffer=new StringWriter();p.store(buffer,"CobbleGacha banner schedule and rotation settings");saveBundle(String.join(System.lineSeparator(),lines)+System.lineSeparator(),buffer.toString());AutoRotationHooks.tick();var result=view();result.message=d.enabled?"Schedule applied. Draft banners stay hidden; automatic banners fill free slots.":"Schedule applied. Automatic rotation is off; explicit scheduled cards still run.";return result;
    }
    public static synchronized View preset(String action,String name,SchedulePlan.Draft d)throws Exception{
        SettingsSync.refresh("banners");var current=view();if(!action.equals("SCHEDULE_PRESET_PREVIEW"))checkRevision(d,current);name=name==null?"":name.trim();if(name.isBlank()||name.length()>48||name.chars().anyMatch(Character::isISOControl))throw new IllegalArgumentException("Enter a preset name from 1 to 48 characters.");
        var p=props(autoPath());var lib=library(p);
        if(action.equals("SCHEDULE_PRESET_PREVIEW")){var saved=lib.presets.get(name);if(saved==null)throw new IllegalArgumentException("Choose an existing preset.");current.presetPreview=MachineWire.JSON.fromJson(MachineWire.JSON.toJson(saved),SchedulePlan.Draft.class);current.presetPreview.revision=current.draft.revision;current.presetPreview.entries=SchedulePlan.rebase(current.presetPreview.entries,System.currentTimeMillis()+60_000);current.previewName=name;current.message="";return current;}
        if(action.equals("SCHEDULE_PRESET_LOAD")){var saved=lib.presets.get(name);if(saved==null)throw new IllegalArgumentException("Choose an existing preset.");var draft=MachineWire.JSON.fromJson(MachineWire.JSON.toJson(saved),SchedulePlan.Draft.class);draft.revision=current.draft.revision;draft.modes.clear();draft.entries=SchedulePlan.rebase(draft.entries,System.currentTimeMillis()+60_000);validate(draft,current);current.draft=draft;current.message="Preset loaded into the board. Its first banner starts 1 minute after loading. Review and Apply schedule to use it.";return current;}
        if(action.equals("SCHEDULE_PRESET_SAVE")){var allowed=modes(current,d);allowed.replaceAll((id,mode)->mode.equals("DRAFT")?"MANUAL":mode);SchedulePlan.validate(d,System.currentTimeMillis(),current.banners.stream().map(b->b.id).collect(java.util.stream.Collectors.toSet()),allowed,List.of());if(d.entries.isEmpty())throw new IllegalArgumentException("Add at least one banner before saving a preset.");if(!lib.presets.containsKey(name)&&lib.presets.size()>=20)throw new IllegalArgumentException("Delete an old preset first. Up to 20 presets are supported.");var copy=MachineWire.JSON.fromJson(MachineWire.JSON.toJson(d),SchedulePlan.Draft.class);copy.modes.clear();copy.revision="";lib.presets.put(name,copy);}
        else if(action.equals("SCHEDULE_PRESET_DELETE")){if(lib.presets.remove(name)==null)throw new IllegalArgumentException("Choose an existing preset.");}else throw new IllegalArgumentException("Unknown preset action.");
        p.setProperty("schedulePresets","b64:"+Base64.getEncoder().encodeToString(MachineWire.JSON.toJson(lib).getBytes(StandardCharsets.UTF_8)));var text=new StringWriter();p.store(text,"CobbleGacha banner schedule and rotation settings");saveBundle(Files.readString(SchedulePolicy.config()),text.toString());var result=view();d.revision=result.draft.revision;result.draft=d;result.message=action.endsWith("SAVE")?"Preset saved. This did not change the live schedule.":"Preset deleted. The live schedule is unchanged.";return result;
    }
    /** Sets who decides when one banner runs. A draft also leaves the plan, the way it does on the schedule board. */
    static synchronized void mode(String id,String mode)throws Exception{
        if(!Set.of("DRAFT","MANUAL","AUTO").contains(mode))throw new IllegalArgumentException("Choose Draft, Scheduled or Automatic.");
        SettingsSync.refresh("banners");var banner=BannerTestRuntime.byId(id);
        if(banner==null)throw new IllegalArgumentException("Save the banner first.");if(banner.permanent)throw new IllegalArgumentException("This banner is always on.");
        synchronized(SchedulePolicy.lock()){
            var lines=new ArrayList<>(Files.readAllLines(SchedulePolicy.config()));String key="banner."+banner.id+".rotation=",plan="schedule."+banner.id+".",at="banner."+banner.id+".startAt=";
            lines.removeIf(line->{String s=line.stripLeading();return s.startsWith(key)||mode.equals("DRAFT")&&(s.startsWith(plan)||s.startsWith(at));});lines.add(key+mode);
            saveBundle(String.join(System.lineSeparator(),lines)+System.lineSeparator(),Files.exists(autoPath())?Files.readString(autoPath()):"");
        }
        AutoRotationHooks.tick();
    }
    /** Ends a running banner now, the same way the banner editor's Stop does. The plan is left alone. */
    public static synchronized View stop(String id)throws Exception{
        SettingsSync.refresh("banners");var before=view();
        if(id==null||java.util.stream.Stream.concat(before.running.stream(),before.live.stream()).noneMatch(e->e.banner.equals(id)))throw new IllegalArgumentException("That banner is not running any more. Reload the schedule.");
        BannerEditorAutoCompat.beforeStop(id);
        if(!BannerAdminMutationHooks.stop(id))throw new IllegalArgumentException("The banner could not be stopped.");
        var result=view();String name=result.banners.stream().filter(b->b.id.equals(id)).map(b->b.name).findFirst().orElse(id);
        result.message=name+" stopped."+(result.draft.enabled?" Automatic rotation can fill its place.":"");return result;
    }
    public static boolean handle(ServerPlayer player,MachineWire.Request request){
        if(!request.action.startsWith("SCHEDULE_"))return false;var response=new MachineWire.View();response.section="SCHEDULE_BOARD";response.session="schedule-board";
        try{ModPermissions.require(player,"banners.rotation");response.schedule=switch(request.action){case "SCHEDULE_OPEN"->view();case "SCHEDULE_STOP"->stop(request.query);case "SCHEDULE_CAPTURE"->capture();case "SCHEDULE_APPLY"->apply(request.schedule);case "SCHEDULE_PRESET_SAVE","SCHEDULE_PRESET_LOAD","SCHEDULE_PRESET_DELETE","SCHEDULE_PRESET_PREVIEW"->preset(request.action,request.query,request.schedule);default->throw new IllegalArgumentException("Unknown schedule action");};response.message=response.schedule.message;
            if(request.action.equals("SCHEDULE_STOP"))for(var member:player.server.getPlayerList().getPlayers()){try{com.cobbleserverutils.economy.WishTypes27.sync(member);BannerPoolServerNet.send(member);}catch(Exception ignored){}}
            if(request.action.equals("SCHEDULE_APPLY")){try{com.cobbleserverutils.economy.WishTypes27.sync(player);BannerPoolServerNet.send(player);}catch(Exception ignored){}}
        }catch(Exception error){response.message=error.getMessage();}MachineWire.reply.accept(player,response);return true;
    }
}
