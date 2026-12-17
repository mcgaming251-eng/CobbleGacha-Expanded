package com.cobbleserverutils.animation;

import com.cobbleserverutils.banner.BannerDirectHooks;
import com.cobbleserverutils.banner.PreviewCompatHooks;
import com.cobbleserverutils.client.RewardItems48;
import java.text.Normalizer;
import java.text.Normalizer.Form;
import java.util.ArrayList;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.world.item.ItemStack;

public final class PokemonCardSupport {
   private static final Pattern LV = Pattern.compile("(?i)\\s*\\(\\s*lv\\.?\\s*\\d+\\s*\\)");
   private static final Pattern IVS = Pattern.compile("(?i)\\|?\\s*IVs?\\s*:\\s*([0-9]{1,2})/([0-9]{1,2})/([0-9]{1,2})/([0-9]{1,2})/([0-9]{1,2})/([0-9]{1,2})");
   private static final Pattern ITEM_COUNT = Pattern.compile("(?i)^\\s*(\\d+)x\\s+(.+?)\\s*$");
   private PokemonCardSupport() {
   }

   public static PokemonCardSupport.Parsed parse(String var0) {
      String var1 = var0 == null ? "" : var0.trim();
      int[] var2 = null;
      Matcher var3 = IVS.matcher(var1);
      if (var3.find()) {
         var2 = new int[6];

         for (int var4 = 0; var4 < 6; var4++) {
            var2[var4] = safeInt(var3.group(var4 + 1), -1);
         }

         var1 = var1.substring(0, var3.start()).trim();
      }

      String var11 = var1;
      if (var1.toLowerCase(Locale.ROOT).startsWith("you got ")) {
         var11 = var1.substring(8).trim();
      }

      Matcher var5 = ITEM_COUNT.matcher(var11);
      if (var5.matches()) {
         int var12 = Math.max(1, safeInt(var5.group(1), 1));
         String var13 = var5.group(2).trim();
         Object var14 = resolveItem(var13);
         return new PokemonCardSupport.Parsed(var11, var13, var2, false, null, var14, var12);
      } else {
         String var6 = var11.replace(" SHINY", "").replace(" shiny", "").trim();
         String var7 = LV.matcher(var6).replaceAll("").trim();
         Object var8 = createPokemonStack(var7);
         boolean var9 = var8 != null;
         if (!var9) {
            String var10 = normalizeSpeciesId(var7);
            var8 = createPokemonStack(var10);
            var9 = var8 != null;
         }

         if (var9) {
            return new PokemonCardSupport.Parsed(var11, var7, var2, true, var8, null, 1);
         } else {
            Object var15 = resolveItem(var11);
            return new PokemonCardSupport.Parsed(var11, var11, var2, false, null, var15, 1);
         }
      }
   }

   private static Object createPokemonStack(String name) {
      if (name == null || name.isBlank()) return null;
      String id = normalizeSpeciesId(name);
      for (String one : new java.util.LinkedHashSet<>(java.util.List.of(name.trim(), id, id.replace('_', ' ')))) {
         try {
            Object stack = PreviewCompatHooks.createPokemonStackFromId(one);
            if (stack != null) return stack;
         } catch (RuntimeException | LinkageError unknown) {
            // Cobblemon does not know it under this name.
         }
      }
      return null;
   }

   private static Object resolveItem(String name) {
      if (name == null || name.isBlank()) return RewardItems48.fallback(null, name);
      String id = normalizeItemId(name), alias = itemAlias(id);
      var ids = new ArrayList<String>();
      if (alias != null) ids.add(alias);
      ids.add(name.trim());
      ids.add(id);
      for (String mod : new String[] {"minecraft", "cobblemon", "obc", "cobbleserverutils"}) ids.add(mod + ":" + id);
      for (String one : ids) if (BannerDirectHooks.resolveItemStack(one) instanceof ItemStack stack && !stack.isEmpty()) return RewardItems48.fallback(stack, name);
      return RewardItems48.fallback(null, name);
   }

   private static String itemAlias(String var0) {
      if (var0 == null) {
         return null;
      } else {
         return switch (var0) {
            case "redstone_dust" -> "minecraft:redstone";
            case "nether_quartz" -> "minecraft:quartz";
            case "bottle_o_enchanting", "bottle_of_enchanting", "experience_bottle" -> "minecraft:experience_bottle";
            case "arceus_wish", "arceuss_wish", "wish_of_arceus" -> "cobbleserverutils:desejo_de_arceus";
            case "bottle_cap" -> "obc:bottle_cap";
            default -> null;
         };
      }
   }

   private static String normalizeSpeciesId(String var0) {
      String var1 = Normalizer.normalize(var0 == null ? "" : var0, Form.NFD).replaceAll("\\p{M}+", "");
      var1 = var1.toLowerCase(Locale.ROOT).replace("♀", "_f").replace("♂", "_m");
      var1 = var1.replace("'", "").replace(".", "");
      return var1.replaceAll("[^a-z0-9]+", "_").replaceAll("^_+|_+$", "");
   }

   private static String normalizeItemId(String var0) {
      String var1 = Normalizer.normalize(var0 == null ? "" : var0, Form.NFD).replaceAll("\\p{M}+", "");
      var1 = var1.toLowerCase(Locale.ROOT).replace("'", "").replace(".", "");
      return var1.replaceAll("[^a-z0-9]+", "_").replaceAll("^_+|_+$", "");
   }

   private static int safeInt(String var0, int var1) {
      try {
         return Integer.parseInt(var0);
      } catch (Throwable var3) {
         return var1;
      }
   }

   public record Parsed(String displayName, String speciesName, int[] ivs, boolean pokemon, Object stack, Object itemStack, int itemCount) {
   }
}
