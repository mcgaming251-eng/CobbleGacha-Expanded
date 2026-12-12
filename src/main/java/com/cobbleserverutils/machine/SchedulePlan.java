package com.cobbleserverutils.machine;
import java.util.*;

/** Half-open time ranges: a banner may end exactly when the next one starts. */
public final class SchedulePlan {
    public static final long HOUR=3_600_000L;
    public static final class Entry {public String banner="";public long start,duration=24*HOUR;public int lane;public long end(){return Math.addExact(start,duration);}}
    public static final class Draft {public String revision="";public boolean enabled=true,catchUp=true;public int slots=3,upcoming=9;public long duration=24*HOUR;public List<Entry> entries=new ArrayList<>();public Map<String,String> modes=new LinkedHashMap<>();}
    public static int occupied(List<Entry> entries,long time){return (int)entries.stream().filter(e->e.start<=time&&time<e.end()).map(e->e.banner).distinct().count();}
    public static void validate(Draft d,long now,Set<String> ids,Map<String,String> modes,List<Entry> running){
        if(d==null||d.entries==null||d.entries.size()>128||d.modes==null||d.modes.size()>512||d.slots<1||d.slots>12||d.upcoming<0||d.upcoming>30||d.duration<HOUR||d.duration>720*HOUR)throw new IllegalArgumentException("Choose 1-12 active banners, 0-30 previews and a 1-720 hour rotation.");
        for(var m:d.modes.entrySet())if(!ids.contains(m.getKey())||!Set.of("DRAFT","MANUAL","AUTO").contains(m.getValue()))throw new IllegalArgumentException("A banner or availability setting is invalid. Reload the board.");
        Set<String> seen=new HashSet<>();List<Entry> all=new ArrayList<>(running);
        for(var e:d.entries){if(e==null||!ids.contains(e.banner)||!seen.add(e.banner))throw new IllegalArgumentException("Each saved banner can appear once on the board. Remove duplicates or reload missing banners.");
            if(e.start<now||e.start>now+366L*24*HOUR||e.duration<60_000||e.duration>720*HOUR||e.lane<0||e.lane>=d.slots)throw new IllegalArgumentException("Choose future start times, valid lanes, and durations from 1 minute to 30 days.");
            if(modes.getOrDefault(e.banner,"AUTO").equals("DRAFT"))throw new IllegalArgumentException(e.banner+" is a draft. Mark it Manual or Automatic before scheduling.");
            for(var live:running)if(live.banner.equals(e.banner)&&e.start<live.end()&&live.start<e.end())throw new IllegalArgumentException(e.banner+" is already running manually. Schedule it after its current end time.");
            for(var previous:d.entries)if(previous!=e&&e.lane==previous.lane&&e.start<previous.end()&&previous.start<e.end())throw new IllegalArgumentException("Two banner cards overlap in the same lane. Move one to a free lane or time.");
            all.add(e);
        }
        for(var e:all)if(e.end()>now&&occupied(all,Math.max(now,e.start))>d.slots)throw new IllegalArgumentException("This plan exceeds the active-banner limit, including manually running banners. Move a card, wait for a running banner to end, or increase the limit.");
    }
    public static long automaticEnd(long start,long end,int rank,int slots,List<Entry> reserved){
        if(occupied(reserved,start)+rank>slots)return start;
        long result=end;for(var e:reserved)if(e.start>start&&e.start<result&&occupied(reserved,e.start)+rank>slots)result=e.start;return result;
    }
    public static List<Entry> rebase(List<Entry> saved,long base){
        long first=saved.stream().mapToLong(e->e.start).min().orElse(0);List<Entry> result=new ArrayList<>();for(var e:saved){var copy=new Entry();copy.banner=e.banner;copy.start=Math.addExact(base,e.start-first);copy.duration=e.duration;copy.lane=e.lane;result.add(copy);}return result;
    }
}
