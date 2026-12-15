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
  return values;
 }
 public static boolean modern(){return !"classic".equalsIgnoreCase(preferences.getProperty("style","modern"));}
 public enum WishFx { FULL, STATIC, FLAT }
 public static WishFx wishFx(){
  return switch(preferences.getProperty("wishItemAnimation","on").toLowerCase(java.util.Locale.ROOT)){
   case "off" -> WishFx.STATIC;
   case "low", "flat" -> WishFx.FLAT;
   default -> WishFx.FULL;
  };
 }
 public static void toggle(){save("style",modern()?"classic":"modern");}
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
 public static void classicOverlay(Object owner,net.minecraft.client.gui.GuiGraphics g,int mx,int my){
  if(modern()||!WishHud30.active(owner))return;
  net.minecraft.client.gui.screens.Screen s=(net.minecraft.client.gui.screens.Screen)owner;int x=12,y=s.height-30,w=92,h=22;
  CelestialSkin31.button(g,x,y,w,h,"NEW UI",0xff8ddadf,true,mx>=x&&mx<x+w&&my>=y&&my<y+h);
  CelestialSkin31.button(g,x,y-26,118,h,"SETTINGS",
      0xff8ddadf,true,mx>=x&&mx<x+118&&my>=y-26&&my<y-4);
 }
 public static boolean classicClick(Object owner,double mx,double my,int button){
  if(modern()||!WishHud30.active(owner))return false;
  net.minecraft.client.gui.screens.Screen s=(net.minecraft.client.gui.screens.Screen)owner;
  if(mx>=12&&mx<130&&my>=s.height-56&&my<s.height-34){if(button==0)GachaOptionsScreen.open();return true;}
  if(mx>=12&&mx<104&&my>=s.height-30&&my<s.height-8){if(button==0)toggle();return true;}
  return false;
 }
}
