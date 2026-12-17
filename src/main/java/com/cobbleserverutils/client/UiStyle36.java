package com.cobbleserverutils.client;

import java.io.IOException;
import java.nio.file.*;
import java.util.Properties;
import net.minecraft.*;

/** Player-side presentation preference. Never changes a pull or server state. */
public final class UiStyle36 {
 private static final Path FILE=com.cobbleserverutils.ConfigFiles56.relocate(Path.of("config","cobblegacha-ui.properties"));
 private static final Properties preferences=load();
 private UiStyle36(){}
 private static Properties load(){
  Properties values=new Properties();
  try{if(Files.isRegularFile(FILE))try(var in=Files.newInputStream(FILE)){values.load(in);}}
  catch(IOException | IllegalArgumentException e){System.err.println("[CobbleGacha] UI preference could not be read: "+e);}
  // The menu had an older look to choose until alpha 68.
  values.remove("style");
  return values;
 }
 public enum WishFx { FULL, STATIC, FLAT }
 public static WishFx wishFx(){
  return switch(preferences.getProperty("wishItemAnimation","on").toLowerCase(java.util.Locale.ROOT)){
   case "off" -> WishFx.STATIC;
   case "low", "flat" -> WishFx.FLAT;
   default -> WishFx.FULL;
  };
 }
 static void wishFx(WishFx fx){save("wishItemAnimation",switch(fx){case FULL->"on";case STATIC->"off";case FLAT->"flat";});}
 static String value(String key,String normal){return preferences.getProperty(key,normal);}
 /** Remembers a choice; write() puts it on disk. */
 static void put(String key,String value){preferences.setProperty(key,value);}
 private static void save(String key,String value){put(key,value);write();}
 static void write(){
  try{
   Files.createDirectories(FILE.getParent());
   try(var out=Files.newOutputStream(FILE)){preferences.store(out,"CobbleGacha client UI preferences");}
  }catch(IOException e){System.err.println("[CobbleGacha] UI preference could not be saved: "+e);}
 }
}
