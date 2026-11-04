package com.cobbleserverutils;

import com.cobblemon.mod.common.api.pokemon.PokemonSpecies;
import com.cobblemon.mod.common.api.pokemon.evolution.PreEvolution;
import com.cobblemon.mod.common.api.spawning.CobblemonSpawnPools;
import com.cobblemon.mod.common.api.spawning.detail.PokemonSpawnDetail;
import com.cobblemon.mod.common.api.spawning.detail.SpawnDetail;
import com.cobblemon.mod.common.pokemon.Species;
import com.cobblemon.mod.common.util.ResourceLocationExtensionsKt;
import com.cobbleserverutils.banner.ExclusiveTierHooks;
import com.cobbleserverutils.compat.CobblemonVersionCompat;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import kotlin.Metadata;
import kotlin.collections.CollectionsKt;
import kotlin.jvm.internal.Intrinsics;
import kotlin.jvm.internal.SourceDebugExtension;
import kotlin.text.StringsKt;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;

public final class GachaPools {
   @NotNull
   public static final GachaPools INSTANCE = new GachaPools();
   @NotNull
   private static List<Species> rare = CollectionsKt.emptyList();
   @NotNull
   private static List<Species> epic = CollectionsKt.emptyList();
   @NotNull
   private static List<Species> ultra = CollectionsKt.emptyList();
   @NotNull
   private static List<Species> legendary = CollectionsKt.emptyList();
   @NotNull
   private static List<? extends net.minecraft.world.item.Item> megaStones = CollectionsKt.emptyList();

   private GachaPools() {
   }

   @NotNull
   public final List<Species> getRare() {
      return rare;
   }

   @NotNull
   public final List<Species> getEpic() {
      return epic;
   }

   @NotNull
   public final List<Species> getUltra() {
      return ultra;
   }

   @NotNull
   public final List<Species> getLegendary() {
      return legendary;
   }

   @NotNull
   public final List<net.minecraft.world.item.Item> getMegaStones() {
      return (List<net.minecraft.world.item.Item>)(List<?>)megaStones;
   }

