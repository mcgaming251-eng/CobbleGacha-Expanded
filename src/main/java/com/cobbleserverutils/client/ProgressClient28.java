package com.cobbleserverutils.client;
import com.cobbleserverutils.*;
import com.cobbleserverutils.banner.*;
import com.cobbleserverutils.economy.*;
import net.minecraft.*;
import java.util.*;
import java.text.SimpleDateFormat;

public final class ProgressClient28 {
 static String filter="GLOBAL";static int page;
 /** The only rarity the history shows, from 0 for common to 4 for legendary, or -1 for all of them. */
 static int rarity=-1;
 static final String[] KEYS={"GLOBAL","GACHA","SOLAR","LUNAR","VERDANT"};
 static String name(String key){return key.equals("GLOBAL")?"All Wishes":WishKind27.valueOf(key).label;}
 static Pity28.View view(){return WishClient27.state.progress;}
 public static boolean intercept(String action){
  if(!action.equals("PITYCONFIG"))return false;
  try{var f=BannerEditorHooks.class.getDeclaredField("mode");f.setAccessible(true);f.set(null,"MAIN");}catch(Exception e){throw new IllegalStateException(e);}
  net.minecraft.client.Minecraft mc=net.minecraft.client.Minecraft.getInstance();mc.setScreen(new PityScreen28(mc.screen,view()));return true;
 }
 static List<GachaEntry> entries(){var v=view();return v==null?List.of():v.history.getOrDefault(filter,List.of());}
 /** What the history lists, oldest first: the latest pulls, or every pull of the chosen rarity the server sent. */
 static List<GachaEntry> shown(){
  List<GachaEntry> latest=entries();if(rarity<0)return latest;
  List<GachaEntry> out=new ArrayList<>();var v=view();
  if(v!=null&&v.older!=null){
   long first=latest.isEmpty()?Long.MAX_VALUE:latest.get(0).getTime();
   for(var e:v.older)if((filter.equals("GLOBAL")||filter.equals(e.wishType28)&&e.getTime()<first)&&ProgressPage71.rank(e.getTier())==rarity)out.add(e);
  }
  for(var e:latest)if(ProgressPage71.rank(e.getTier())==rarity)out.add(e);
  return out;
 }
}
