package com.cobbleserverutils;
import java.util.*;
import net.minecraft.world.level.storage.loot.*;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.providers.number.*;
import net.minecraft.world.item.*;
/** Legacy settings shared by real chest generation and isolated previews. */
public final class ChestLoot {
 public static final ChestLoot INSTANCE=new ChestLoot();
 public void register(){}
 public static List<LootPool> nativePools(String table){
  var c=ServerUtils.INSTANCE.getConfig();
  if(!c.getWishChestLootEnabled()||!c.getWishChestLootTables().contains(table))return List.of();
  var pools=new ArrayList<LootPool>();
  pools.add(LootPool.lootPool().setRolls(ConstantValue.exactly(1))
   .when(LootItemRandomChanceCondition.randomChance((float)(c.getWishChestLootChancePercent()/100)))
   .add(LootItem.lootTableItem(ModItems.INSTANCE.getARCEUS_WISH()).apply(SetItemCountFunction.setCount(UniformGenerator.between(Math.max(1,c.getWishChestMinCount()),Math.max(c.getWishChestMinCount(),c.getWishChestMaxCount()))))).build());
  var cap=net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("obc","bottle_cap"));
  if(cap!=Items.AIR)pools.add(LootPool.lootPool().setRolls(ConstantValue.exactly(1)).when(LootItemRandomChanceCondition.randomChance((float)(c.getSilverCapChestLootChancePercent()/100))).add(LootItem.lootTableItem(cap)).build());
  return pools;
 }
 public static void applyNative(String table,List<ItemStack> result,LootContext context){for(var pool:nativePools(table))pool.addRandomItems(result::add,context);}
}