   public final void rebuild() {
      try {
         HashMap byBucket = new HashMap();

         for (SpawnDetail detail : CobblemonSpawnPools.INSTANCE.getWORLD_SPAWN_POOL().getDetails()) {
            Object var10000 = detail instanceof PokemonSpawnDetail ? (PokemonSpawnDetail)detail : null;
            if ((detail instanceof PokemonSpawnDetail ? (PokemonSpawnDetail)detail : null) != null) {
               PokemonSpawnDetail pokemonDetail = (PokemonSpawnDetail)var10000;
               String var55 = pokemonDetail.getPokemon().getSpecies();
               if (var55 != null) {
                  String speciesName = var55;
                  if (!StringsKt.equals(speciesName, "random", true)) {
                     Species var56 = PokemonSpecies.getByIdentifier(
                        ResourceLocationExtensionsKt.asIdentifierDefaultingNamespace(speciesName, "cobblemon")
                     );
                     if (var56 != null) {
                        Species species = var56;
                        int guard = 0;

                        while (guard++ < 12) {
                           PreEvolution var58 = species.getPreEvolution();
                           if (var58 == null) {
                              break;
                           }

                           species = var58.getSpecies();
                        }

                        Map e$iv = byBucket;
                        String var59 = CobblemonVersionCompat.bucketName(pokemonDetail).toLowerCase(Locale.ROOT);
                        Intrinsics.checkNotNullExpressionValue(var59, "toLowerCase(...)");
                        String key$iv = var59;
                        int $i$f$getOrPut = 0;
                        Object value$iv = e$iv.get(key$iv);
                        if (value$iv == null) {
                           int $i$a$_getOrPut_GachaPools$rebuild$1 = 0;
                           Object answer$iv = new HashMap();
                           e$iv.put(key$iv, answer$iv);
                           var10000 = answer$iv;
                        } else {
                           var10000 = value$iv;
                        }

                        e$iv = (Map)var10000;
                        e$iv.put(species.getResourceIdentifier(), species);
                     }
                  }
               }
            }
         }

         String[] var20 = new String[]{"uncommon", "rare"};
         rare = rebuild$merge(byBucket, var20);
         var20 = new String[]{"ultra-rare"};
         epic = rebuild$merge(byBucket, var20);
         var20 = new String[]{"rare", "ultra-rare"};
         ultra = rebuild$merge(byBucket, var20);
         Iterable $this$map$iv = ServerUtils.INSTANCE.getConfig().getLegendaryLabels();
         int $i$f$map = 0;
         var destination$iv$iv = new ArrayList(CollectionsKt.collectionSizeOrDefault($this$map$iv, 10));
         int $i$f$mapTo = 0;

         for (Object item$iv$iv : $this$map$iv) {
            String var48 = (String)item$iv$iv;
            int $i$a$_map_GachaPools$rebuild$labels$1 = 0;
            String var61 = var48.toLowerCase(Locale.ROOT);
            Intrinsics.checkNotNullExpressionValue(var61, "toLowerCase(...)");
            destination$iv$iv.add(var61);
         }

         Set labels = CollectionsKt.toSet((Iterable & List)destination$iv$iv);
         $this$map$iv = PokemonSpecies.getImplemented();
         $i$f$map = 0;
         destination$iv$iv = new ArrayList();
         $i$f$mapTo = 0;

         for (Object element$iv$iv : $this$map$iv) {
            Species sp = (Species)element$iv$iv;
            int $i$a$_filter_GachaPools$rebuild$2 = 0;
            var $this$any$iv = sp.getLabels();
            int $i$f$any = 0;
            boolean var62;
            if ($this$any$iv instanceof Collection && ((Collection)$this$any$iv).isEmpty()) {
               var62 = false;
            } else {
               Iterator var14 = $this$any$iv.iterator();

               while (true) {
                  if (!var14.hasNext()) {
                     var62 = false;
                     break;
                  }

                  Object element$iv = var14.next();
                  String it = (String)element$iv;
                  int $i$a$_any_GachaPools$rebuild$2$1 = 0;
                  String var10001 = it.toLowerCase(Locale.ROOT);
                  Intrinsics.checkNotNullExpressionValue(var10001, "toLowerCase(...)");
                  if (labels.contains(var10001)) {
                     var62 = true;
                     break;
                  }
               }
            }

            if (var62) {
               destination$iv$iv.add(element$iv$iv);
            }
         }

         $this$map$iv = (Iterable & List)destination$iv$iv;
         $i$f$map = 0;
         HashSet set$iv = new HashSet();
         destination$iv$iv = new ArrayList();

         for (Object e$iv : $this$map$iv) {
            Species it = (Species)e$iv;
            int $i$a$_distinctBy_GachaPools$rebuild$3 = 0;
            Object key$iv = it.getResourceIdentifier();
            if (set$iv.add(key$iv)) {
               destination$iv$iv.add(e$iv);
            }
         }

         $this$map$iv = (Iterable & List)destination$iv$iv;
         $i$f$map = 0;
         legendary = CollectionsKt.sortedWith($this$map$iv, new GachaPools$rebuild$$inlined$sortedBy$1());
         rare = ExclusiveTierHooks.exclude(rare, legendary);
         epic = ExclusiveTierHooks.exclude(epic, legendary);
         ultra = ExclusiveTierHooks.exclude(ultra, legendary);
         megaStones = this.detectMegaStones();
         Logger var63 = ServerUtils.INSTANCE.getLOGGER();
         Object[] var28 = new Object[]{rare.size(), epic.size(), ultra.size(), legendary.size(), megaStones.size()};
         var63.info("Pools do gacha montados: raro={}, Ã©pico={}, ultra={}, lendÃ¡rio={}, mega stones={}", var28);
      } catch (Exception var19) {
         ServerUtils.INSTANCE.getLOGGER().error("Falha ao montar os pools do gacha a partir dos spawns do Cobblemon", var19);
      }
   }

