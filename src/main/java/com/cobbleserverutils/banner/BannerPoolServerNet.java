package com.cobbleserverutils.banner;

import com.cobbleserverutils.ConfigFiles56;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.atomic.AtomicInteger;
import com.cobbleserverutils.platform.networking.v1.PayloadTypeRegistry;
import com.cobbleserverutils.platform.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;

public final class BannerPoolServerNet {
   private static final int MAX_CHUNK_CHARS = 12000;
   private static final AtomicInteger BATCH_COUNTER = new AtomicInteger();
   private static final Path BANNER_CONFIG = ConfigFiles56.relocate(
      ConfigPathHooks.relocate(ConfigFiles56.relocate(Path.of("config", "cobbleserverutils-banners.properties")))
   );

   private BannerPoolServerNet() {
   }

   public static void registerType() {
      PayloadTypeRegistry.playS2C().register(BannerPoolS2C.TYPE, BannerPoolS2C.CODEC);
   }

   public static void send(net.minecraft.server.level.ServerPlayer var0) {
      try {
         String var1 = buildData(var0);
         List var2 = chunk(var1, 12000);
         int var3 = BATCH_COUNTER.updateAndGet(var0x -> var0x == Integer.MAX_VALUE ? 1 : var0x + 1);
         System.out.println("[CobbleBanner] Dynamic sync chars=" + var1.length() + " chunks=" + var2.size() + " batch=" + var3);

         for (int var4 = 0; var4 < var2.size(); var4++) {
            ServerPlayNetworking.send(var0, new BannerPoolS2C("@CBCHUNK|" + var3 + "|" + var4 + "|" + var2.size() + "\n" + (String)var2.get(var4)));
         }
      } catch (Throwable var5) {
         System.err.println("[CobbleBanner] Failed to sync dynamic banners: " + var5);
         var5.printStackTrace();
      }
   }

   private static List<String> chunk(String var0, int var1) {
      if (var0 == null) {
         var0 = "";
      }

      if (var0.length() <= var1) {
         return List.of(var0);
      } else {
         ArrayList var2 = new ArrayList();
         int var3 = 0;

         while (var3 < var0.length()) {
            int var4 = Math.min(var0.length(), var3 + var1);
            if (var4 < var0.length()) {
               int var5 = var0.lastIndexOf(10, var4 - 1);
               if (var5 > var3 + 256) {
                  var4 = var5 + 1;
               }
            }

            var2.add(var0.substring(var3, var4));
            var3 = var4;
         }

         if (var2.isEmpty()) {
            var2.add("");
         }

         return var2;
      }
   }

