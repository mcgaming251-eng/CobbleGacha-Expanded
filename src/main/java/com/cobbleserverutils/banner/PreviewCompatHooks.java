package com.cobbleserverutils.banner;

import com.cobbleserverutils.compat.PokemonPreviewCompat;
import java.lang.reflect.Method;
import java.util.Locale;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;

public final class PreviewCompatHooks {
   private static volatile boolean loggedFailure;
   private static volatile boolean loggedSuccess;

   private PreviewCompatHooks() {
   }

   public static Object createPokemonStackFromId(String var0) {
      String var1 = PokemonVariantCatalog24.form(var0);
      return createPokemonStack(PokemonVariantCatalog24.baseId(var0), var1);
   }

   public static Object createPokemonStack(String var0, String var1) {
      String var2 = "species lookup";

      try {
         String var3 = pathOnly(var0);
         if (var3 != null && !var3.isEmpty()) {
            Class var15 = Class.forName("com.cobblemon.mod.common.api.pokemon.PokemonSpecies");
            Object var5 = null;

            try {
               ResourceLocation var6 = ResourceLocation.parse(var0 != null && var0.contains(":") ? var0.toLowerCase(Locale.ROOT) : "cobblemon:" + var3);
               if (var6 != null) {
                  var5 = var15.getMethod("getByIdentifier", ResourceLocation.class).invoke(null, var6);
               }
            } catch (Throwable var13) {
            }

            if (var5 == null) {
               var5 = var15.getMethod("getByName", String.class).invoke(null, var3);
            }

            if (var5 == null) {
               return null;
            } else {
               String var16 = formAspect(var1);
               Set var7 = PokemonVariantCatalog24.aspectsFor(var0, var1);
               Set var8 = !var7.isEmpty() ? var7 : (var16.isEmpty() ? Set.of() : Set.of(var16));
               var2 = "species item";
               Class var9 = Class.forName("com.cobblemon.mod.common.item.PokemonItem");
               Method var10 = var9.getMethod("from", var5.getClass(), String[].class);
               Object var11 = var10.invoke(null, var5, var8.toArray(var0x -> new String[var0x]));
               if (var11 == null) {
                  return null;
               } else {
                  var2 = "renderable data";
                  Object var12 = PokemonPreviewCompat.createRenderable(var5, var8);
                  PokemonPreviewCompat.register(var11, var12);
                  if (!loggedSuccess) {
                     loggedSuccess = true;
                     System.out.println("[CobbleGacha] Pokemon preview 3.7.47: species/aspect data only; no gameplay initialization.");
                  }

                  return var11;
               }
            }
         } else {
            return null;
         }
      } catch (Throwable var14) {
         Throwable var4 = var14;
         if (!loggedFailure) {
            loggedFailure = true;

            while (var4.getCause() != null && var4.getCause() != var4) {
               var4 = var4.getCause();
            }

            System.err.println("[CobbleGacha] Pokemon preview creation failed at " + var2 + ": " + var4);
            var4.printStackTrace();
         }

         return null;
      }
   }

   private static String formAspect(String var0) {
      if (var0 == null) {
         return "";
      } else {
         String var1 = var0.trim().toLowerCase(Locale.ROOT);

         return switch (var1) {
            case "", "normal", "standard", "default", "none" -> "";
            case "alola", "alolan" -> "alolan";
            case "galar", "galarian" -> "galarian";
            case "hisui", "hisuian" -> "hisuian";
            case "paldea", "paldean" -> "paldean";
            default -> var1;
         };
      }
   }

   private static String pathOnly(String var0) {
      if (var0 == null) {
         return null;
      } else {
         String var1 = var0.trim().toLowerCase(Locale.ROOT);
         int var2 = var1.indexOf(58);
         if (var2 >= 0 && var2 + 1 < var1.length()) {
            var1 = var1.substring(var2 + 1);
         }

         return var1.replace("-", "").replace("_", "").replace(".", "").replace("'", "").replace("’", "").replace(" ", "").trim();
      }
   }
}
