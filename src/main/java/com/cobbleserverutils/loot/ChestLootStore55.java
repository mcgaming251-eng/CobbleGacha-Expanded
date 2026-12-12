package com.cobbleserverutils.loot;
import java.nio.file.*;import java.nio.charset.StandardCharsets;import java.util.*;import com.cobbleserverutils.economy.BankStore67;
public final class ChestLootStore55 {
 private static boolean shared(){return com.cobbleserverutils.economy.SettingsSync.shared("chest-loot");}
 public static ChestLoot55.Config read(Path p)throws Exception{
 if(shared())return ChestLoot55.JSON.fromJson(com.cobbleserverutils.economy.NetworkSettings.current("chest-loot"),ChestLoot55.Config.class);
if(!Files.exists(p))return ChestLootPresets57.fresh();if(Files.size(p)>100000)throw new IllegalArgumentException("Chest loot config is too large");var c=ChestLoot55.JSON.fromJson(Files.readString(p),ChestLoot55.Config.class);return ChestLootPresets57.upgrade(ChestLoot55.validate(c,s->true,s->true));}
 public static void initialize(Path p)throws Exception{if(shared())return;var c=read(p);if(!Files.exists(p)||!com.google.gson.JsonParser.parseString(Files.readString(p)).getAsJsonObject().has("presetRevision")){if(Files.exists(p))Files.copy(p,p.resolveSibling(p.getFileName()+".pre-presets57-"+UUID.randomUUID()+".bak"));BankStore67.atomic(p,ChestLoot55.JSON.toJson(c));}}
 public static Path write(Path p,ChestLoot55.Config c,String expected)throws Exception{var old=read(p);if(!ChestLoot55.revision(old).equals(expected))throw new IllegalStateException("Another admin changed the rules; reopen before saving");if(shared()){com.cobbleserverutils.economy.SettingsSync.save("chest-loot",ChestLoot55.JSON.toJson(c));return null;}Path backup=null;if(Files.exists(p)){backup=p.resolveSibling(p.getFileName()+"."+UUID.randomUUID()+".bak");Files.copy(p,backup);}BankStore67.atomic(p,ChestLoot55.JSON.toJson(c));return backup;}
 public static void restore(Path p,ChestLoot55.Config old)throws Exception{if(shared())return;BankStore67.atomic(p,ChestLoot55.JSON.toJson(old));}
}
