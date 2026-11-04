package com.cobbleserverutils.loot;
import com.google.gson.*;import net.minecraft.*;import net.minecraft.server.MinecraftServer;import com.mojang.serialization.JsonOps;import java.util.*;
/** Isolated chest inventory, explicit RNG seed. Never fills a real block or a player's inventory. */
public final class LootSimulation57 {
 public static final class Slot {public String item="",name="";public int count;}
 public static final class Result {public String table="",note="";public int size=27;public List<Slot> slots=new ArrayList<>();}
 static final class Budget {int nodes,tables,maps;Set<String> path=new HashSet<>();}
 public static Result run(MinecraftServer server,net.minecraft.server.level.ServerPlayer player,ChestLoot55.Config saved,ChestLoot55.Config draft,String selected,int size,Collection<String> catalog){
  if(size!=27&&size!=54)throw new IllegalArgumentException("Choose 27 or 54 slots");var random=new Random();List<String> eligible=catalog.stream().filter(ChestLoot55::chest).toList();
  if(selected.equals("RANDOM")){if(eligible.isEmpty())throw new IllegalArgumentException("No loaded chest tables found");selected=eligible.get(random.nextInt(eligible.size()));}
  if(!ChestLoot55.id(selected)||!catalog.contains(selected))throw new IllegalArgumentException("Unknown loot table; refresh the chest list");
  var ops=net.minecraft.resources.RegistryOps.create(JsonOps.INSTANCE,server.reloadableRegistries().get());var budget=new Budget();
  JsonObject json=table(server,selected,saved,draft,ops,budget);var cloned=net.minecraft.world.level.storage.loot.LootTable.DIRECT_CODEC.parse(ops,json).getOrThrow();
  var context=new net.minecraft.world.level.storage.loot.LootParams(player.serverLevel(),Map.<net.minecraft.world.level.storage.loot.parameters.LootContextParam<?>,Object>of(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN,player.position(),net.minecraft.world.level.storage.loot.parameters.LootContextParams.THIS_ENTITY,player),Map.of(),0);
  var inventory=new net.minecraft.world.SimpleContainer(size);com.cobbleserverutils.neoforge.NativeChestLootModifier.SIMULATING.set(true);try{cloned.fill(inventory,context,random.nextLong(1,Long.MAX_VALUE));}finally{com.cobbleserverutils.neoforge.NativeChestLootModifier.SIMULATING.remove();}var result=new Result();result.table=selected;result.size=size;
  for(int i=0;i<size;i++){var stack=inventory.getItem(i);var slot=new Slot();if(!stack.isEmpty()){slot.item=net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();slot.name=stack.getHoverName().getString();if(slot.name.length()>100)slot.name=slot.name.substring(0,100);slot.count=stack.getCount();}result.slots.add(slot);}
  result.note="Normal loot + draft rules. Current dimension/origin; luck 0."+(budget.maps>0?" Map/reference functions omitted in preview.":"");return result;
 }
 static JsonObject table(MinecraftServer server,String id,ChestLoot55.Config saved,ChestLoot55.Config draft,com.mojang.serialization.DynamicOps<JsonElement> ops,Budget b){
  if(++b.tables>32||!b.path.add(id))throw new IllegalArgumentException("This table has too many or recursive references to simulate");
  try{var key=net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE,net.minecraft.resources.ResourceLocation.parse(id));var loaded=server.reloadableRegistries().getLootTable(key);JsonObject json=net.minecraft.world.level.storage.loot.LootTable.DIRECT_CODEC.encodeStart(ops,loaded).getOrThrow().getAsJsonObject();var pools=json.has("pools")?json.getAsJsonArray("pools"):new JsonArray();
   // NeoForge applies global modifiers to the queried table, not raw nested references.
   // Cobblemon adds nested chest tables; applying draft rules to those doubles rewards.
   if(b.path.size()==1)for(var pool:com.cobbleserverutils.ChestLoot.nativePools(id))pools.add(net.minecraft.world.level.storage.loot.LootPool.CODEC.encodeStart(ops,pool).getOrThrow());
   if(draft.enabled&&b.path.size()==1)for(var r:draft.rules)if(ChestLoot55.matches(r,id)&&r.chance>0)pools.add(ChestLoot55.pool(r));json.add("pools",pools);scrub(server,json,saved,draft,ops,b);return json;
  }finally{b.path.remove(id);}
 }
 static void scrub(MinecraftServer s,JsonElement node,ChestLoot55.Config saved,ChestLoot55.Config draft,com.mojang.serialization.DynamicOps<JsonElement> ops,Budget b){
  if(++b.nodes>20000)throw new IllegalArgumentException("This loot table is too large to preview");
  if(node.isJsonArray()){var a=node.getAsJsonArray();for(int i=a.size()-1;i>=0;i--){var v=a.get(i);if(v.isJsonObject()&&v.getAsJsonObject().has("function")){String f=v.getAsJsonObject().get("function").getAsString();if(f.equals("minecraft:exploration_map")||f.equals("minecraft:reference")){a.remove(i);b.maps++;continue;}if(!f.startsWith("minecraft:"))throw new IllegalArgumentException("Custom loot functions cannot be simulated safely: "+f);}scrub(s,v,saved,draft,ops,b);}}
  else if(node.isJsonObject()){var o=node.getAsJsonObject();if(o.has("type")&&o.get("type").isJsonPrimitive()){String type=o.get("type").getAsString();if(!type.startsWith("minecraft:"))throw new IllegalArgumentException("Custom loot entry cannot be previewed: "+type);if(type.equals("minecraft:loot_table")&&o.has("value")&&o.get("value").isJsonPrimitive()){o.add("value",table(s,o.get("value").getAsString(),saved,draft,ops,b));return;}}
   for(var e:new ArrayList<>(o.entrySet()))scrub(s,e.getValue(),saved,draft,ops,b);
  }
 }
}
