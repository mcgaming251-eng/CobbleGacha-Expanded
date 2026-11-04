package com.cobbleserverutils.client;

import java.io.IOException;
import java.nio.file.*;
import java.util.Properties;
import net.minecraft.*;

/** Player-side presentation preference. Never changes a pull or server state. */
public final class UiStyle36 {
 private static final Path FILE=com.cobbleserverutils.ConfigFiles56.relocate(Path.of("config","cobblegacha-ui.properties"));
 private static boolean modern=load();
 private UiStyle36(){}
 private static boolean load(){
  try{Properties p=new Properties();if(Files.isRegularFile(FILE))try(var in=Files.newInputStream(FILE)){p.load(in);}return !"classic".equalsIgnoreCase(p.getProperty("style","modern"));}
  catch(IOException e){System.err.println("[CobbleGacha] UI preference could not be read: "+e);return true;}
 }
 public static boolean modern(){return modern;}
 public static void toggle(){modern=!modern;try{Files.createDirectories(FILE.getParent());Properties p=new Properties();p.setProperty("style",modern?"modern":"classic");try(var out=Files.newOutputStream(FILE)){p.store(out,"CobbleGacha client UI preference");}}catch(IOException e){System.err.println("[CobbleGacha] UI preference could not be saved: "+e);}}
 public static void classicOverlay(Object owner,net.minecraft.client.gui.GuiGraphics g,int mx,int my){
  if(modern||!WishHud30.active(owner))return;
  net.minecraft.client.gui.screens.Screen s=(net.minecraft.client.gui.screens.Screen)owner;int x=12,y=s.height-30,w=92,h=22;
  CelestialSkin31.button(g,x,y,w,h,"NEW UI",0xff8ddadf,true,mx>=x&&mx<x+w&&my>=y&&my<y+h);
 }
 public static boolean classicClick(Object owner,double mx,double my,int button){
  if(modern||!WishHud30.active(owner))return false;
  net.minecraft.client.gui.screens.Screen s=(net.minecraft.client.gui.screens.Screen)owner;
  if(mx>=12&&mx<104&&my>=s.height-30&&my<s.height-8){if(button==0)toggle();return true;}
  return false;
 }
}
