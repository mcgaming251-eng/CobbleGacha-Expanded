package com.cobbleserverutils.banner;

import com.cobbleserverutils.client.BackgroundClient39;
import com.cobbleserverutils.compat.PokemonPreviewCompat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

public final class BannerDirectHooks {
   private static volatile boolean poolOpen = false;
   private static volatile boolean upcomingOpen = false;
   private static volatile int upcomingPage = 0;
   private static volatile int poolPage = 0;
   private static volatile Map<Integer, BannerDirectHooks.ClientBanner> clientBanners = Map.of(
      0,
      new BannerDirectHooks.ClientBanner(
         0, "standard", "STANDARD BANNER", "cobbleserverutils:textures/gui/banner_standard.png", true, 0L, -14040, false, false, 1.0
      )
   );
   private static volatile Map<Integer, List<BannerDirectHooks.PoolEntry>> cachedPools = Map.of(0, Collections.emptyList());
   private static volatile List<Integer> visibleBannerOrder = List.of(0);
   private static volatile List<BannerDirectHooks.UpcomingBanner> upcomingBanners = List.of();
   private static volatile long bannerSyncAtMs = System.currentTimeMillis();
   private static volatile boolean poolSyncReceived = false;
   private static volatile boolean loggedDrawFailure = false;

   private BannerDirectHooks() {
   }

   public static void resetUi() {
      poolOpen = false;
      upcomingOpen = false;
      upcomingPage = 0;
      poolPage = 0;
   }

