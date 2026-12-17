package com.cobbleserverutils.banner;

import com.cobbleserverutils.ConfigFiles56;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.resources.ResourceLocation;

public final class BannerCustomRewardHooks {
   private static final Path CONFIG = ConfigFiles56.relocate(
      ConfigPathHooks.relocate(ConfigFiles56.relocate(Path.of("config", "cobbleserverutils-banners.properties")))
   );
   private static volatile long configStamp = -1L;
   private static volatile Properties props = new Properties();
   private static volatile Field serverBannerField;
   private static volatile Method givePokemonMethod;

   private BannerCustomRewardHooks() {
   }

   /** The items this server can actually create; entries from missing mods are left out (and logged once). */
   public static List<String> available(Object player, List<String> items) {
      if (!(player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) || items.isEmpty()) return items;
      List<String> usable = new ArrayList<>();
      for (String item : items) {
         try {
            if (!BannerItemStacks.parse(item, serverPlayer.registryAccess()).isEmpty()) usable.add(item);
         } catch (Exception missing) {
            if (MISSING.add(item))
               com.cobbleserverutils.ServerUtils.INSTANCE.getLOGGER().warn("Banner reward '{}' is not available on this server (missing mod?); skipping it", item);
         }
      }
      return usable;
   }

   private static final Set<String> MISSING = java.util.concurrent.ConcurrentHashMap.newKeySet();

   private static String tryGrant$3735Original(Object var0, Object var1, Object var2) {
      BannerTestRuntime.BannerDef var3;
      ArrayList var4;
      ArrayList var5;
      String var6;
      try {
         label167: {
            if (var0 == null || var1 == null || var2 == null) {
               return null;
            }

            reloadPropsIfNeeded();
            int var7 = currentBannerIndex();
            var3 = BannerTestRuntime.byIndex(var7);
            if (var3 == null) {
               return null;
            }

            String var8 = "banner." + var3.id + ".";
            if (!Boolean.parseBoolean(props.getProperty(var8 + "customPools", "false"))) {
               return null;
            }

            String var9 = tierKey(String.valueOf(var2));
            if (var9 == null) {
               return null;
            }

            List var10 = com.cobbleserverutils.mode.GachaProfiles.usesPokemon()
               ? csv(props.getProperty(var8 + "pokemon." + var9, ""))
               : List.of();
            // Items from mods that are not installed are skipped, so the rest of the tier still pays out.
            List var11 = available(var1, com.cobbleserverutils.mode.ModeRules.items(props.getProperty(var8 + "items." + var9, "")));
            Map<String,int[]> var12 = parseAmountMap(props.getProperty(var8 + "itemAmounts." + var9, ""));
            if (var10.isEmpty() && var11.isEmpty()) {
               return null;
            }

            if (var3.fiftyFifty && tierMatchesFifty(var9, var3.fiftyFiftyTier)) {
               // The 50/50 covers every featured reward on the tier: rate-up Pokémon, featured items and featured companions.
               Set rateUps = canonicalSet(var3.rateUpIds);
               List<Choice> featured = new ArrayList<>();
               List<Choice> offRate = new ArrayList<>();
               for (Object entry : var10) {
                  String mon = (String) entry;
                  (rateUps.contains(speciesKey(mon)) ? featured : offRate).add(new Choice(false, mon, 1.0, 1, 1));
               }
               for (Object entry : var11) {
                  String item = (String) entry;
                  int[] amount = var12.getOrDefault(item, new int[]{1, 1});
                  (BannerItemStacks.featured(var1, item) ? featured : offRate).add(new Choice(true, item, 1.0, amount[0], amount[1]));
               }
               if (!featured.isEmpty()) {
                  boolean guaranteed = BannerTestRuntime.isGuaranteedForPlayer(var1, var3);
                  boolean won = guaranteed || offRate.isEmpty() || ThreadLocalRandom.current().nextBoolean();
                  String granted = grantFrom(var0, var1, won ? featured : offRate, var9);
                  if (granted == null && !won) {
                     // Nothing off-rate could be granted, so award a featured reward instead.
                     granted = grantFrom(var0, var1, featured, var9);
                     won = granted != null;
                  }
                  if (granted != null) {
                     var4 = new ArrayList(List.of("featured"));
                     var5 = won ? var4 : new ArrayList();
                     var6 = granted;
                     break label167;
                  }
               }
            }

            ArrayList var21 = new ArrayList();
            Set var22 = canonicalSet(var3.rateUpIds);
            double var24 = Math.max(1.0, var3.rateUpMultiplier);

            for (String var18 : (Iterable<String>)(Iterable<?>)(Iterable<String>)(Iterable<?>)var10) {
               var21.add(new BannerCustomRewardHooks.Choice(false, var18, var22.contains(speciesKey(var18)) ? var24 : 1.0, 1, 1));
            }

            for (String var29 : (Iterable<String>)(Iterable<?>)(Iterable<String>)(Iterable<?>)var11) {
               int[] var19 = var12.getOrDefault(var29, new int[]{1, 1});
               var21.add(new BannerCustomRewardHooks.Choice(true, var29, BannerItemStacks.featured(var1, var29) ? var24 : 1.0, var19[0], var19[1]));
            }

            for (int var28 = 0; var28 < Math.min(6, Math.max(1, var21.size())); var28++) {
               BannerCustomRewardHooks.Choice var30 = weighted(var21);
               if (var30 == null) {
                  return null;
               }

               String var31 = var30.item ? grantItem(var0, var1, var30.id, var30.min, var30.max) : grantPokemon(var0, var1, var30.id, var9);
               if (var31 != null) {
                  return var31;
               }

               var21.remove(var30);
            }

            return null;
         }
      } catch (Throwable var20) {
         System.err.println("[CobbleGacha] Custom banner reward hook failed: " + var20);
         return null;
      }

      BannerTestRuntime.setGuaranteedForPlayer(var1, var3, Boolean.logicalXor(Objects.equals(var5, var4), true));
      return var6;
   }

