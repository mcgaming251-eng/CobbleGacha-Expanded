package com.cobbleserverutils.economy;
import java.util.Locale;
/** Form aliases used by Cobblemon's display names and regional appearance properties. */
public final class ShopForm71 {
 public static String key(String value){
  if(value==null)return "";String s=value.trim().toLowerCase(Locale.ROOT);s=s.substring(s.indexOf(':')+1).replace("-","").replace("_","").replace(" ","");
  return switch(s){case "normal","default","standard","none"->"";case "alola","alolan"->"alolan";case "galar","galarian"->"galarian";case "hisui","hisuian"->"hisuian";case "paldea","paldean"->"paldean";default->s;};
 }
 public static boolean matches(String actual,String requested){return key(actual).equals(key(requested));}
}