   private static String buildData(Object var0) {
      String var10000;
      try {
         boolean pokemon = com.cobbleserverutils.mode.GachaProfiles.usesPokemon();
         Class var1 = pokemon ? Class.forName("com.cobbleserverutils.GachaPools") : null;
         Object var2 = pokemon ? var1.getField("INSTANCE").get(null) : null;
         Class var3 = Class.forName("com.cobbleserverutils.ServerUtils");
         Object var4 = var3.getField("INSTANCE").get(null);
         Object var5 = var3.getMethod("getConfig").invoke(var4);
         List var6 = pokemon ? list(var1.getMethod("getRare").invoke(var2)) : List.of();
         List var7 = pokemon ? list(var1.getMethod("getEpic").invoke(var2)) : List.of();
         List var8 = pokemon ? list(var1.getMethod("getUltra").invoke(var2)) : List.of();
         List var9 = pokemon ? list(var1.getMethod("getLegendary").invoke(var2)) : List.of();
         List var10 = pokemon ? list(var1.getMethod("getMegaStones").invoke(var2)) : List.of();
         double var11 = dget(var5, "getChanceRarePercent");
         double var13 = dget(var5, "getChanceEpicPercent");
         double var15 = 1.8;
         double var17 = 0.9;
         double var19 = !var6.isEmpty() ? 100.0 : 0.0;
         double var21 = !var10.isEmpty() ? clamp(dget(var5, "getEpicMegaStoneChancePercent")) : 0.0;
         List var23 = list(var5.getClass().getMethod("getEpicMaterials").invoke(var5));
         double var24 = !var23.isEmpty() ? clamp(dget(var5, "getEpicMaterialChancePercent")) : 0.0;
         double var26 = Math.max(0.0, 100.0 - var21 - var24);
         StringBuilder var28 = new StringBuilder(65536);
         Properties var29 = loadBannerProperties();

         for (BannerTestRuntime.BannerDef var31 : BannerTestRuntime.visibleBanners()) {
            if (!com.cobbleserverutils.mode.GachaProfiles.usesBanner(var29, var31.id)) continue;
            boolean var32 = BannerTestRuntime.isGuaranteedForPlayer(var0, var31);
            var28.append("B|")
               .append(var31.index)
               .append('|')
               .append(var31.id)
               .append('|')
               .append(var31.name)
               .append('|')
               .append(var31.texture)
               .append('|')
               .append(var31.permanent ? 1 : 0)
               .append('|')
               .append(BannerTestRuntime.remainingMs(var31))
               .append('|')
               .append(String.format(Locale.ROOT, "%08X", var31.accent))
               .append('|')
               .append(var31.fiftyFifty ? 1 : 0)
               .append('|')
               .append(var32 ? 1 : 0)
               .append('|')
               .append(String.format(Locale.ROOT, "%.3f", var31.rateUpMultiplier))
               .append('\n');
            String var33 = "banner." + var31.id + ".";
            boolean var34 = Boolean.parseBoolean(var29.getProperty(var33 + "customPools", "false"));
            if (var34) {
               double var35 = Math.max(0.0, 100.0 - var11 - var13 - var15 - var17);
               appendCustomTier(var28, var31, 'C', "common", var35, var29, var0, var32);
               appendCustomTier(var28, var31, 'R', "rare", var11, var29, var0, var32);
               appendCustomTier(var28, var31, 'E', "epic", var13, var29, var0, var32);
               appendCustomTier(var28, var31, 'U', "ultra", var15, var29, var0, var32);
               appendCustomTier(var28, var31, 'L', "legendary", var17, var29, var0, var32);
            } else {
               appendTier(var28, var31, 'R', BannerHighTiers52.viewer(var6, var31.index), var11 * var19 / 100.0, var11, var0);
               appendTier(var28, var31, 'E', BannerHighTiers52.viewer(var7, var31.index), var13 * var26 / 100.0, var13, var0);
               appendTier(var28, var31, 'U', BannerHighTiers52.viewer(var8, var31.index), var15, var15, var0);
               appendTier(var28, var31, 'L', BannerHighTiers52.viewer(var9, var31.index), var17, var17, var0);
            }
         }

         for (BannerTestRuntime.UpcomingDef var39 : BannerTestRuntime.upcomingBanners()) {
            BannerTestRuntime.BannerDef var40 = var39.banner;
            if (!com.cobbleserverutils.mode.GachaProfiles.usesBanner(var29, var40.id)) continue;
            var28.append("U|")
               .append(var40.index)
               .append('|')
               .append(var40.id)
               .append('|')
               .append(var40.name)
               .append('|')
               .append(var40.texture)
               .append('|')
               .append(var39.startsInMs)
               .append('|')
               .append(var39.durationMs)
               .append('|')
               .append(String.format(Locale.ROOT, "%08X", var40.accent))
               .append('|')
               .append(var39.waitingForSlot ? 1 : 0)
               .append('|')
               .append(rateUpsCsv(var40))
               .append('\n');
            // Pool preview for the Upcoming tab, keyed by -1-index so it never mixes with a live banner's pool.
            try {
               StringBuilder pool = new StringBuilder();
               boolean guaranteed = BannerTestRuntime.isGuaranteedForPlayer(var0, var40);
               if (Boolean.parseBoolean(var29.getProperty("banner." + var40.id + ".customPools", "false"))) {
                  double common = Math.max(0.0, 100.0 - var11 - var13 - var15 - var17);
                  appendCustomTier(pool, var40, 'C', "common", common, var29, var0, guaranteed);
                  appendCustomTier(pool, var40, 'R', "rare", var11, var29, var0, guaranteed);
                  appendCustomTier(pool, var40, 'E', "epic", var13, var29, var0, guaranteed);
                  appendCustomTier(pool, var40, 'U', "ultra", var15, var29, var0, guaranteed);
                  appendCustomTier(pool, var40, 'L', "legendary", var17, var29, var0, guaranteed);
               } else {
                  appendTier(pool, var40, 'R', BannerHighTiers52.viewer(var6, var40.index), var11 * var19 / 100.0, var11, var0);
                  appendTier(pool, var40, 'E', BannerHighTiers52.viewer(var7, var40.index), var13 * var26 / 100.0, var13, var0);
                  appendTier(pool, var40, 'U', BannerHighTiers52.viewer(var8, var40.index), var15, var15, var0);
                  appendTier(pool, var40, 'L', BannerHighTiers52.viewer(var9, var40.index), var17, var17, var0);
               }
               String key = Integer.toString(-1 - var40.index);
               for (String line : pool.toString().split("\n")) {
                  String[] parts = line.split("\\|", 3);
                  if (parts.length == 3) var28.append(parts[0]).append('|').append(key).append('|').append(parts[2]).append('\n');
               }
            } catch (Throwable poolFailure) {
               System.err.println("[CobbleBanner] Upcoming pool preview skipped for " + var40.id + ": " + poolFailure);
            }
         }

         var10000 = var28.toString();
      } catch (Throwable var37) {
         System.err.println("[CobbleBanner] Failed to build dynamic banner sync: " + var37);
         var37.printStackTrace();
         return RewardPoolSync35.append("");
      }

      return RewardPoolSync35.append(var10000);
   }

