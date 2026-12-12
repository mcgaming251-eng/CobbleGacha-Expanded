package com.cobbleserverutils.economy;
import java.nio.file.*;import com.google.gson.*;import com.cobbleserverutils.platform.loader.PlatformLoader;
/** Revisioned public-disclosure setting, independent of the asynchronous bank-report queue. */
public final class Rankings58 {
 public static final class Settings {public boolean enabled=true;public long revision;}
 private static final Gson JSON=new Gson();
 private static volatile boolean enabled=true;private static volatile long revision;
 public static boolean enabled(){return enabled;}public static long revision(){return revision;}
 private static Path file(){return PlatformLoader.getInstance().getConfigDir().resolve("cobblegacha/cobblegacha-leaderboard.json");}
 public static Settings read(Path p)throws Exception{if(!Files.exists(p))return new Settings();if(Files.size(p)>4096)throw new IllegalArgumentException("Leaderboard config too large");JsonElement json=JsonParser.parseString(Files.readString(p));if(!json.isJsonObject()||!json.getAsJsonObject().has("enabled")||!json.getAsJsonObject().get("enabled").isJsonPrimitive()||!json.getAsJsonObject().getAsJsonPrimitive("enabled").isBoolean())throw new IllegalArgumentException("Leaderboard enabled must be true or false");var s=JSON.fromJson(json,Settings.class);if(json.getAsJsonObject().has("revision")){try{long n=json.getAsJsonObject().get("revision").getAsBigDecimal().toBigIntegerExact().longValueExact();if(n<0||n==Long.MAX_VALUE)throw new ArithmeticException();s.revision=n;}catch(Exception ex){throw new IllegalArgumentException("Invalid leaderboard revision");}}return s;}
 public static void load(){try{var s=read(file());enabled=s.enabled;revision=s.revision;}catch(Exception e){enabled=false;revision=0;System.err.println("[CobbleGacha] Public rankings disabled; config preserved: "+e.getMessage());}}
 public static void save(Path p,boolean next,boolean expected)throws Exception{save(p,next,expected,-1);}
 public static Settings save(Path p,boolean next,boolean expected,long expectedRevision)throws Exception{Settings old=read(p);if(old.enabled!=expected||(expectedRevision>=0&&old.revision!=expectedRevision))throw new IllegalStateException("Another admin changed rankings; the latest setting has been restored");Settings s=new Settings();s.enabled=next;s.revision=Math.addExact(old.revision,1);BankStore67.atomic(p,JSON.toJson(s));return s;}
 public static void set(boolean next,boolean expected)throws Exception{set(next,expected,revision);}
 static String settingsJson(){return JSON.toJson(java.util.Map.of("enabled",enabled));}
 static void applyShared(String json,long version){
  JsonElement parsed=JsonParser.parseString(json);
  if(!parsed.isJsonObject()||!parsed.getAsJsonObject().has("enabled")
    ||!parsed.getAsJsonObject().get("enabled").isJsonPrimitive()||!parsed.getAsJsonObject().getAsJsonPrimitive("enabled").isBoolean()){
   throw new IllegalArgumentException("Invalid shared rankings setting");
  }
  enabled=parsed.getAsJsonObject().get("enabled").getAsBoolean();revision=version;
 }
 public static void set(boolean next,boolean expected,long expectedRevision)throws Exception{
  if(SettingsSync.shared("rankings")){
   if(enabled!=expected||revision!=expectedRevision)throw new IllegalArgumentException("Network rankings changed. Refresh and try again.");
   SettingsSync.save("rankings",JSON.toJson(java.util.Map.of("enabled",next)));return;
  }
  var s=save(file(),next,expected,expectedRevision);enabled=s.enabled;revision=s.revision;
 }
 public static void allow(boolean admin,boolean operator){allow(enabled,admin,operator);}
 public static void allow(boolean publicEnabled,boolean admin,boolean operator){if(admin&&!operator)throw new IllegalArgumentException("OP permission required");if(!admin&&!publicEnabled)throw new IllegalStateException("Public rankings are disabled by the server");}
}
