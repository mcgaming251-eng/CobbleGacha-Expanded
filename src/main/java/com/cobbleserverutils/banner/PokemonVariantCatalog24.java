package com.cobbleserverutils.banner;

import com.cobblemon.mod.common.api.pokemon.PokemonSpecies;
import com.cobblemon.mod.common.pokemon.FormData;
import com.cobblemon.mod.common.pokemon.Species;
import com.cobbleserverutils.ConfigFiles56;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.BufferedReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import com.cobbleserverutils.platform.loader.PlatformLoader;
import com.cobbleserverutils.platform.loader.ModContainer;
import net.minecraft.resources.ResourceLocation;

public final class PokemonVariantCatalog24 {
   private static volatile List<PokemonVariantCatalog24.Entry> CACHE;
   private static volatile Map<String, PokemonVariantCatalog24.Entry> BY_ID;

   private PokemonVariantCatalog24() {
   }

   public static synchronized void invalidate() {
      CACHE = null;
      BY_ID = null;
   }

   public static List<PokemonVariantCatalog24.Entry> entries() {
      List var0 = CACHE;
      if (var0 != null) {
         return var0;
      } else {
         synchronized (PokemonVariantCatalog24.class) {
            if (CACHE == null) {
               build();
            }

            return CACHE;
         }
      }
   }

   public static PokemonVariantCatalog24.Entry entry(String var0) {
      if (var0 == null) {
         return null;
      } else {
         entries();
         return BY_ID.get(var0.trim().toLowerCase(Locale.ROOT));
      }
   }

   public static boolean isVariant(String var0) {
      return var0 != null && var0.indexOf(64) > 0;
   }

   public static String baseId(String var0) {
      if (var0 == null) {
         return "";
      } else {
         String var1 = var0.trim().toLowerCase(Locale.ROOT);
         int var2 = var1.indexOf(64);
         return var2 > 0 ? var1.substring(0, var2) : var1;
      }
   }

   public static String form(String var0) {
      if (var0 == null) {
         return "";
      } else {
         String var1 = var0.trim().toLowerCase(Locale.ROOT);
         int var2 = var1.indexOf(64);
         return var2 > 0 && var2 + 1 < var1.length() ? var1.substring(var2 + 1) : "";
      }
   }

   public static String source(String var0) {
      PokemonVariantCatalog24.Entry var1 = entry(var0);
      if (var1 != null) {
         return var1.source();
      } else {
         String var2 = baseId(var0);
         int var3 = var2.indexOf(58);
         return var3 > 0 ? var2.substring(0, var3) : "cobblemon";
      }
   }

   public static String display(String var0) {
      PokemonVariantCatalog24.Entry var1 = entry(var0);
      if (var1 != null) {
         return var1.display();
      } else {
         String var2 = form(var0);
         return pretty(var2.isBlank() ? path(baseId(var0)) : var2);
      }
   }

   public static FormData findForm(String var0, String var1) {
      if (var1 != null && !var1.isBlank()) {
         Species var2 = findSpecies(var0);
         if (var2 == null) {
            return null;
         } else {
            String var3 = key(var1);

            for (FormData var5 : var2.getForms()) {
               if (var5 != null && key(var5.getName()).equals(var3)) {
                  return var5;
               }
            }

            return null;
         }
      } else {
         return null;
      }
   }

   public static Set<String> aspectsFor(String var0, String var1) {
      FormData var2 = findForm(var0, var1);
      return (Set<String>)(var2 != null && var2.getAspects() != null ? new LinkedHashSet<>(var2.getAspects()) : Set.of());
   }

   public static Species findSpecies(String var0) {
      String var1 = baseId(var0);

      try {
         ResourceLocation var2 = ResourceLocation.parse(var1.contains(":") ? var1 : "cobblemon:" + var1);
         return var2 == null ? null : PokemonSpecies.getByIdentifier(var2);
      } catch (Throwable var3) {
         return null;
      }
   }

   private static void build() {
      Map var0 = scanFormProviders();
      LinkedHashMap var1 = new LinkedHashMap();

      try {
         for (Species var3 : PokemonSpecies.getSpecies()) {
            if (var3 != null && var3.getResourceIdentifier() != null) {
               String var4 = var3.getResourceIdentifier().toString().toLowerCase(Locale.ROOT);
               String var5 = namespace(var4);
               var1.putIfAbsent(var4, new PokemonVariantCatalog24.Entry(var4, var4, "", var5, pretty(path(var4))));
               FormData var6 = var3.getStandardForm();

               for (FormData var8 : var3.getForms()) {
                  if (var8 != null && var8 != var6) {
                     String var9 = var8.getName();
                     String var10 = variantToken(var9);
                     if (!var10.isBlank() && !var10.equals("normal") && !var10.equals("standard") && !var10.equals("default")) {
                        String var11 = var4 + "@" + var10;
                        String var12 = (String)var0.getOrDefault(var11, var5);
                        String var13 = pretty(var9 == null ? var10 : var9) + "  •  " + pretty(path(var4));
                        var1.putIfAbsent(var11, new PokemonVariantCatalog24.Entry(var11, var4, var10, var12, var13));
                     }
                  }
               }
            }
         }
      } catch (Throwable var14) {
         System.err.println("[CobbleGacha] Variant catalogue live registry scan failed: " + var14);
      }

      ArrayList<PokemonVariantCatalog24.Entry> var15 = new ArrayList<>(var1.values());
      var15.sort(
         Comparator.comparing(PokemonVariantCatalog24.Entry::source, String.CASE_INSENSITIVE_ORDER)
            .thenComparing(PokemonVariantCatalog24.Entry::display, String.CASE_INSENSITIVE_ORDER)
      );
      LinkedHashMap var16 = new LinkedHashMap();

      for (PokemonVariantCatalog24.Entry var19 : (Iterable<PokemonVariantCatalog24.Entry>)(Iterable<?>)(Iterable<PokemonVariantCatalog24.Entry>)(Iterable<?>)var15) {
         var16.put(var19.id(), var19);
      }

      CACHE = List.copyOf(var15);
      BY_ID = Map.copyOf(var16);
      long var18 = var15.stream().filter(var0x -> !var0x.form().isBlank()).count();
      LinkedHashMap<String,Integer> var20 = new LinkedHashMap<>();

      for (PokemonVariantCatalog24.Entry var22 : (Iterable<PokemonVariantCatalog24.Entry>)(Iterable<?>)(Iterable<PokemonVariantCatalog24.Entry>)(Iterable<?>)var15) {
         var20.merge(var22.source(), 1, Integer::sum);
      }

      System.out.println("[CobbleGacha] Pokemon variant catalogue: entries=" + var15.size() + " variants=" + var18 + " sources=" + var20);
   }