   private static Properties loadBannerProperties() {
      Properties var0 = new Properties();

      try {
         if (Files.exists(BANNER_CONFIG)) {
            try (InputStream var1 = Files.newInputStream(BANNER_CONFIG)) {
               var0.load(var1);
            }
         }
      } catch (Throwable var6) {
         System.err.println("[CobbleBanner] Could not read custom banner pools for viewer sync: " + var6);
      }

      return var0;
   }

   private static void appendCustomTier(
      StringBuilder var0, BannerTestRuntime.BannerDef var1, char var2, String var3, double var4, Properties var6, Object var7, boolean var8
   ) {
      if (!(var4 <= 0.0)) {
         String var9 = "banner." + var1.id + ".";
         List var10 = com.cobbleserverutils.mode.GachaProfiles.usesPokemon()
            ? csv(var6.getProperty(var9 + "pokemon." + var3, ""))
            : List.of();
         List var11 = com.cobbleserverutils.mode.ModeRules.items(var6.getProperty(var9 + "items." + var3, ""));
         Map var12 = parseAmountMap(var6.getProperty(var9 + "itemAmounts." + var3, ""));
         if (!var10.isEmpty() || !var11.isEmpty()) {
            ArrayList var13 = new ArrayList();
            ArrayList var14 = new ArrayList();

            for (String var16 : (Iterable<String>)(Iterable<?>)(Iterable<String>)(Iterable<?>)var10) {
               if (BannerTestRuntime.isRateUp(var1, var16)) {
                  var13.add(var16);
               } else {
                  var14.add(var16);
               }
            }

            double var24 = Math.max(1.0, var1.rateUpMultiplier);
            var featuredItems = new java.util.HashSet<String>();
            for (Object item : var11) if (BannerItemStacks.featured(var7, (String) item)) featuredItems.add((String) item);
            // The 50/50 splits the tier between all featured rewards (Pokémon and items) and everything else.
            boolean var23 = var1.fiftyFifty && tierMatchesFifty(var3, var1.fiftyFiftyTier) && (!var13.isEmpty() || !featuredItems.isEmpty());
            if (var23) {
               int featuredCount = var13.size() + featuredItems.size();
               int offCount = var14.size() + var11.size() - featuredItems.size();
               double featuredChance = var8 || offCount == 0 ? var4 : var4 * 0.5;
               double offChance = var4 - featuredChance;
               for (String var33 : (Iterable<String>)(Iterable<?>)var13) {
                  appendCustomPokemon(var0, var1, var2, var33, featuredChance / featuredCount, var4, true, var8 ? "GUARANTEED RATE UP" : "RATE UP 50/50");
               }
               for (String var34 : (Iterable<String>)(Iterable<?>)var14) {
                  appendCustomPokemon(var0, var1, var2, var34, offCount == 0 ? 0 : offChance / offCount, var4, false, "OFF-RATE 50/50");
               }
               for (Object entry : var11) {
                  String item = (String) entry;
                  int[] amount = (int[]) var12.getOrDefault(item, new int[]{1, 1});
                  double chance = featuredItems.contains(item) ? featuredChance / featuredCount : (offCount == 0 ? 0 : offChance / offCount);
                  appendCustomItem(var0, var1, var2, item, amount[0], amount[1], chance, var4);
               }
            } else {
               double var18 = var11.size() + var14.size() + var13.size() * var24 + featuredItems.size() * (var24 - 1.0);
               if (!(var18 <= 0.0)) {
                  for (String var21 : (Iterable<String>)(Iterable<?>)(Iterable<String>)(Iterable<?>)var13) {
                     appendCustomPokemon(var0, var1, var2, var21, var4 * var24 / var18, var4, true, "RATE UP X" + String.format(Locale.ROOT, "%.1f", var24));
                  }

                  for (String var31 : (Iterable<String>)(Iterable<?>)(Iterable<String>)(Iterable<?>)var14) {
                     appendCustomPokemon(var0, var1, var2, var31, var4 / var18, var4, false, "");
                  }

                  for (String var32 : (Iterable<String>)(Iterable<?>)(Iterable<String>)(Iterable<?>)var11) {
                     int[] var22 = (int[])var12.getOrDefault(var32, new int[]{1, 1});
                     double weight = featuredItems.contains(var32) ? var24 : 1.0;
                     appendCustomItem(var0, var1, var2, var32, var22[0], var22[1], var4 * weight / var18, var4);
                  }
               }
            }
         }
      }
   }

