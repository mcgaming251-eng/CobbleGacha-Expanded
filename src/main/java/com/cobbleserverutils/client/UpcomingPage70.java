package com.cobbleserverutils.client;

import com.cobbleserverutils.banner.BannerDirectHooks;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;

/** What the Upcoming page shows: the scheduled banners, their pools, and which ones the player wants to hear about. */
final class UpcomingPage70 {
 private static final DateTimeFormatter WHEN=DateTimeFormatter.ofPattern("EEE d MMM  HH:mm",Locale.ENGLISH);
 private static Set<String> reminders;

 private UpcomingPage70(){}

 // ---------- data ----------
 @SuppressWarnings("unchecked") static List<Object> list(){return (List<Object>)WishHud30.get(BannerDirectHooks.class,"upcomingBanners");}
 static String id(Object b){return WishHud30.str(b,"id");}
 static int index(Object b){return (Integer)WishHud30.get(b,"index");}
 static int accent(Object b){return 0xff000000|(Integer)WishHud30.get(b,"accent");}
 static long remaining(Object b){return (Long)WishHud30.invoke(b,"remaining");}
 static long duration(Object b){return (Long)WishHud30.get(b,"durationMs");}
 static boolean waiting(Object b){return (Boolean)WishHud30.get(b,"waiting")&&remaining(b)<=0;}
 static List<Object> pool(Object b){return WishHud30.pool(-1-index(b));}
 static String countdown(Object b){return waiting(b)?"Waiting for a free slot":"Starts in "+WishHud30.time(remaining(b));}
 static String when(long epochMs){return WHEN.format(Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault()));}
 static String days(long ms){long h=Math.max(0,ms/3_600_000L);return h>=48?(h/24)+" days":h>=24?"1 day":h+"h";}
 static List<String> rateupIds(Object b){List<String> out=new ArrayList<>();for(String raw:WishHud30.str(b,"rateups").split(",")){String s=raw.trim();if(!s.isEmpty())out.add(s);}return out;}

 // ---------- reminders (the server sends the chat message; this only remembers the toggle) ----------
 private static Path reminderFile(){return net.minecraft.client.Minecraft.getInstance().gameDirectory.toPath().resolve("config/cobbleserverutils-client-reminders.txt");}
 static Set<String> reminders(){
  if(reminders==null){reminders=new LinkedHashSet<>();try{Path p=reminderFile();if(Files.exists(p))for(String line:Files.readAllLines(p))if(!line.isBlank())reminders.add(line.trim());}catch(Exception ignored){}}
  return reminders;
 }
 private static void saveReminders(){
  try{Set<String> live=new HashSet<>();for(Object b:list())live.add(id(b).toLowerCase(Locale.ROOT));reminders().retainAll(live);Path p=reminderFile();Files.createDirectories(p.getParent());Files.write(p,reminders());}catch(Exception ignored){}
 }
 private static void command(String text){var player=net.minecraft.client.Minecraft.getInstance().player;if(player!=null)player.connection.sendCommand(text);}
 static void toggleReminder(Object b){String key=id(b).toLowerCase(Locale.ROOT);if(!reminders().remove(key))reminders().add(key);saveReminders();command("gacharemind toggle "+id(b));}
 static void remindAll(){for(Object b:list())reminders().add(id(b).toLowerCase(Locale.ROOT));saveReminders();command("gacharemind all");}

 static String alongside(List<Object> all,Object b){
  long start=remaining(b);
  for(Object o:all)if(o!=b&&Math.abs(remaining(o)-start)<60_000L&&!waiting(o)&&!waiting(b))return WishHud30.str(o,"name");
  return null;
 }

 static double[] tierOdds(List<Object> entries){
  double[] odds=new double[6];
  for(Object e:entries){int rank=(Integer)WishHud30.get(e,"rank");if(rank>=1&&rank<=5)odds[rank]=Math.max(odds[rank],(Double)WishHud30.get(e,"tierRate"));}
  if(odds[1]<=0){double rest=0;for(int r=2;r<=5;r++)rest+=odds[r];odds[1]=Math.max(0,100-rest);}
  return odds;
 }

}