   private final List<net.minecraft.world.item.Item> detectMegaStones() {
      UtilsConfig config = ServerUtils.INSTANCE.getConfig();
      Set namespaces = CollectionsKt.toSet(config.getMegaStoneNamespaces());
      List suffixes = config.getMegaStonePathSuffixes();
      LinkedHashSet result = new LinkedHashSet();

      for (Entry idStr : net.minecraft.core.registries.BuiltInRegistries.ITEM.entrySet()) {
         Intrinsics.checkNotNull(idStr);
         net.minecraft.resources.ResourceKey key = (net.minecraft.resources.ResourceKey)idStr.getKey();
         net.minecraft.world.item.Item item = (net.minecraft.world.item.Item)idStr.getValue();
         net.minecraft.resources.ResourceLocation id = key.location();
         if (namespaces.contains(id.getNamespace())) {
            var $this$any$iv = suffixes;
            int $i$f$any = 0;
            boolean var20;
            if ($this$any$iv instanceof Collection && ((Collection)$this$any$iv).isEmpty()) {
               var20 = false;
            } else {
               Iterator var12 = $this$any$iv.iterator();

               while (true) {
                  if (!var12.hasNext()) {
                     var20 = false;
                     break;
                  }

                  Object element$iv = var12.next();
                  String it = (String)element$iv;
                  int $i$a$_any_GachaPools$detectMegaStones$1 = 0;
                  String var10000 = id.getPath();
                  Intrinsics.checkNotNullExpressionValue(var10000, "getPath(...)");
                  if (StringsKt.endsWith(var10000, it, false)) {
                     var20 = true;
                     break;
                  }
               }
            }

            if (var20) {
               result.add(item);
            }
         }
      }

      for (String idStrx : config.getMegaStoneExtraItemIds()) {
         net.minecraft.world.item.Item var21 = Util.INSTANCE.resolveItem(idStrx);
         if (var21 != null) {
            net.minecraft.world.item.Item it = var21;
            int $i$a$_let_GachaPools$detectMegaStones$2 = 0;
            result.add(it);
         }
      }

      return CollectionsKt.toList(result);
   }

   private static final List<Species> rebuild$merge(HashMap<String, HashMap<net.minecraft.resources.ResourceLocation, Species>> byBucket, String... buckets) {
      int $i$f$flatMap = 0;
      String[] set$iv = buckets;
      var destination$iv$iv = new ArrayList();
      int $i$f$flatMapTo = 0;
      int e$iv = 0;

      for (int key$iv = buckets.length; e$iv < key$iv; e$iv++) {
         Collection var22;
         label25: {
            Object element$iv$iv = set$iv[e$iv];
            int $i$a$_flatMap_GachaPools$rebuild$merge$1 = 0;
            HashMap var10000 = (HashMap)byBucket.get(element$iv$iv);
            if (var10000 != null) {
               var22 = var10000.values();
               if (var22 != null) {
                  break label25;
               }
            }

            var22 = CollectionsKt.emptyList();
         }

         Iterable list$iv$iv = var22;
         CollectionsKt.addAll(destination$iv$iv, list$iv$iv);
      }

      var $this$sortedBy$iv = (Iterable & List)destination$iv$iv;
      $i$f$flatMap = 0;
      HashSet set$ivx = new HashSet();
      destination$iv$iv = new ArrayList();

      for (Object e$ivx : $this$sortedBy$iv) {
         Species it = (Species)e$ivx;
         int $i$a$_distinctBy_GachaPools$rebuild$merge$2 = 0;
         Object key$iv = it.getResourceIdentifier();
         if (set$ivx.add(key$iv)) {
            destination$iv$iv.add(e$ivx);
         }
      }

      $this$sortedBy$iv = (Iterable & List)destination$iv$iv;
      $i$f$flatMap = 0;
      return CollectionsKt.sortedWith($this$sortedBy$iv, new GachaPools$rebuild$merge$$inlined$sortedBy$1());
   }
}