   private static void appendCustomPokemon(
      StringBuilder var0, BannerTestRuntime.BannerDef var1, char var2, String var3, double var4, double var6, boolean var8, String var9
   ) {
      String var10 = var3 == null ? "" : var3.trim().toLowerCase(Locale.ROOT);
      if (!var10.isBlank()) {
         var0.append("P|")
            .append(var1.index)
            .append('|')
            .append(var2)
            .append('|')
            .append(String.format(Locale.ROOT, "%.10f", Math.max(0.0, var4)))
            .append('|')
            .append(var10)
            .append('|')
            .append(var8 ? 1 : 0)
            .append('|')
            .append(var9 == null ? "" : var9.replace('|', ' '))
            .append('|')
            .append(String.format(Locale.ROOT, "%.10f", Math.max(0.0, var6)))
            .append('\n');
      }
   }

   private static void appendCustomItem(
      StringBuilder var0, BannerTestRuntime.BannerDef var1, char var2, String var3, int var4, int var5, double var6, double var8
   ) {
      String var10 = var3 == null ? "" : var3.trim().toLowerCase(Locale.ROOT);
      if (!var10.isBlank()) {
         var4 = Math.max(1, var4);
         var5 = Math.max(var4, var5);
         var0.append("I|")
            .append(var1.index)
            .append('|')
            .append(var2)
            .append('|')
            .append(String.format(Locale.ROOT, "%.10f", Math.max(0.0, var6)))
            .append('|')
            .append(var10)
            .append('|')
            .append(var4)
            .append('|')
            .append(var5)
            .append('|')
            .append(String.format(Locale.ROOT, "%.10f", Math.max(0.0, var8)))
            .append('\n');
      }
   }

   private static List<String> csv(String var0) {
      ArrayList var1 = new ArrayList();
      if (var0 != null && !var0.isBlank()) {
         for (String var5 : var0.split(",")) {
            String var6 = var5.trim().toLowerCase(Locale.ROOT);
            if (!var6.isBlank() && !var1.contains(var6)) {
               var1.add(var6);
            }
         }

         return var1;
      } else {
         return var1;
      }
   }

   private static Map<String, int[]> parseAmountMap(String var0) {
      LinkedHashMap var1 = new LinkedHashMap();
      if (var0 != null && !var0.isBlank()) {
         for (String var5 : var0.split(";")) {
            String[] var6 = var5.split("~", 3);
            if (var6.length != 0) {
               String var7 = var6[0].trim().toLowerCase(Locale.ROOT);
               if (!var7.isBlank()) {
                  int var8 = var6.length > 1 ? parsePositive(var6[1], 1) : 1;
                  int var9 = var6.length > 2 ? parsePositive(var6[2], var8) : var8;
                  var1.put(var7, new int[]{var8, Math.max(var8, var9)});
               }
            }
         }

         return var1;
      } else {
         return var1;
      }
   }