   private static String grantPokemon(Object var0, Object var1, String var2, String var3) throws Exception {
      PokemonEntrySettingsHooks.prepareGrant(var2);
      Object var4 = findSpecies(var2);
      if (var4 == null) {
         return null;
      } else {
         Method var5 = givePokemonMethod;
         if (var5 == null) {
            for (Method var9 : var0.getClass().getDeclaredMethods()) {
               if (var9.getName().equals("givePokemon") && var9.getParameterCount() == 4) {
                  var9.setAccessible(true);
                  var5 = var9;
                  givePokemonMethod = var9;
                  break;
               }
            }
         }

         if (var5 == null) {
            return null;
         } else {
            int var10 = configInt(var3.equals("legendary") ? "getLegendaryPokemonLevel" : "getGachaPokemonLevel", 50);
            boolean var11 = var3.equals("ultra");
            if (var3.equals("legendary")) {
               double var12 = configDouble("getLegendaryShinyChancePercent", 0.0);
               var11 = ThreadLocalRandom.current().nextDouble(100.0) < var12;
            }

            prepareIvForTier(var3);
            Object var13 = var5.invoke(var0, var1, var4, var11, var10);
            return var13 == null ? null : String.valueOf(var13);
         }
      }
   }

   private static String grantItem(Object logic, Object player, String item, int min, int max) {
      return BannerItemStacks.grant(player, item, min, max);
   }

   private static void prepareIvForTier(String var0) {
      try {
         int var1 = currentBannerIndex();
         BannerTestRuntime.BannerDef var2 = BannerTestRuntime.byIndex(var1);
         if (var2 == null) {
            return;
         }

         String var3 = "banner." + var2.id + ".iv." + var0 + ".";
         String var4 = props.getProperty(var3 + "min");
         String var5 = props.getProperty(var3 + "max");
         if (var4 == null && var5 == null) {
            if (var0.equals("legendary")) {
               LegendaryIvHooks.prepare();
            }

            return;
         }

         int var6 = var0.equals("legendary") ? 3 : 0;
         int var7 = var0.equals("legendary") ? 6 : 0;
         int var8 = clampIv(parseInt(var4, var6));
         int var9 = clampIv(parseInt(var5, var7));
         if (var9 < var8) {
            var9 = var8;
         }

         LegendaryIvHooks.prepareRange(var8, var9);
      } catch (Throwable var10) {
         if (var0.equals("legendary")) {
            LegendaryIvHooks.prepare();
         }
      }
   }