   private static Map<String, String> scanFormProviders() {
      LinkedHashMap var0 = new LinkedHashMap();

      try {
         for (ModContainer var2 : PlatformLoader.getInstance().getAllMods()) {
            String var3 = var2.getMetadata().getId().toLowerCase(Locale.ROOT);

            for (Path var5 : var2.getRootPaths()) {
               Path var6 = ConfigFiles56.relocate(var5.resolve("data/cobblemon/species_additions"));
               if (Files.isDirectory(var6)) {
                  try (Stream<Path> var7 = Files.walk(var6)) {
                     for (Path var9 : (Iterable<Path>)(Iterable<?>)(Iterable<Path>)(Iterable<?>)(Iterable<Path>)(Iterable<?>)(Iterable<Path>)(Iterable<?>)var7.filter(var0x -> Files.isRegularFile(var0x) && var0x.toString().endsWith(".json")).toList()) {
                        try (BufferedReader var10 = Files.newBufferedReader(var9, StandardCharsets.UTF_8)) {
                           JsonElement var11 = JsonParser.parseReader(var10);
                           if (var11.isJsonObject()) {
                              JsonObject var12 = var11.getAsJsonObject();
                              if (var12.has("target") && var12.has("forms") && var12.get("forms").isJsonArray()) {
                                 String var13 = canonicalBase(var12.get("target").getAsString());

                                 for (JsonElement var16 : var12.getAsJsonArray("forms")) {
                                    if (var16.isJsonObject()) {
                                       JsonObject var17 = var16.getAsJsonObject();
                                       if (var17.has("name")) {
                                          String var18 = variantToken(var17.get("name").getAsString());
                                          if (!var13.isBlank() && !var18.isBlank()) {
                                             String var19 = var13 + "@" + var18;
                                             String var20 = (String)var0.get(var19);
                                             if (var20 == null || var20.equals("cobblemon") && !var3.equals("cobblemon")) {
                                                var0.put(var19, var3);
                                             }
                                          }
                                       }
                                    }
                                 }
                              }
                           }
                        } catch (Throwable var24) {
                        }
                     }
                  }
               }
            }
         }
      } catch (Throwable var26) {
         System.err.println("[CobbleGacha] Variant provider scan failed: " + var26);
      }

      return var0;
   }

   private static String canonicalBase(String var0) {
      if (var0 == null) {
         return "";
      } else {
         String var1 = var0.trim().toLowerCase(Locale.ROOT);
         return var1.contains(":") ? var1 : "cobblemon:" + var1;
      }
   }

   private static String variantToken(String var0) {
      return var0 == null ? "" : var0.trim().toLowerCase(Locale.ROOT).replace(' ', '_');
   }

   private static String key(String var0) {
      if (var0 == null) {
         return "";
      } else {
         String var1 = var0.trim().toLowerCase(Locale.ROOT);
         int var2 = var1.indexOf(58);
         if (var2 >= 0) {
            var1 = var1.substring(var2 + 1);
         }

         return var1.replace("-", "").replace("_", "").replace(" ", "");
      }
   }

   private static String namespace(String var0) {
      int var1 = var0.indexOf(58);
      return var1 > 0 ? var0.substring(0, var1) : "cobblemon";
   }

   private static String path(String var0) {
      int var1 = var0.indexOf(58);
      return var1 >= 0 ? var0.substring(var1 + 1) : var0;
   }

   private static String pretty(String var0) {
      if (var0 == null) {
         return "";
      } else {
         String var1 = var0.replace('_', ' ').replace('-', ' ').trim();
         StringBuilder var2 = new StringBuilder();
         boolean var3 = true;

         for (char var7 : var1.toCharArray()) {
            if (var7 == ' ') {
               var2.append(var7);
               var3 = true;
            } else {
               var2.append(var3 ? Character.toUpperCase(var7) : var7);
               var3 = false;
            }
         }

         return var2.toString();
      }
   }

   public record Entry(String id, String baseId, String form, String source, String display) {
   }
}