   private static int parsePositive(String var0, int var1) {
      try {
         return Math.max(1, Integer.parseInt(var0.trim()));
      } catch (Throwable var3) {
         return Math.max(1, var1);
      }
   }

   private static boolean tierMatchesFifty(String var0, String var1) {
      if (var1 == null) {
         return "legendary".equals(var0);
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

   private static void appendTier(StringBuilder var0, BannerTestRuntime.BannerDef var1, char var2, List<?> var3, double var4, double var6, Object var8) {
      if (var3 != null && !var3.isEmpty() && !(var4 <= 0.0)) {
         ArrayList var9 = new ArrayList();
         ArrayList var10 = new ArrayList();

         for (Object var12 : var3) {
            String var13 = BannerTestRuntime.fullSpeciesId(var12);
            if (var13 != null) {
               (BannerTestRuntime.isRateUp(var1, var13) ? var9 : var10).add(var12);
            }
         }

         boolean var19 = String.valueOf(var2).equalsIgnoreCase(var1.fiftyFiftyTier) && var1.fiftyFifty && !var9.isEmpty();
         boolean var20 = var19 && BannerTestRuntime.isGuaranteedForPlayer(var8, var1);
         if (var19) {
            double var21 = !var20 && !var10.isEmpty() ? var4 * 0.5 : var4;
            double var15 = !var20 && !var10.isEmpty() ? var4 * 0.5 : 0.0;

            for (Object var18 : var9) {
               appendPokemon(var0, var1, var2, var18, var21 / var9.size(), var6, true, var20 ? "GUARANTEED RATE UP" : "RATE UP 50/50");
            }

            for (Object var27 : var10) {
               appendPokemon(var0, var1, var2, var27, var15 / var10.size(), var6, false, "OFF-RATE 50/50");
            }
         } else {
            double var22 = var10.size() + var9.size() * Math.max(1.0, var1.rateUpMultiplier);
            if (!(var22 <= 0.0)) {
               for (Object var16 : var9) {
                  appendPokemon(
                     var0,
                     var1,
                     var2,
                     var16,
                     var4 * Math.max(1.0, var1.rateUpMultiplier) / var22,
                     var6,
                     true,
                     "RATE UP X" + String.format(Locale.ROOT, "%.1f", var1.rateUpMultiplier)
                  );
               }

               for (Object var25 : var10) {
                  appendPokemon(var0, var1, var2, var25, var4 / var22, var6, false, "");
               }
            }
         }
      }
   }

   private static void appendPokemon(
      StringBuilder var0, BannerTestRuntime.BannerDef var1, char var2, Object var3, double var4, double var6, boolean var8, String var9
   ) {
      String var10 = BannerTestRuntime.fullSpeciesId(var3);
      if (var10 != null) {
         var0.append("P|")
            .append(var1.index)
            .append('|')
            .append(var2)
            .append('|')
            .append(String.format(Locale.ROOT, "%.10f", var4))
            .append('|')
            .append(var10)
            .append('|')
            .append(var8 ? 1 : 0)
            .append('|')
            .append(var9 == null ? "" : var9.replace('|', ' '))
            .append('|')
            .append(String.format(Locale.ROOT, "%.10f", var6))
            .append('\n');
      }
   }

   private static String rateUpsCsv(BannerTestRuntime.BannerDef var0) {
      ArrayList var1 = new ArrayList();
      if (!com.cobbleserverutils.mode.GachaProfiles.usesPokemon()) return "";

      for (String var3 : var0.rateUpIds) {
         if (var3.contains(":")) {
            var1.add(var3);
         }
      }

      return String.join(",", var1);
   }

   private static List<?> list(Object var0) {
      return var0 instanceof List var1 ? var1 : Collections.emptyList();
   }

   private static double dget(Object var0, String var1) throws Exception {
      return ((Number)var0.getClass().getMethod(var1).invoke(var0)).doubleValue();
   }

   private static double clamp(double var0) {
      return Math.max(0.0, Math.min(100.0, var0));
   }
}