   private static int currentBannerIndex() throws Exception {
      Field var0 = serverBannerField;
      if (var0 == null) {
         var0 = BannerTestRuntime.class.getDeclaredField("SERVER_BANNER");
         var0.setAccessible(true);
         serverBannerField = var0;
      }

      return var0.get(null) instanceof ThreadLocal var2 && var2.get() instanceof Number var1 ? var1.intValue() : 0;
   }

   private static Object findSpecies(String var0) {
      String var1 = PokemonVariantCatalog24.baseId(var0);
      String var2 = speciesKey(var1);

      try {
         if (var1 != null && var1.contains(":")) {
            Class var3 = Class.forName("com.cobblemon.mod.common.api.pokemon.PokemonSpecies");
            Object var4 = var3.getMethod("getByIdentifier", ResourceLocation.class).invoke(null, ResourceLocation.parse(var1.trim().toLowerCase(Locale.ROOT)));
            if (var4 != null) {
               return var4;
            }
         }
      } catch (Throwable var15) {
      }

      try {
         Class var18 = Class.forName("com.cobbleserverutils.GachaPools");
         Object var20 = var18.getField("INSTANCE").get(null);

         for (String var6 : List.of("getRare", "getEpic", "getUltra", "getLegendary")) {
            Object var7 = var18.getMethod(var6).invoke(var20);
            if (var7 instanceof Iterable) {
               for (Object var9 : (Iterable)var7) {
                  if (speciesKey(BannerTestRuntime.fullSpeciesId(var9)).equals(var2)) {
                     return var9;
                  }
               }
            }
         }
      } catch (Throwable var17) {
      }

      for (String var21 : List.of("com.cobblemon.mod.common.api.pokemon.PokemonSpecies", "com.cobblemon.mod.common.pokemon.PokemonSpecies")) {
         try {
            Class var22 = Class.forName(var21);
            Object var23 = null;

            try {
               var23 = var22.getField("INSTANCE").get(null);
            } catch (Throwable var14) {
            }

            for (Method var10 : var22.getMethods()) {
               if (var10.getParameterCount() == 0
                  && (Iterable.class.isAssignableFrom(var10.getReturnType()) || Collection.class.isAssignableFrom(var10.getReturnType()))) {
                  Object var11 = var10.invoke(Modifier.isStatic(var10.getModifiers()) ? null : var23);
                  if (var11 instanceof Iterable) {
                     for (Object var13 : (Iterable)var11) {
                        if (speciesKey(BannerTestRuntime.fullSpeciesId(var13)).equals(var2)) {
                           return var13;
                        }
                     }
                  }
               }
            }
         } catch (Throwable var16) {
         }
      }

      return null;
   }

   private static int configInt(String var0, int var1) {
      try {
         Object var2 = config();
         return var2.getClass().getMethod(var0).invoke(var2) instanceof Number var3 ? var3.intValue() : var1;
      } catch (Throwable var5) {
         return var1;
      }
   }

   private static double configDouble(String var0, double var1) {
      try {
         Object var3 = config();
         return var3.getClass().getMethod(var0).invoke(var3) instanceof Number var4 ? var4.doubleValue() : var1;
      } catch (Throwable var6) {
         return var1;
      }
   }

   private static Object config() throws Exception {
      Class var0 = Class.forName("com.cobbleserverutils.ServerUtils");
      Object var1 = var0.getField("INSTANCE").get(null);
      return var0.getMethod("getConfig").invoke(var1);
   }

   private static synchronized void reloadPropsIfNeeded() {
      try {
         long var0 = Files.exists(CONFIG) ? Files.getLastModifiedTime(CONFIG).toMillis() : -1L;
         if (var0 == configStamp) {
            return;
         }

         Properties var2 = new Properties();
         if (Files.exists(CONFIG)) {
            try (InputStream var3 = Files.newInputStream(CONFIG)) {
               var2.load(new InputStreamReader(var3, StandardCharsets.UTF_8));
            }
         }

         props = var2;
         configStamp = var0;
      } catch (Throwable var8) {
      }
   }

   private static boolean tierMatchesFifty(String var0, String var1) {
      if (var1 == null) {
         return var0.equals("legendary");
      } else {
         String var2 = var1.toLowerCase(Locale.ROOT);

         return switch (var0) {
            case "legendary" -> var2.startsWith("l") || var2.contains("legend");
            case "ultra" -> var2.startsWith("u");
            case "epic" -> var2.startsWith("e");
            case "rare" -> var2.startsWith("r");
            default -> var2.startsWith("c");
         };
      }
   }