   public static void acceptServerPoolData(String var0) {
      LinkedHashMap var1 = new LinkedHashMap();
      HashMap<Integer,List<BannerDirectHooks.PoolEntry>> var2 = new HashMap();
      ArrayList var3 = new ArrayList();
      ArrayList var4 = new ArrayList();
      if (var0 != null && !var0.isBlank()) {
         for (String var8 : var0.split("\n")) {
            if (var8 != null && !var8.isBlank()) {
               try {
                  if (var8.startsWith("B|")) {
                     String[] var29 = var8.split("\\|", 12);
                     if (var29.length >= 8) {
                        int var32 = Integer.parseInt(var29[1]);
                        String var35 = var29[2];
                        String var38 = var29[3];
                        String var41 = var29[4];
                        boolean var44 = "1".equals(var29[5]);
                        long var46 = Long.parseLong(var29[6]);
                        int var50 = (int)Long.parseLong(var29[7], 16);
                        boolean var53 = var29.length > 8 && "1".equals(var29[8]);
                        boolean var56 = var29.length > 9 && "1".equals(var29[9]);
                        double var57 = var29.length > 10 ? Double.parseDouble(var29[10]) : 1.5;
                        var1.put(var32, new BannerDirectHooks.ClientBanner(var32, var35, var38, var41, var44, var46, var50, var53, var56, var57));
                        var3.add(var32);
                        var2.put(var32, new ArrayList());
                     }
                  } else if (var8.startsWith("P|")) {
                     String[] var28 = var8.split("\\|", 8);
                     if (var28.length >= 5) {
                        int var31 = Integer.parseInt(var28[1]);
                        String var34 = var28[2];
                        byte var37;
                        String var40;
                        switch (var34) {
                           case "C":
                              var37 = 1;
                              var40 = "COMMON";
                              break;
                           case "R":
                              var37 = 2;
                              var40 = "RARE";
                              break;
                           case "E":
                              var37 = 3;
                              var40 = "EPIC";
                              break;
                           case "U":
                              var37 = 4;
                              var40 = "ULTRA";
                              break;
                           case "L":
                              var37 = 5;
                              var40 = "LEGENDARY";
                              break;
                           default:
                              continue;
                        }

                        double var43 = Double.parseDouble(var28[3]);
                        String var48 = var28[4].trim().toLowerCase(Locale.ROOT);
                        boolean var49 = var28.length > 5 && "1".equals(var28[5]);
                        String var52 = var28.length > 6 ? var28[6] : (var49 ? "RATE UP" : "POKEMON");
                        double var55 = var28.length > 7 ? Double.parseDouble(var28[7]) : var43;
                        var2.computeIfAbsent(var31, var0x -> new ArrayList<>())
                           .add(BannerDirectHooks.PoolEntry.pokemonId(pretty(pathOnly(var48)), var43, var55, var40, var37, var48, var52, var49));
                     }
                  } else if (var8.startsWith("I|")) {
                     String[] var27 = var8.split("\\|", 9);
                     if (var27.length >= 8) {
                        int var30 = Integer.parseInt(var27[1]);
                        String var33 = var27[2];
                        byte var36;
                        String var39;
                        switch (var33) {
                           case "C":
                              var36 = 1;
                              var39 = "COMMON";
                              break;
                           case "R":
                              var36 = 2;
                              var39 = "RARE";
                              break;
                           case "E":
                              var36 = 3;
                              var39 = "EPIC";
                              break;
                           case "U":
                              var36 = 4;
                              var39 = "ULTRA";
                              break;
                           case "L":
                              var36 = 5;
                              var39 = "LEGENDARY";
                              break;
                           default:
                              continue;
                        }

                        double var42 = Double.parseDouble(var27[3]);
                        String var47 = var27[4].trim().toLowerCase(Locale.ROOT);
                        int var17 = Integer.parseInt(var27[5]);
                        int var51 = Integer.parseInt(var27[6]);
                        double var54 = Double.parseDouble(var27[7]);
                        String var21 = var17 == var51 ? "ITEM X" + var17 : "ITEM X" + var17 + "-" + var51;
                        var2.computeIfAbsent(var30, var0x -> new ArrayList<>())
                           .add(BannerDirectHooks.PoolEntry.itemRate(pretty(pathOnly(var47)), var42, var54, var39, var36, var47, var21));
                     }
                  } else if (var8.startsWith("U|")) {
                     String[] var9 = var8.split("\\|", 10);
                     if (var9.length >= 9) {
                        int var10 = Integer.parseInt(var9[1]);
                        String var11 = var9[2];
                        String var12 = var9[3];
                        String var13 = var9[4];
                        long var14 = Long.parseLong(var9[5]);
                        long var16 = Long.parseLong(var9[6]);
                        int var18 = (int)Long.parseLong(var9[7], 16);
                        boolean var19 = "1".equals(var9[8]);
                        String var20 = var9.length > 9 ? var9[9] : "";
                        var4.add(new BannerDirectHooks.UpcomingBanner(var10, var11, var12, var13, var14, var16, var18, var19, var20));
                     }
                  }
               } catch (Throwable var22) {
               }
            }
         }
      }

      Comparator var23 = Comparator.<BannerDirectHooks.PoolEntry>comparingInt(var0x -> var0x.pokemon ? 0 : 1)
         .thenComparing(Comparator.<BannerDirectHooks.PoolEntry>comparingInt(var0x -> var0x.rank).reversed())
         .thenComparing(var0x -> !var0x.featured)
         .thenComparing(var0x -> var0x.name);
      HashMap var24 = new HashMap();

      for (Entry var26 : (Iterable<Entry>)(Iterable<?>)(Iterable<Entry>)(Iterable<?>)var2.entrySet()) {
         ((List)var26.getValue()).sort(var23);
         var24.put((Integer)var26.getKey(), Collections.unmodifiableList((List)var26.getValue()));
      }

      var4.sort(Comparator.comparingLong(var0x -> ((BannerDirectHooks.UpcomingBanner)var0x).startsInMs));
      clientBanners = Collections.unmodifiableMap(var1);
      cachedPools = Collections.unmodifiableMap(var24);
      visibleBannerOrder = Collections.unmodifiableList(var3);
      upcomingBanners = Collections.unmodifiableList(var4);
      bannerSyncAtMs = System.currentTimeMillis();
      poolSyncReceived = true;
      poolPage = 0;
      upcomingPage = 0;
      System.out.println("[CobbleBanner] Synced dynamic banners=" + var3 + " upcoming=" + var4.size() + " pools=" + var24.keySet());
   }

   private static int normalizeSelected(int var0) {
      return clientBanners.containsKey(var0) ? var0 : (visibleBannerOrder.isEmpty() ? 0 : visibleBannerOrder.get(0));
   }

   private static List<?> filter(List<?> var0, int var1) {
      return BannerTestRuntime.filterPoolForBanner(var0, var1);
   }

   private static String pathOnly(String var0) {
      int var1 = var0.indexOf(58);
      return var1 >= 0 ? var0.substring(var1 + 1) : var0;
   }

   private static String pretty(String var0) {
      return var0 == null ? "UNKNOWN" : var0.replace('_', ' ').replace('-', ' ').toUpperCase(Locale.ROOT);
   }

   /** The stack for a saved item id, or null when no installed mod has it. Also called by name from the editor. */
   public static Object resolveItemStack(String id) {
      if (BannerItemStacks.encoded(id)) return com.cobbleserverutils.client.BannerItemEditor.resolveCustom(id);
      try {
         var item = com.cobbleserverutils.Util.INSTANCE.resolveItem(id);
         return item == null ? null : new ItemStack(item);
      } catch (RuntimeException unreadable) {
         return null;
      }
   }

   private static Object createPokemonStackFromId(String id) {
      return PreviewCompatHooks.createPokemonStackFromId(id);
   }

