package com.cobbleserverutils;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;

/** Central configuration routing. World/player save data deliberately stays in its world. */
public final class ConfigFiles56 {
 private static final Set<Path> prepared=java.util.concurrent.ConcurrentHashMap.newKeySet();
 private ConfigFiles56(){}
 static boolean owned(String name){return name.equals("cobbleserverutils.json")||name.startsWith("cobbleserverutils.json.")||name.startsWith("cobbleserverutils-")||name.startsWith("cobblegacha-")||name.equals("wish-pity28.json")||name.startsWith("wish-pity28.json.");}
 public static synchronized Path prepare(Path root){
  Path absolute=root.toAbsolutePath().normalize();if(prepared.contains(absolute))return root;
  try{
   Files.createDirectories(root);Path folder=root.resolve("cobblegacha");Files.createDirectories(folder);
   try(var files=Files.list(root)){
    for(Path from:files.filter(p->Files.isRegularFile(p,LinkOption.NOFOLLOW_LINKS)&&owned(p.getFileName().toString())).toList()){
     Path dest=folder.resolve(from.getFileName());
     if(Files.exists(dest,LinkOption.NOFOLLOW_LINKS)){
      Path archive=folder.resolve("legacy-conflicts");Files.createDirectories(archive);
      dest=archive.resolve(from.getFileName()+"."+UUID.randomUUID()+".legacy");
      System.err.println("[CobbleGacha] Kept consolidated config; preserved older root file at "+dest);
     }
     // No REPLACE_EXISTING: settings are never overwritten by migration.
     Files.move(from,dest);
    }
   }
   prepared.add(absolute);return root;
  }catch(IOException ex){throw new IllegalStateException("Cannot consolidate CobbleGacha configs; refusing to reset settings",ex);}
 }
 public static Path relocate(Path path){
  if(path==null||path.getFileName()==null||path.getParent()==null)return path;
  Path parent=path.getParent();String name=path.getFileName().toString();
  if(!owned(name))return path;
  if(parent.getFileName()!=null&&(parent.getFileName().toString().equals("config")||prepared.contains(parent.toAbsolutePath().normalize()))){
   prepare(parent);return parent.resolve("cobblegacha").resolve(path.getFileName());
  }
  if(parent.getFileName()!=null&&parent.getFileName().toString().equals("cobblegacha")){
   Path root=parent.getParent();if(root!=null&&root.getFileName()!=null&&root.getFileName().toString().equals("config"))prepare(root);
  }
  return path;
 }
}