   private static String tierKey(String var0) {
      if (var0 == null) {
         return null;
      } else {
         var0 = var0.toUpperCase(Locale.ROOT);
         if (var0.contains("LEND") || var0.contains("LEGEND")) {
            return "legendary";
         } else if (var0.contains("ULTRA")) {
            return "ultra";
         } else if (var0.contains("EPIC") || var0.contains("EPICO")) {
            return "epic";
         } else if (!var0.contains("RAR") && !var0.equals("R")) {
            return !var0.contains("COM") && !var0.contains("COMMON") ? null : "common";
         } else {
            return "rare";
         }
      }
   }

   private static Map<String, int[]> parseAmountMap(String var0) {
      LinkedHashMap var1 = new LinkedHashMap();
      if (var0 != null && !var0.isBlank()) {
         for (String var5 : var0.split(";")) {
            String[] var6 = var5.split("~", 3);
            if (var6.length >= 1) {
               String var7 = var6[0].trim().toLowerCase(Locale.ROOT);
               int var8 = var6.length > 1 ? Math.max(1, parseInt(var6[1], 1)) : 1;
               int var9 = var6.length > 2 ? Math.max(var8, parseInt(var6[2], var8)) : var8;
               if (!var7.isBlank()) {
                  var1.put(var7, new int[]{var8, var9});
               }
            }
         }
      }

      return var1;
   }

   private static int parseInt(String var0, int var1) {
      try {
         return Integer.parseInt(var0);
      } catch (Throwable var3) {
         return var1;
      }
   }

   private static int clampIv(int var0) {
      return Math.max(0, Math.min(6, var0));
   }

   private static List<String> csv(String var0) {
      ArrayList var1 = new ArrayList();
      LinkedHashSet var2 = new LinkedHashSet();
      if (var0 != null) {
         for (String var6 : var0.split(",")) {
            String var7 = var6.trim().toLowerCase(Locale.ROOT);
            if (!var7.isBlank() && var2.add(var7)) {
               var1.add(var7);
            }
         }
      }

      return var1;
   }

   private static Set<String> canonicalSet(Collection<String> var0) {
      LinkedHashSet var1 = new LinkedHashSet();
      if (var0 != null) {
         for (String var3 : var0) {
            if (var3 != null && !var3.isBlank()) {
               var1.add(speciesKey(var3));
            }
         }
      }

      return var1;
   }

   private static String speciesKey(String var0) {
      if (var0 == null) {
         return "";
      } else {
         String var1 = var0.trim().toLowerCase(Locale.ROOT);
         int var2 = var1.indexOf(58);
         return var2 >= 0 ? var1.substring(var2 + 1) : var1;
      }
   }

   /** Grants one reward from the list, trying others when a grant fails. */
   private static String grantFrom(Object logic, Object player, List<Choice> choices, String tier) throws Exception {
      List<Choice> remaining = new ArrayList<>(choices);
      for (int attempt = 0; attempt < 6 && !remaining.isEmpty(); attempt++) {
         Choice choice = weighted(remaining);
         if (choice == null) return null;
         String granted = choice.item() ? grantItem(logic, player, choice.id(), choice.min(), choice.max()) : grantPokemon(logic, player, choice.id(), tier);
         if (granted != null) return granted;
         remaining.remove(choice);
      }
      return null;
   }

   private static BannerCustomRewardHooks.Choice weighted(List<BannerCustomRewardHooks.Choice> var0) {
      double var1 = 0.0;

      for (BannerCustomRewardHooks.Choice var4 : var0) {
         var1 += Math.max(0.01, var4.weight);
      }

      if (var1 <= 0.0) {
         return null;
      } else {
         double var7 = ThreadLocalRandom.current().nextDouble(var1);

         for (BannerCustomRewardHooks.Choice var6 : var0) {
            var7 -= Math.max(0.01, var6.weight);
            if (var7 < 0.0) {
               return var6;
            }
         }

         return var0.isEmpty() ? null : (BannerCustomRewardHooks.Choice)var0.get(var0.size() - 1);
      }
   }

   public static String tryGrant(Object var0, Object var1, Object var2) {
      return CustomPoolFallbackHooks.finish(tryGrant$3735Original(var0, var1, var2), var2);
   }

   private record Choice(boolean item, String id, double weight, int min, int max) {
   }
}
