package com.cobbleserverutils.machine;

import com.google.gson.*;
import java.nio.file.*;
import java.time.Clock;
import java.util.*;

/** Local configuration events with a durable rollback journal. Never stores player/world data. */
public final class EventStore {
    public static final Map<String,List<String>> FILES=Map.of(
        "banners",List.of("cobbleserverutils-banners.properties","cobbleserverutils-auto-rotation.properties"),
        "quests",List.of("cobblegacha-quests.json"),"shop",List.of("cobblegacha-shop.json","cobblegacha-auto-shop.json"));
    public static final class Draft {
        public String id="",name="",expected="";
        public List<String> categories=new ArrayList<>(List.of("banners"));
        public long startsAt,durationMs=3_600_000;
    }
    public static final class Event {
        public String id="",name="",revision="",status="DRAFT",message="";
        public List<String> categories=new ArrayList<>();
        public long startsAt,durationMs,finishedAt;
        public Map<String,String> files=new TreeMap<>();
    }
    public static final class Journal {
        public String event="",phase="APPLYING",revision=UUID.randomUUID().toString();
        public long startedAt,endsAt;
        public Map<String,String> before=new TreeMap<>(),after=new TreeMap<>();
        public Set<String> restored=new HashSet<>();
        public List<String> conflicts=new ArrayList<>();
    }
    public static final class Runtime {
        public String event,phase,revision;public long endsAt;public List<String> conflicts;
    }
    private static final class Database {int version=1;Map<String,Event> events=new TreeMap<>();}
    private static final Gson JSON=new GsonBuilder().setPrettyPrinting().serializeNulls().create();
    private final Path root;private final Clock clock;private Database db;private Journal journal;
    public EventStore(Path root,Clock clock)throws Exception{this.root=root.toAbsolutePath().normalize();this.clock=clock;Files.createDirectories(this.root);load();}
    private void load()throws Exception{
        Path file=root.resolve("events.json");db=Files.exists(file)?read(file,Database.class):new Database();
        if(db==null||db.events==null||db.events.size()>64)throw new IllegalStateException("Invalid event library; file preserved");
        for(var e:db.events.values()){validate(e);long librarySize=e.files.values().stream().filter(Objects::nonNull).mapToLong(String::length).sum();for(var existing:db.events.values())if(!existing.id.equals(e.id))librarySize+=existing.files.values().stream().filter(Objects::nonNull).mapToLong(String::length).sum();if(librarySize>8_000_000)throw new IllegalArgumentException("Saved event library exceeds 8 MB");if(!db.events.containsKey(e.id))throw new IllegalStateException("Invalid event ID");}
        Path runtime=root.resolve("event-runtime.json");journal=Files.exists(runtime)?read(runtime,Journal.class):null;
        if(journal!=null){if(journal.before==null||journal.after==null||journal.restored==null||journal.conflicts==null||!journal.before.keySet().equals(journal.after.keySet()))throw new IllegalStateException("Invalid event recovery journal");for(String path:journal.before.keySet())target(path);}
    }
    private <T>T read(Path p,Class<T> type)throws Exception{if(Files.size(p)>128_000_000)throw new IllegalStateException("Event file too large");return JSON.fromJson(Files.readString(p),type);}
    private void save()throws Exception{atomic(root.resolve("events.json"),JSON.toJson(db));}
    private void saveJournal()throws Exception{atomic(root.resolve("event-runtime.json"),JSON.toJson(journal));}
    private static void atomic(Path p,String text)throws Exception{Files.createDirectories(p.getParent());Path tmp=Files.createTempFile(p.getParent(),"event-",".tmp");try{Files.writeString(tmp,text);Files.move(tmp,p,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}finally{Files.deleteIfExists(tmp);}}
    private Path target(String name)throws Exception{
        boolean known=FILES.values().stream().anyMatch(v->v.contains(name))||name.matches("machine-templates/shared/[A-Za-z0-9_-]{1,48}\\.json");
        if(!known)throw new IllegalArgumentException("Event cannot manage file: "+name);
        Path p=root.resolve(name).normalize();if(!p.startsWith(root))throw new IllegalArgumentException("Invalid event path");
        for(Path part=p;part!=null&&part.startsWith(root);part=part.getParent())if(Files.isSymbolicLink(part))throw new IllegalArgumentException("Event paths must not be symbolic links");return p;
    }
    private String content(String name)throws Exception{Path p=target(name);if(!Files.exists(p))return null;if(Files.size(p)>8_000_000)throw new IllegalArgumentException("Event settings file too large");return Files.readString(p);}
    private void put(String name,String text)throws Exception{Path p=target(name);if(text==null)Files.deleteIfExists(p);else atomic(p,text);}
    private static void validate(Event e){
        if(e==null||e.id==null||!e.id.matches("[a-z0-9_-]{1,48}")||e.name==null||e.name.isBlank()||e.name.length()>80||e.durationMs<60_000||e.durationMs>366L*86_400_000||e.startsAt<0||e.categories==null||e.categories.isEmpty()||e.categories.size()>4||e.files==null||e.files.size()>132)throw new IllegalArgumentException("Choose an ID, name, sections and duration from one minute to one year");
        for(String c:e.categories)if(!FILES.containsKey(c)&&!c.equals("templates"))throw new IllegalArgumentException("Unknown event section");
        long bytes=0;for(var f:e.files.entrySet()){String category=FILES.entrySet().stream().filter(v->v.getValue().contains(f.getKey())).map(Map.Entry::getKey).findFirst().orElse(f.getKey().matches("machine-templates/shared/[A-Za-z0-9_-]{1,48}\\.json")?"templates":"");if(!e.categories.contains(category))throw new IllegalArgumentException("File is outside selected event sections");if(f.getValue()!=null)bytes+=f.getValue().length();}
        if(bytes>8_000_000)throw new IllegalArgumentException("Event bundle exceeds 8 MB");
    }
    public synchronized Event capture(Draft draft)throws Exception{
        Event e=metadata(draft);if(journal!=null&&journal.event.equals(e.id))throw new IllegalStateException("Finish this event before replacing its bundle");
        for(String c:e.categories){if(FILES.containsKey(c))for(String name:FILES.get(c))e.files.put(name,content(name));else{Path folder=root.resolve("machine-templates/shared");if(Files.isDirectory(folder))try(var paths=Files.list(folder)){for(Path p:paths.filter(Files::isRegularFile).sorted().toList()){String name="machine-templates/shared/"+p.getFileName();if(p.getFileName().toString().matches("[A-Za-z0-9_-]{1,48}\\.json"))e.files.put(name,content(name));}}}}
        validate(e);long librarySize=e.files.values().stream().filter(Objects::nonNull).mapToLong(String::length).sum();for(var existing:db.events.values())if(!existing.id.equals(e.id))librarySize+=existing.files.values().stream().filter(Objects::nonNull).mapToLong(String::length).sum();if(librarySize>8_000_000)throw new IllegalArgumentException("Saved event library exceeds 8 MB");if(!db.events.containsKey(e.id)&&db.events.size()>=64)throw new IllegalStateException("Maximum 64 saved events");db.events.put(e.id,e);save();return copy(e);
    }
    private Event metadata(Draft d){
        if(d==null)throw new IllegalArgumentException("Missing event draft");Event old=db.events.get(d.id);if(old!=null&&!Objects.equals(old.revision,d.expected))throw new IllegalStateException("Event changed. Refresh before saving");
        var e=new Event();e.id=d.id;e.name=d.name;e.categories=d.categories==null?null:new ArrayList<>(new LinkedHashSet<>(d.categories));e.startsAt=d.startsAt;e.durationMs=d.durationMs;e.revision=UUID.randomUUID().toString();validate(e);return e;
    }
    public synchronized Event edit(Draft d)throws Exception{var old=get(d.id);if(journal!=null&&journal.event.equals(d.id))throw new IllegalStateException("Finish the active event before editing");var e=metadata(d);if(!new HashSet<>(e.categories).equals(new HashSet<>(old.categories)))throw new IllegalArgumentException("Capture again to change the included sections");e.files.putAll(old.files);validate(e);db.events.put(e.id,e);save();return copy(e);}
    public synchronized List<Event> list(){return db.events.values().stream().map(EventStore::copy).toList();}
    public synchronized List<Event> headers(){var out=new ArrayList<Event>();for(var e:db.events.values()){var h=new Event();h.id=e.id;h.name=e.name;h.revision=e.revision;h.status=e.status;h.message=e.message;h.categories=new ArrayList<>(e.categories);h.startsAt=e.startsAt;h.durationMs=e.durationMs;for(String key:e.files.keySet())h.files.put(key,null);out.add(h);}return out;}
    public synchronized List<String> dueIds(long now){return db.events.values().stream().filter(e->e.status.equals("SCHEDULED")&&e.startsAt<=now).map(e->e.id).toList();}
    public synchronized boolean pauses(String category){return journal!=null&&db.events.containsKey(journal.event)&&db.events.get(journal.event).categories.contains(category);}
    public synchronized Runtime runtime(){if(journal==null)return null;var r=new Runtime();r.event=journal.event;r.phase=journal.phase;r.revision=journal.revision;r.endsAt=journal.endsAt;r.conflicts=List.copyOf(journal.conflicts);return r;}
    public synchronized Event get(String id){Event e=db.events.get(id);if(e==null)throw new IllegalArgumentException("Event not found");return copy(e);}
    private static Event copy(Event e){return JSON.fromJson(JSON.toJson(e),Event.class);}
    public synchronized Journal journal(){return journal==null?null:JSON.fromJson(JSON.toJson(journal),Journal.class);}
    private Event expected(String id,String revision){var e=db.events.get(id);if(e==null||!Objects.equals(e.revision,revision))throw new IllegalStateException("Event changed. Refresh and review again");return e;}
    public synchronized void schedule(String id,String revision)throws Exception{
        var e=expected(id,revision);long now=clock.millis();if(e.startsAt<=now)throw new IllegalArgumentException("Choose a future start time");long end=Math.addExact(e.startsAt,e.durationMs);
        if(journal!=null&&e.startsAt<journal.endsAt)throw new IllegalArgumentException("Schedule overlaps the current event");
        for(var other:db.events.values())if(!other.id.equals(id)&&other.status.equals("SCHEDULED")&&e.startsAt<Math.addExact(other.startsAt,other.durationMs)&&other.startsAt<end)throw new IllegalArgumentException("Schedule overlaps "+other.name);
        e.status="SCHEDULED";e.message="";e.revision=UUID.randomUUID().toString();save();
    }
    public synchronized void cancel(String id,String revision)throws Exception{var e=expected(id,revision);if(journal!=null&&journal.event.equals(id))throw new IllegalStateException("Use Finish for an active event");e.status="DRAFT";e.revision=UUID.randomUUID().toString();save();}
    public synchronized void delete(String id,String revision)throws Exception{expected(id,revision);if(journal!=null&&journal.event.equals(id))throw new IllegalStateException("Finish this event first");db.events.remove(id);save();}
    public synchronized void start(String id,String revision,long endsAt)throws Exception{
        if(journal!=null)throw new IllegalStateException("Another event or recovery is active");var e=expected(id,revision);long now=clock.millis();if(endsAt<=now)throw new IllegalArgumentException("Event has already ended");
        for(var other:db.events.values())if(!other.id.equals(id)&&other.status.equals("SCHEDULED")&&other.startsAt<endsAt&&Math.addExact(other.startsAt,other.durationMs)>now)throw new IllegalArgumentException("Event overlaps scheduled "+other.name);
        Journal j=new Journal();j.event=id;j.startedAt=now;j.endsAt=endsAt;
        for(var f:e.files.entrySet()){String before=content(f.getKey());j.before.put(f.getKey(),before);String after=applyTimes(f.getKey(),f.getValue(),endsAt);if(f.getKey().equals("cobblegacha-quests.json")&&after!=null&&before!=null){var desired=JsonParser.parseString(after).getAsJsonObject();var current=JsonParser.parseString(before).getAsJsonObject();for(String epoch:List.of("progressEpoch","claimEpoch"))if(current.has(epoch))desired.add(epoch,current.get(epoch));if(desired.has("event")&&desired.get("event").isJsonObject()){var cycle=desired.getAsJsonObject("event");if(cycle.has("enabled")&&cycle.get("enabled").getAsBoolean()){cycle.addProperty("startsAtEpochMs",now);cycle.addProperty("endsAtEpochMs",endsAt);}}after=JSON.toJson(desired);}j.after.put(f.getKey(),after);}
        long journalSize=0;for(String text:j.before.values())if(text!=null)journalSize+=text.length();for(String text:j.after.values())if(text!=null)journalSize+=text.length();if(journalSize>16_000_000)throw new IllegalArgumentException("Event recovery snapshot exceeds 16 MB");
        journal=j;saveJournal(); // Persist rollback BEFORE any live setting changes.
        try{for(var f:j.after.entrySet())put(f.getKey(),f.getValue());j.phase="ACTIVE";saveJournal();e.status="ACTIVE";e.message="";e.revision=UUID.randomUUID().toString();save();}
        catch(Exception failure){restore(false);throw failure;}
    }
    private static String applyTimes(String file,String text,long endsAt){if(text==null||!file.equals("cobbleserverutils-banners.properties"))return text;var matcher=java.util.regex.Pattern.compile("(?m)^(active\\.[^=]+\\.endEpochMs)=(\\d+)[ \t]*$").matcher(text);var out=new StringBuffer();while(matcher.find())if(Long.parseLong(matcher.group(2))>0)matcher.appendReplacement(out,java.util.regex.Matcher.quoteReplacement(matcher.group(1)+"="+(endsAt+60_000)));matcher.appendTail(out);return out.toString();}
    private String restoreTimes(String file,String text){
        if(text==null)return null;
        String expression=file.equals("cobbleserverutils-banners.properties")?"(active\\.[^=]+\\.endEpochMs|schedule\\.[^=]+\\.startEpochMs)":file.equals("cobbleserverutils-auto-rotation.properties")?"(batchEndEpochMs)":null;if(expression==null)return text;
        var pattern=java.util.regex.Pattern.compile("(?m)^"+expression+"=(\\d+)[ \\t]*$");var m=pattern.matcher(text);var out=new StringBuffer();while(m.find()){long end=Long.parseLong(m.group(2));if(end>journal.startedAt)m.appendReplacement(out,java.util.regex.Matcher.quoteReplacement(m.group(1)+"="+(clock.millis()+end-journal.startedAt)));}m.appendTail(out);return out.toString();
    }
    public synchronized List<String> restore(boolean keepConflicts)throws Exception{
        if(journal==null)return List.of();journal.conflicts.clear();
        for(String name:journal.before.keySet())if(!journal.restored.contains(name)){
            String current=content(name);if(Objects.equals(current,journal.after.get(name))||Objects.equals(current,journal.before.get(name))){put(name,restoreTimes(name,journal.before.get(name)));journal.restored.add(name);saveJournal();}else journal.conflicts.add(name);
        }
        var conflicts=List.copyOf(journal.conflicts);var event=db.events.get(journal.event);
        if(!conflicts.isEmpty()&&!keepConflicts){journal.phase="RECOVERY";saveJournal();if(event!=null){event.status="RECOVERY";event.message="Newer edits preserved: "+String.join(", ",conflicts);event.revision=UUID.randomUUID().toString();}save();return conflicts;}
        Path archive=root.resolve("event-history/"+journal.startedAt+"-"+journal.event+".json");atomic(archive,JSON.toJson(journal));
        if(event!=null){event.status="FINISHED";event.finishedAt=clock.millis();event.message=conflicts.isEmpty()?"Previous settings restored":"Newer edits kept; original snapshot retained in event-history";event.revision=UUID.randomUUID().toString();}save();
        Files.deleteIfExists(root.resolve("event-runtime.json"));journal=null;return conflicts;
    }
    public synchronized void mark(String id,String status,String message)throws Exception{var e=db.events.get(id);if(e!=null){e.status=status;e.message=message;e.revision=UUID.randomUUID().toString();save();}}
}
