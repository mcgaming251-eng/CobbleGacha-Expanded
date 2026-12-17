package com.cobbleserverutils.machine;
import com.cobbleserverutils.banner.*;
import com.cobbleserverutils.economy.SettingsSync;
import com.cobbleserverutils.mode.ModeRules;
import java.util.*;
import java.nio.file.*;

/** Shared gates for editor creation, legacy commands, automatic rotation and scheduled starts. */
public final class SchedulePolicy {
    private static Properties cached=new Properties();private static Path cachedPath;private static long cachedStamp=Long.MIN_VALUE;
    public static synchronized String mode(String id){try{Path path=config();long stamp=Files.exists(path)?Files.getLastModifiedTime(path).to(java.util.concurrent.TimeUnit.NANOSECONDS)+Files.size(path):-1;if(!path.equals(cachedPath)||stamp!=cachedStamp){var p=new Properties();if(Files.exists(path))try(var in=Files.newBufferedReader(path)){p.load(in);}cached=p;cachedPath=path;cachedStamp=stamp;}String mode=cached.getProperty("banner."+id+".rotation","AUTO").trim().toUpperCase(Locale.ROOT);return Set.of("AUTO","MANUAL","DRAFT").contains(mode)?mode:"DRAFT";}catch(Exception e){throw new IllegalStateException("Cannot read banner availability",e);}}
    /** Banners of another gacha mode stay out of the rotation. Servers that share their banners may run different modes, so those only hide them. */
    public static boolean automatic(String id){return mode(id).equals("AUTO")&&(ModeRules.fits(id)||SettingsSync.shared("banners"));}
    public static boolean fits(BannerTestRuntime.BannerDef banner){return banner==null||ModeRules.fits(banner.id);}
    /** What a banner's state is for players; called wherever the runtime asks whether a banner runs. */
    public static boolean active(boolean running,Object banner){return running&&fits((BannerTestRuntime.BannerDef)banner);}
    public static List<?> upcoming(List<?> list){return new ArrayList<>(list.stream().filter(next->!(next instanceof BannerTestRuntime.UpcomingDef def)||fits(def.banner)).toList());}
    /** Starts the first waiting banner that may run. */
    public static boolean activateNext(){for(var b:BannerTestRuntime.allBanners())if(!b.permanent&&mayStart(b.id)&&!BannerTestRuntime.isActive(b))return BannerTestRuntime.startBannerDefault(b.id);return false;}
    public static boolean ready(String id){return !mode(id).equals("DRAFT");}
    public static Path config(){return (Path)get(BannerTestRuntime.class,"CONFIG_FILE");}
    public static Object get(Class<?> type,String name){try{var f=type.getDeclaredField(name);f.setAccessible(true);return f.get(null);}catch(Exception e){throw new IllegalStateException(e);}}
    @SuppressWarnings("unchecked") public static Map<String,Long> map(String name){return (Map<String,Long>)get(BannerTestRuntime.class,name);}
    @SuppressWarnings("unchecked") public static Set<String> auto(){try{var method=AutoRotationHooks.class.getDeclaredMethod("loadState");method.setAccessible(true);method.invoke(null);}catch(Exception e){throw new IllegalStateException(e);}return (Set<String>)get(AutoRotationHooks.class,"autoActive");}
    public static Object lock(){return get(BannerTestRuntime.class,"LOCK");}
    public static void save(){try{var m=BannerTestRuntime.class.getDeclaredMethod("saveStateOnly");m.setAccessible(true);m.invoke(null);}catch(Exception e){throw new IllegalStateException(e);}}
    public static void markDraft(List<String> lines,String id){String key="banner."+id+".rotation=";lines.removeIf(s->s.stripLeading().startsWith(key));lines.add(key+"DRAFT");}
    public static List<SchedulePlan.Entry> reservations(long now){
        List<SchedulePlan.Entry> list=new ArrayList<>();for(var b:BannerTestRuntime.allBanners())if(!b.permanent&&ready(b.id)){
            Long end=map("activeEnds").get(b.id);if(end!=null&&end>now&&!auto().contains(b.id)){var e=new SchedulePlan.Entry();e.banner=b.id;e.start=now;e.duration=end-now;list.add(e);}
            Long start=map("scheduleStarts").get(b.id);if(start!=null&&start>0&&!start.equals(map("scheduleConsumed").get(b.id))){long duration=map("scheduleDurations").getOrDefault(b.id,b.defaultDurationMs);if(start+duration>now){var e=new SchedulePlan.Entry();e.banner=b.id;e.start=start;e.duration=duration;list.add(e);}}
        }return list;
    }
    public static boolean mayStart(String id){return ready(id)&&ModeRules.fits(id);}
    public static String status(){return "Limited banners: "+BannerTestRuntime.activeLimitedCount()+"/"+AutoSchedulerSettings.getActiveSlots()+". Automatic rotation: "+(AutoSchedulerSettings.isEnabled()?"on":"off")+". Draft banners cannot start until marked Manual or Automatic in Banner schedule.";}
    public static boolean maySchedule(String id,long delay,long duration){
        if(!mayStart(id))return false;var b=BannerTestRuntime.byId(id);if(b==null)return false;long now=System.currentTimeMillis(),start=now+Math.max(60_000,delay),end=start+Math.max(60_000,duration>0?duration:b.defaultDurationMs);if(map("activeEnds").getOrDefault(id,0L)>start&&!auto().contains(id))return false;var reserved=reservations(now);reserved.removeIf(e->e.banner.equals(id));
        var e=new SchedulePlan.Entry();e.banner=id;e.start=start;e.duration=end-start;reserved.add(e);for(var at:reserved)if(at.end()>start&&at.start<end&&SchedulePlan.occupied(reserved,Math.max(start,at.start))>AutoSchedulerSettings.getActiveSlots())return false;return true;
    }
    public static void beforeMaintenance(){
        synchronized(lock()){
            boolean changed=false;for(String id:new ArrayList<>(map("activeEnds").keySet()))if(!ready(id)){map("activeEnds").remove(id);auto().remove(id);changed=true;}
            for(String id:new ArrayList<>(map("scheduleStarts").keySet()))if(!ready(id)){map("scheduleStarts").remove(id);map("scheduleDurations").remove(id);map("scheduleConsumed").remove(id);changed=true;}
            // A banner of another gacha mode gives its slot back, and a start that comes up meanwhile is skipped. Later starts stay planned.
            if(!SettingsSync.shared("banners")){
                for(String id:new ArrayList<>(map("activeEnds").keySet()))if(!ModeRules.fits(id)){map("activeEnds").remove(id);auto().remove(id);changed=true;}
                for(var planned:new ArrayList<>(map("scheduleStarts").entrySet())){Long start=planned.getValue();if(start!=null&&start>0&&start<=System.currentTimeMillis()&&!start.equals(map("scheduleConsumed").get(planned.getKey()))&&!ModeRules.fits(planned.getKey())){map("scheduleConsumed").put(planned.getKey(),start);changed=true;}}
            }
            int limit=AutoSchedulerSettings.getActiveSlots();var ids=new ArrayList<>(map("activeEnds").keySet());Collections.reverse(ids);ids.sort(Comparator.comparing(id->!auto().contains(id)));
            for(String id:ids)if(map("activeEnds").size()>limit){map("activeEnds").remove(id);auto().remove(id);changed=true;}
            if(AutoSchedulerSettings.catchUp()){
                long now=System.currentTimeMillis();var reserved=new ArrayList<SchedulePlan.Entry>();
                for(var active:map("activeEnds").entrySet())if(active.getValue()>now&&!auto().contains(active.getKey())){var e=new SchedulePlan.Entry();e.banner=active.getKey();e.start=now;e.duration=active.getValue()-now;reserved.add(e);}
                var pending=new ArrayList<>(map("scheduleStarts").entrySet());pending.sort(Map.Entry.comparingByValue());
                for(var scheduled:pending){String id=scheduled.getKey();long start=scheduled.getValue(),duration=map("scheduleDurations").getOrDefault(id,24*SchedulePlan.HOUR);if(start<=0||start==map("scheduleConsumed").getOrDefault(id,0L)||map("activeEnds").getOrDefault(id,0L)>now)continue;
                    if(start<=now&&(start+duration<=now||SchedulePlan.occupied(reserved,now)>=limit)){
                        long at=now+1000;var ends=reserved.stream().mapToLong(SchedulePlan.Entry::end).sorted().toArray();for(long end:ends){if(SchedulePlan.occupied(reserved,at)<limit)break;at=Math.max(at,end+1000);}map("scheduleStarts").put(id,at);map("scheduleConsumed").put(id,0L);start=at;changed=true;
                    }
                    if(start+duration>now){var e=new SchedulePlan.Entry();e.banner=id;e.start=start;e.duration=duration;reserved.add(e);}
                }
            }
            if(changed)save();
        }
    }
}
