package com.cobbleserverutils.neoforge;
import com.cobbleserverutils.loot.*;import com.mojang.serialization.*;import com.mojang.serialization.codecs.RecordCodecBuilder;import net.neoforged.neoforge.common.loot.*;import net.neoforged.neoforge.registries.*;import net.neoforged.bus.api.SubscribeEvent;import net.neoforged.fml.common.EventBusSubscriber;import net.minecraft.world.item.ItemStack;import net.minecraft.world.level.storage.loot.*;import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;import net.minecraft.resources.RegistryOps;import it.unimi.dsi.fastutil.objects.ObjectArrayList;
@EventBusSubscriber(modid=CobbleGachaNeoForge.ID)
public final class NativeChestLootModifier extends LootModifier {
 public static final ThreadLocal<Boolean> SIMULATING=ThreadLocal.withInitial(()->false);
 public static final MapCodec<NativeChestLootModifier> CODEC=RecordCodecBuilder.mapCodec(inst->codecStart(inst).apply(inst,NativeChestLootModifier::new));
 public NativeChestLootModifier(LootItemCondition[] conditions){super(conditions);}public MapCodec<? extends IGlobalLootModifier> codec(){return CODEC;}
 @SubscribeEvent public static void register(RegisterEvent event){if(event.getRegistryKey().equals(NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS))event.register(NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS,NativeItems.id("configured_loot"),()->CODEC);}
 protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot,LootContext context){
  if(SIMULATING.get())return loot;var id=context.getQueriedLootTableId();if(id==null)return loot;String table=id.toString();var config=ChestLootServer55.nativeConfig();
  if(config.enabled)for(var rule:config.rules)if(ChestLoot55.matches(rule,table)&&rule.chance>0){try{var ops=RegistryOps.create(JsonOps.INSTANCE,context.getLevel().getServer().reloadableRegistries().get());var pool=LootPool.CODEC.parse(ops,ChestLoot55.pool(rule)).getOrThrow();pool.addRandomItems(loot::add,context);}catch(Exception ex){System.err.println("[CobbleGacha] Invalid native loot rule "+rule.name+": "+ex.getMessage());}}
  com.cobbleserverutils.ChestLoot.applyNative(table,loot,context);return loot;
 }
}