   private static void drawItem(GuiGraphics g, Object stack, int x, int y) {
      try {
         if (!PokemonPreviewCompat.draw(g, stack, x, y) && stack instanceof ItemStack item) g.renderItem(item, x, y);
      } catch (RuntimeException failure) {
         drawFailed("a reward", failure);
      }
   }

   private static void drawBannerTexture(GuiGraphics g, String texture, int x, int y, int width, int height) {
      if (BackgroundClient39.legacy(g, texture, x, y, width, height) || texture == null || texture.isBlank() || width <= 0 || height <= 0) return;
      try {
         var id = texture.indexOf(':') < 0 ? ResourceLocation.fromNamespaceAndPath("cobbleserverutils", texture) : ResourceLocation.parse(texture);
         g.blit(id, x, y, 0, 0, width, height, width, height);
      } catch (RuntimeException failure) {
         drawFailed(texture, failure);
      }
   }

   private static void drawFailed(String what, RuntimeException failure) {
      if (loggedDrawFailure) return;
      loggedDrawFailure = true;
      System.err.println("[CobbleGacha] Could not draw " + what + ": " + failure);
   }

   public static int normalizeSelectedForClient(int var0) {
      return normalizeSelected(var0);
   }

   private static final class ClientBanner {
      final int index;
      final String id;
      final String name;
      final String texture;
      final boolean permanent;
      final long remainingMs;
      final int accent;
      final boolean fiftyFifty;
      final boolean guaranteed;
      final double multiplier;

      ClientBanner(int var1, String var2, String var3, String var4, boolean var5, long var6, int var8, boolean var9, boolean var10, double var11) {
         this.index = var1;
         this.id = var2;
         this.name = var3;
         this.texture = var4;
         this.permanent = var5;
         this.remainingMs = var6;
         this.accent = var8;
         this.fiftyFifty = var9;
         this.guaranteed = var10;
         this.multiplier = var11;
      }
   }

   private static final class PoolEntry {
      final String name;
      final double rate;
      final double tierRate;
      final String tier;
      final int rank;
      final boolean pokemon;
      final Object source;
      final String itemId;
      final String extra;
      final boolean featured;
      volatile Object stack;

      private PoolEntry(
         String var1, double var2, double var4, String var6, int var7, boolean var8, Object var9, String var10, String var11, Object var12, boolean var13
      ) {
         this.name = var1;
         this.rate = var2;
         this.tierRate = var4;
         this.tier = var6;
         this.rank = var7;
         this.pokemon = var8;
         this.source = var9;
         this.itemId = var10;
         this.extra = var11;
         this.stack = var12;
         this.featured = var13;
      }

      static BannerDirectHooks.PoolEntry pokemon(String var0, double var1, String var3, int var4, Object var5) {
         return new BannerDirectHooks.PoolEntry(var0, var1, var1, var3, var4, true, var5, null, "POKEMON", null, false);
      }

      static BannerDirectHooks.PoolEntry pokemonId(String var0, double var1, double var3, String var5, int var6, String var7, String var8, boolean var9) {
         return new BannerDirectHooks.PoolEntry(var0, var1, var3, var5, var6, true, null, var7, var8, null, var9);
      }

      static BannerDirectHooks.PoolEntry item(String var0, double var1, String var3, int var4, String var5, String var6) {
         return new BannerDirectHooks.PoolEntry(var0, var1, var1, var3, var4, false, null, var5, var6, null, false);
      }

      static BannerDirectHooks.PoolEntry itemRate(String var0, double var1, double var3, String var5, int var6, String var7, String var8) {
         return new BannerDirectHooks.PoolEntry(var0, var1, var3, var5, var6, false, null, var7, var8, null, false);
      }

      Object getStack() {
         Object var1 = this.stack;
         if (var1 != null) {
            return var1;
         } else {
            var1 = this.pokemon ? BannerDirectHooks.createPokemonStackFromId(this.itemId) : BannerDirectHooks.resolveItemStack(this.itemId);
            this.stack = var1;
            return var1;
         }
      }
   }

   private static final class UpcomingBanner {
      final int index;
      final String id;
      final String name;
      final String texture;
      final long startsInMs;
      final long durationMs;
      final int accent;
      final boolean waiting;
      final String rateups;

      UpcomingBanner(int var1, String var2, String var3, String var4, long var5, long var7, int var9, boolean var10, String var11) {
         this.index = var1;
         this.id = var2;
         this.name = var3;
         this.texture = var4;
         this.startsInMs = var5;
         this.durationMs = var7;
         this.accent = var9;
         this.waiting = var10;
         this.rateups = var11;
      }

      long remaining() {
         return Math.max(0L, this.startsInMs - (System.currentTimeMillis() - BannerDirectHooks.bannerSyncAtMs));
      }
   }
}
