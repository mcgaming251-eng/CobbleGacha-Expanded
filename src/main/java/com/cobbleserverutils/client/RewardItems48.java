package com.cobbleserverutils.client;
import net.minecraft.*;
import java.util.*;
/** Registry-wide fallback for display-name-only historical reward descriptions. */
public final class RewardItems48 {
 public static Object fallback(Object resolved,String raw){return resolved!=null?resolved:resolve(raw);}
 static String language="";static int size=-1;static final Map<String,net.minecraft.world.item.Item> names=new HashMap<>();static final Set<String> ambiguous=new HashSet<>();
 public static String key(String raw){return raw==null?"":raw.replaceAll("§.","").toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]","");}
 static void add(String name,net.minecraft.world.item.Item item){String k=key(name);if(k.isEmpty()||ambiguous.contains(k))return;net.minecraft.world.item.Item old=names.putIfAbsent(k,item);if(old!=null&&old!=item){names.remove(k);ambiguous.add(k);}}
 public static Object resolve(String raw){if(raw==null||raw.isBlank())return null;
  var registry=net.minecraft.core.registries.BuiltInRegistries.ITEM;
  if(raw.contains(":")){try{net.minecraft.resources.ResourceLocation id=net.minecraft.resources.ResourceLocation.parse(raw.trim());if(id!=null&&registry.containsKey(id))return new net.minecraft.world.item.ItemStack(registry.get(id));}catch(IllegalArgumentException ignored){}return null;}
  String lang=net.minecraft.client.Minecraft.getInstance().getLanguageManager().getSelected();int current=registry.keySet().size();
  if(size!=current||!language.equals(lang)){names.clear();ambiguous.clear();for(net.minecraft.world.item.Item item:registry){var id=registry.getKey(item);if(id.toString().equals("minecraft:air"))continue;add(id.getPath(),item);add(com.cobbleserverutils.mode.CompanionRewards.title(new net.minecraft.world.item.ItemStack(item)),item);add(item.getDescription().getString(),item);}size=current;language=lang;}
  net.minecraft.world.item.Item item=names.get(key(raw));return item==null?null:new net.minecraft.world.item.ItemStack(item);
 }
}
