package com.cobbleserverutils.banner;

import com.cobbleserverutils.client.BackgroundClient39;
import com.cobbleserverutils.client.MenuEffects;
import com.cobbleserverutils.compat.PokemonPreviewCompat;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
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
import java.util.function.Function;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

public final class BannerDirectHooks {
   private static final int NO_ACTION = -1;
   private static final int CONSUMED = -2;
   private static final int PER_PAGE = 8;
   private static volatile boolean poolOpen = false;
   private static volatile boolean upcomingOpen = false;
   private static volatile int upcomingPage = 0;
   private static volatile int poolPage = 0;
   private static volatile int poolBanner = 0;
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
   private static volatile boolean textureInit = false;
   private static volatile Method drawTexMethod = null;
   private static volatile int drawTexMode = 0;
   private static volatile Method idFactory = null;
   private static final Map<String, Object> textureIds = new HashMap<>();
   private static volatile Function<Object, Object> renderLayerFunction = null;
   private static volatile boolean itemRenderInit = false;
   private static volatile Method drawItemMethod = null;
   private static volatile int drawItemMode = 0;
   private static volatile Class<?> itemStackClass = null;
   private static volatile boolean loggedPoolRebuild = false;
   private static volatile boolean loggedPokemonPreviewFailure = false;
   private static volatile boolean loggedDirectTextureFailure = false;
   private static volatile boolean loggedDirectItemFailure = false;

   private BannerDirectHooks() {
   }

   public static void resetUi() {
      poolOpen = false;
      upcomingOpen = false;
      upcomingPage = 0;
      poolPage = 0;
   }

   public static boolean isPoolOpen() {
      return poolOpen || upcomingOpen;
   }

   public static boolean handleGlobalClick(double var0, double var2, int var4, int var5, int var6) {
      if (BannerEditorHooks.isOpen()) {
         return BannerEditorHooks.handleGlobalClick(var0, var2, var4, var5, var6);
      } else if (var4 != 0) {
         return false;
      } else {
         int var7 = var5 + 25 + 360;
         int var8 = var6 + 8;
         byte var9 = 110;
         byte var10 = 26;
         if (var0 >= var7 && var0 <= var7 + var9 && var2 >= var8 && var2 <= var8 + var10) {
            upcomingOpen = true;
            poolOpen = false;
            upcomingPage = 0;
            return true;
         } else if (!upcomingOpen) {
            return false;
         } else if (var2 >= var8 && var2 <= var8 + var10 && var0 >= var5 + 25 && var0 < var5 + 25 + 360) {
            upcomingOpen = false;
            return false;
         } else {
            int var11 = var5 + 12;
            int var12 = var5 + 508;
            int var13 = var6 + 42;
            int var14 = var6 + 380;
            if (var0 >= var12 - 28 && var0 <= var12 - 8 && var2 >= var13 + 8 && var2 <= var13 + 28) {
               upcomingOpen = false;
               return true;
            } else {
               int var15 = Math.max(1, (upcomingBanners.size() + 2) / 3);
               int var16 = var14 - 33;
               int var17 = var14 - 10;
               if (var2 >= var16 && var2 <= var17) {
                  if (var0 >= var11 + 112 && var0 <= var11 + 160) {
                     if (upcomingPage > 0) {
                        upcomingPage--;
                     }

                     return true;
                  }

                  if (var0 >= var12 - 160 && var0 <= var12 - 112) {
                     if (upcomingPage + 1 < var15) {
                        upcomingPage++;
                     }

                     return true;
                  }
               }

               return var0 >= var11 && var0 <= var12 && var2 >= var13 && var2 <= var14;
            }
         }
      }
   }

   public static void renderGlobal(net.minecraft.client.gui.GuiGraphics var0, int var1, int var2) {
      MenuEffects.upcoming(var0, var1, var2);
   }

   private static void renderUpcoming(GuiGraphics var0, int var1, int var2) {
      int var3 = var1 + 12;
      int var4 = var1 + 508;
      int var5 = var2 + 42;
      int var6 = var2 + 380;
      var0.fill(var3, var5, var4, var6, -15657440);
      var0.fill(var3, var5, var4, var5 + 2, -14040);
      var0.fill(var3, var6 - 2, var4, var6, -14040);
      var0.fill(var3, var5, var3 + 2, var6, -14040);
      var0.fill(var4 - 2, var5, var4, var6, -14040);
      drawPixelTextCentered(var0, "UPCOMING BANNERS", (var3 + var4) / 2, var5 + 12, -1);
      drawPixelTextCentered(var0, "AUTO ROTATION + SERVER SCHEDULES - LIVE", (var3 + var4) / 2, var5 + 26, -6445904);
      var0.fill(var4 - 28, var5 + 8, var4 - 8, var5 + 28, -14040);
      var0.fill(var4 - 27, var5 + 9, var4 - 9, var5 + 27, -14078148);
      drawPixelTextCentered(var0, "X", var4 - 18, var5 + 16, -1);
      if (upcomingBanners.isEmpty()) {
         drawPixelTextCentered(var0, "NO UPCOMING BANNERS FOUND", (var3 + var4) / 2, var5 + 155, -5393216);
         drawPixelTextCentered(var0, "AUTO ROTATION WILL PROJECT THE NEXT 9", (var3 + var4) / 2, var5 + 170, -14040);
      } else {
         int var7 = Math.max(1, (upcomingBanners.size() + 2) / 3);
         if (upcomingPage >= var7) {
            upcomingPage = var7 - 1;
         }

         int var8 = upcomingPage * 3;
         int var9 = Math.min(upcomingBanners.size(), var8 + 3);
         int var10 = var5 + 48;

         for (int var11 = var8; var11 < var9; var11++) {
            BannerDirectHooks.UpcomingBanner var12 = upcomingBanners.get(var11);
            drawUpcomingCard(var0, var12, var3 + 14, var10, var4 - var3 - 28, 76);
            var10 += 84;
         }

         int var13 = var6 - 33;
         int var14 = var6 - 10;
         drawNavButton(var0, var3 + 112, var13, var3 + 160, var14, upcomingPage > 0, "<");
         drawNavButton(var0, var4 - 160, var13, var4 - 112, var14, upcomingPage + 1 < var7, ">");
         drawPixelTextCentered(var0, "PAGE " + (upcomingPage + 1) + "/" + var7 + "  UPCOMING " + upcomingBanners.size(), (var3 + var4) / 2, var13 + 9, -1);
      }
   }

   private static void drawUpcomingCard(net.minecraft.client.gui.GuiGraphics var0, BannerDirectHooks.UpcomingBanner var1, int var2, int var3, int var4, int var5) {
      var0.fill(var2, var3, var2 + var4, var3 + var5, var1.accent);
      var0.fill(var2 + 2, var3 + 2, var2 + var4 - 2, var3 + var5 - 2, -14670286);
      drawBannerTexture(var0, var1.texture, var2 + 6, var3 + 6, 142, var5 - 12);
      int var6 = var2 + 158;
      drawPixelText(var0, truncate(var1.name, 32), var6, var3 + 8, -1);
      long var7 = var1.remaining();
      String var9 = var1.waiting && var7 <= 0L ? "WAITING FOR FREE SLOT" : "STARTS IN " + shortTimer(var7);
      drawPixelText(var0, var9, var6, var3 + 23, var1.waiting ? -18854 : var1.accent);
      drawPixelText(var0, "RUNS FOR " + shortTimer(var1.durationMs), var6, var3 + 37, -4669751);
      String var10 = prettyRateUps(var1.rateups);
      drawPixelText(var0, truncate(var10.isBlank() ? "NO RATE UP ANNOUNCED" : "RATE UP: " + var10, 47), var6, var3 + 52, var10.isBlank() ? -8024936 : -10406);
      UpcomingPortraitHooks.draw(var0, var1.rateups, var2, var3, var4, var5, var1.accent);
   }

   private static String prettyRateUps(String var0) {
      if (var0 != null && !var0.isBlank()) {
         ArrayList var1 = new ArrayList();

         for (String var5 : var0.split(",")) {
            String var6 = var5.trim();
            if (!var6.isBlank()) {
               var1.add(pretty(pathOnly(var6)));
            }
         }

         return String.join(" / ", var1);
      } else {
         return "";
      }
   }

   public static int handleClick(double var0, double var2, int var4, int var5, int var6, int var7, long var8, long var10, long var12) {
      if (var4 != 0) {
         return -1;
      } else {
         var7 = normalizeSelected(var7);
         if (poolOpen) {
            int var24 = var5 + 12;
            int var25 = var5 + 508;
            int var26 = var6 + 42;
            int var27 = var6 + 380;
            if (var0 >= var25 - 28 && var0 <= var25 - 8 && var2 >= var26 + 8 && var2 <= var26 + 28) {
               poolOpen = false;
               return -2;
            } else {
               int var28 = pageCount(entriesFor(poolBanner));
               int var29 = var27 - 33;
               int var30 = var27 - 10;
               if (var2 >= var29 && var2 <= var30) {
                  if (var0 >= var24 + 112 && var0 <= var24 + 160) {
                     if (poolPage > 0) {
                        poolPage--;
                     }

                     return -2;
                  }

                  if (var0 >= var25 - 160 && var0 <= var25 - 112) {
                     if (poolPage + 1 < var28) {
                        poolPage++;
                     }

                     return -2;
                  }
               }

               return -2;
            }
         } else {
            int var14 = var5 + 190;
            int var15 = var5 + 330;
            int var16 = var6 + 151;
            int var17 = var6 + 164;
            if (var0 >= var14 && var0 <= var15 && var2 >= var16 && var2 <= var17) {
               poolOpen = true;
               poolPage = 0;
               poolBanner = var7;
               return -2;
            } else {
               int var18 = var5 + 22;
               int var19 = var5 + 498;
               int var20 = var6 + 42;
               int var21 = var6 + 148;
               if (!(var2 < var20) && !(var2 > var21)) {
                  byte var22 = 28;
                  if (var0 >= var18 && var0 <= var18 + var22) {
                     return previousBanner(var7);
                  } else {
                     return var0 >= var19 - var22 && var0 <= var19 ? nextBanner(var7) : -1;
                  }
               } else {
                  return -1;
               }
            }
         }
      }
   }

   public static void render(GuiGraphics var0, int var1, int var2, int var3, long var4, long var6, long var8) {
      var3 = normalizeSelected(var3);
      BannerDirectHooks.ClientBanner var10 = clientBanners.getOrDefault(var3, clientBanners.get(0));
      if (poolOpen) {
         poolBanner = normalizeSelected(poolBanner);
         renderPool(var0, var1, var2, poolBanner);
      } else {
         int var11 = var1 + 22;
         int var12 = var1 + 498;
         int var13 = var2 + 42;
         int var14 = var2 + 148;
         int var15 = var11 + 2;
         int var16 = var12 - 2;
         int var17 = var13 + 2;
         int var18 = var14 - 2;
         int var19 = var10 == null ? -14040 : var10.accent;
         byte var20 = -1;
         var0.fill(var11, var13, var12, var14, var19);
         if (var10 != null) {
            drawBannerTexture(var0, var10.texture, var15, var17, var16 - var15, var18 - var17);
         }

         var0.fill(var15, var17, var16, var17 + 25, 1879048192);
         var0.fill(var15, var18 - 22, var16, var18, 1694498816);
         var0.fill(var15 + 48, var17 + 7, var16 - 48, var17 + 22, -804186593);
         drawArrowButton(var0, var11 + 8, var13 + 42, true, var19, var20);
         drawArrowButton(var0, var12 - 24, var13 + 42, false, var19, var20);
         drawFeaturedPortraits(var0, var3, var11, var13, var12, var14, var19);
         cobbleGacha$renderGuaranteeBadge(var0, var10, var11, var13);
         drawPixelTextCentered(var0, var10 == null ? "STANDARD BANNER" : var10.name, (var11 + var12) / 2, var13 + 12, var20);
         if (var10 != null && var10.permanent) {
            drawLabel(var0, var15 + 48, var18 - 18, 142, var19, "PERMANENT", -15658735);
         } else {
            long var21 = bannerRemaining(var10);
            drawLabel(var0, var15 + 48, var18 - 18, 142, var19, "LIMITED", -15658735);
            drawLabel(var0, var16 - 194, var18 - 18, 146, -13946816, var21 > 0L ? "ENDS " + shortTimer(var21) : "EXPIRED", var20);
         }

         int var26 = var1 + 190;
         int var22 = var1 + 330;
         int var23 = var2 + 151;
         int var24 = var2 + 164;
         var0.fill(var26, var23, var22, var24, var19);
         var0.fill(var26 + 1, var23 + 1, var22 - 1, var24 - 1, -14341320);
         drawPixelTextCentered(var0, "VIEW POKEMON + RATES", (var26 + var22) / 2, var23 + 4, -1);
      }
   }

   private static void renderPool(GuiGraphics var0, int var1, int var2, int var3) {
      List var4 = entriesFor(var3);
      int var5 = pageCount(var4);
      if (poolPage >= var5) {
         poolPage = Math.max(0, var5 - 1);
      }

      int var6 = var1 + 12;
      int var7 = var1 + 508;
      int var8 = var2 + 42;
      int var9 = var2 + 380;
      BannerDirectHooks.ClientBanner var10 = clientBanners.getOrDefault(var3, clientBanners.get(0));
      int var11 = var10 == null ? -14040 : var10.accent;
      var0.fill(var6, var8, var7, var9, -15657440);
      var0.fill(var6, var8, var7, var8 + 2, var11);
      var0.fill(var6, var9 - 2, var7, var9, var11);
      var0.fill(var6, var8, var6 + 2, var9, var11);
      var0.fill(var7 - 2, var8, var7, var9, var11);
      drawPixelTextCentered(var0, (var10 == null ? "STANDARD" : var10.name) + " POKEMON + RATES", (var6 + var7) / 2, var8 + 11, -1);
      drawPixelTextCentered(var0, "TIER RATE SHOWN - INDIVIDUAL POKEMON ODDS BELOW", (var6 + var7) / 2, var8 + 24, -6511694);
      String var12;
      if (var10 != null && var10.fiftyFifty) {
         var12 = var10.guaranteed ? "50/50 STATUS: NEXT LEGENDARY RATE-UP GUARANTEED" : "50/50 STATUS: FEATURED VS OFF-RATE";
      } else {
         var12 = var10 != null && var10.permanent ? "COMMON TIER IS ITEM ONLY - RARE+ POKEMON BELOW" : "SERVER CONFIGURED POOL - SERVER CALCULATED RATES";
      }

      drawPixelTextCentered(var0, var12, (var6 + var7) / 2, var8 + 33, var10 != null && var10.guaranteed ? -10406 : var11);
      if (!poolSyncReceived) {
         drawPixelTextCentered(var0, "SYNCING POKEMON POOLS FROM SERVER...", (var6 + var7) / 2, var8 + 155, -14040);
      }

      var0.fill(var7 - 28, var8 + 8, var7 - 8, var8 + 28, var11);
      var0.fill(var7 - 27, var8 + 9, var7 - 9, var8 + 27, -14078148);
      drawPixelTextCentered(var0, "X", var7 - 18, var8 + 16, -1);
      int var13 = poolPage * 8;
      int var14 = Math.min(var4.size(), var13 + 8);
      int var15 = var8 + 52;
      short var16 = 231;
      byte var17 = 58;
      byte var18 = 10;
      int var19 = var6 + 12;
      int var20 = var19 + var16 + var18;

      for (int var21 = var13; var21 < var14; var21++) {
         int var22 = var21 - var13;
         int var23 = var22 / 2;
         int var24 = var22 % 2;
         int var25 = var24 == 0 ? var19 : var20;
         int var26 = var15 + var23 * (var17 + 7);
         drawEntryCard(var0, (BannerDirectHooks.PoolEntry)var4.get(var21), var25, var26, var16, var17);
      }

      if (var4.isEmpty()) {
         drawPixelTextCentered(var0, "NO POOL DATA AVAILABLE", (var6 + var7) / 2, var8 + 150, -34953);
      }

      int var27 = var9 - 33;
      int var28 = var9 - 10;
      int var29 = var6 + 112;
      int var30 = var6 + 160;
      int var31 = var7 - 160;
      int var32 = var7 - 112;
      drawNavButton(var0, var29, var27, var30, var28, poolPage > 0, "<");
      drawNavButton(var0, var31, var27, var32, var28, poolPage + 1 < var5, ">");
      drawPixelTextCentered(var0, "PAGE " + (poolPage + 1) + "/" + var5 + "  ENTRIES " + var4.size(), (var6 + var7) / 2, var27 + 9, -1);
   }

   private static void drawEntryCard(GuiGraphics var0, BannerDirectHooks.PoolEntry var1, int var2, int var3, int var4, int var5) {
      int var6 = switch (var1.rank) {
         case 2 -> -11622401;
         case 3 -> -3908353;
         case 4 -> -18644;
         case 5 -> -43420;
         default -> -6445904;
      };
      var0.fill(var2, var3, var2 + var4, var3 + var5, -12959408);
      var0.fill(var2 + 1, var3 + 1, var2 + var4 - 1, var3 + var5 - 1, -14670286);
      var0.fill(var2 + 1, var3 + 1, var2 + 4, var3 + var5 - 1, var6);
      var0.fill(var2 + 8, var3 + 10, var2 + 38, var3 + 40, -15657699);
      var0.fill(var2 + 8, var3 + 40, var2 + 38, var3 + 41, var6);
      Object var7 = var1.getStack();
      if (var7 != null) {
         drawItem(var0, var7, var2 + 15, var3 + 17);
      }

      drawPixelText(var0, truncate(var1.name, 26), var2 + 45, var3 + 9, -1);
      drawPixelText(var0, var1.tier + " " + formatRate(var1.tierRate) + " TIER", var2 + 45, var3 + 23, var6);
      String var8 = var1.extra != null && !var1.extra.isEmpty() ? var1.extra : (var1.pokemon ? "POKEMON" : "ITEM");
      if (var1.pokemon) {
         var8 = var8 + " | " + formatRate(var1.rate);
      }

      int var9 = var1.featured ? -10406 : -6445904;
      drawPixelText(var0, truncate(var8, 31), var2 + 45, var3 + 38, var9);
      if (var1.featured) {
         var0.fill(var2 + var4 - 34, var3 + 5, var2 + var4 - 6, var3 + 14, -10406);
         var0.fill(var2 + var4 - 33, var3 + 6, var2 + var4 - 7, var3 + 13, -13424879);
         drawPixelTextCentered(var0, "UP", var2 + var4 - 20, var3 + 8, -5722);
      }
   }

   private static void drawFeaturedPortraits(GuiGraphics var0, int var1, int var2, int var3, int var4, int var5, int var6) {
      if (!upcomingOpen) {
         List var7 = entriesFor(var1);
         if (var7 != null && !var7.isEmpty()) {
            ArrayList var8 = new ArrayList();
            HashSet var9 = new HashSet();

            for (BannerDirectHooks.PoolEntry var11 : (Iterable<BannerDirectHooks.PoolEntry>)(Iterable<?>)(Iterable<BannerDirectHooks.PoolEntry>)(Iterable<?>)var7) {
               if (var11.featured && var11.pokemon && var11.itemId != null && var9.add(var11.itemId)) {
                  var8.add(var11);
                  if (var8.size() >= 3) {
                     break;
                  }
               }
            }

            if (!var8.isEmpty()) {
               byte var18 = 28;
               byte var19 = 5;
               int var12 = var8.size() * var18 + (var8.size() - 1) * var19;
               int var13 = (var2 + var4 - var12) / 2;
               int var14 = var3 + 36;
               drawPixelTextCentered(var0, "RATE UP", (var2 + var4) / 2, var3 + 27, -10406);

               for (int var15 = 0; var15 < var8.size(); var15++) {
                  int var16 = var13 + var15 * (var18 + var19);
                  var0.fill(var16, var14, var16 + var18, var14 + var18, var6);
                  var0.fill(var16 + 1, var14 + 1, var16 + var18 - 1, var14 + var18 - 1, -1341123556);
                  Object var17 = ((BannerDirectHooks.PoolEntry)var8.get(var15)).getStack();
                  if (var17 != null) {
                     drawItem(var0, var17, var16 + 6, var14 + 6);
                  }

                  var0.fill(var16 + 20, var14 + 2, var16 + 26, var14 + 8, -10406);
               }
            }
         }
      }
   }

   private static void drawNavButton(net.minecraft.client.gui.GuiGraphics var0, int var1, int var2, int var3, int var4, boolean var5, String var6) {
      MenuEffects.nav(var0, var1, var2, var3, var4, var5, var6);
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

   private static List<BannerDirectHooks.PoolEntry> entriesFor(int var0) {
      return cachedPools.getOrDefault(var0, Collections.emptyList());
   }

   private static int normalizeSelected(int var0) {
      return clientBanners.containsKey(var0) ? var0 : (visibleBannerOrder.isEmpty() ? 0 : visibleBannerOrder.get(0));
   }

   private static int nextBanner(int var0) {
      if (visibleBannerOrder.isEmpty()) {
         return 0;
      } else {
         int var1 = visibleBannerOrder.indexOf(var0);
         return visibleBannerOrder.get(var1 < 0 ? 0 : (var1 + 1) % visibleBannerOrder.size());
      }
   }

   private static int previousBanner(int var0) {
      if (visibleBannerOrder.isEmpty()) {
         return 0;
      } else {
         int var1 = visibleBannerOrder.indexOf(var0);
         if (var1 < 0) {
            var1 = 0;
         }

         return visibleBannerOrder.get((var1 - 1 + visibleBannerOrder.size()) % visibleBannerOrder.size());
      }
   }

   private static long bannerRemaining(BannerDirectHooks.ClientBanner var0) {
      return var0 != null && !var0.permanent ? Math.max(0L, var0.remainingMs - (System.currentTimeMillis() - bannerSyncAtMs)) : 0L;
   }

   private static List<?> filter(List<?> var0, int var1) {
      return BannerTestRuntime.filterPoolForBanner(var0, var1);
   }

   private static void addPokemonEntries(List<BannerDirectHooks.PoolEntry> var0, List<?> var1, double var2, String var4, int var5) {
      if (var1 != null && !var1.isEmpty() && !(var2 <= 0.0)) {
         double var6 = var2 / var1.size();

         for (Object var9 : var1) {
            String var10 = BannerTestRuntime.speciesId(var9);
            String var11 = pretty(var10 == null ? String.valueOf(var9) : var10);
            var0.add(BannerDirectHooks.PoolEntry.pokemon(var11, var6, var4, var5, var9));
         }
      }
   }

   private static void addRewardEntries(List<BannerDirectHooks.PoolEntry> var0, List<?> var1, double var2, String var4, int var5, String var6) {
      if (var1 != null && !var1.isEmpty() && !(var2 <= 0.0)) {
         double var7 = var2 / var1.size();

         for (Object var10 : var1) {
            try {
               String var11 = String.valueOf(var10.getClass().getMethod("getItem").invoke(var10));
               int var12 = ((Number)var10.getClass().getMethod("getMin").invoke(var10)).intValue();
               int var13 = ((Number)var10.getClass().getMethod("getMax").invoke(var10)).intValue();
               String var14 = var12 == var13 ? "X" + var12 : "X" + var12 + "-" + var13;
               var0.add(BannerDirectHooks.PoolEntry.item(pretty(pathOnly(var11)), var7, var4, var5, var11, var6 + " " + var14));
            } catch (Throwable var15) {
            }
         }
      }
   }

   private static void addStringItemEntries(List<BannerDirectHooks.PoolEntry> var0, List<?> var1, double var2, String var4, int var5, String var6) {
      if (var1 != null && !var1.isEmpty() && !(var2 <= 0.0)) {
         double var7 = var2 / var1.size();

         for (Object var10 : var1) {
            String var11 = String.valueOf(var10);
            var0.add(BannerDirectHooks.PoolEntry.item(pretty(pathOnly(var11)), var7, var4, var5, var11, var6));
         }
      }
   }

   private static void addItemObjects(List<BannerDirectHooks.PoolEntry> var0, List<?> var1, double var2, String var4, int var5, String var6) {
      if (var1 != null && !var1.isEmpty() && !(var2 <= 0.0)) {
         double var7 = var2 / var1.size();

         for (Object var10 : var1) {
            Object var11 = createStackFromItem(var10);
            String var12 = stackDisplayName(var11);
            if (var12 == null || var12.isBlank()) {
               var12 = "MEGA STONE";
            }

            var0.add(BannerDirectHooks.PoolEntry.directItem(var12.toUpperCase(Locale.ROOT), var7, var4, var5, var11, var6));
         }
      }
   }

   private static void ensureViewerPoolsReady(Class<?> var0, Object var1) {
      try {
         int var2 = 0;

         for (String var6 : new String[]{"getRare", "getEpic", "getUltra", "getLegendary"}) {
            if (var0.getMethod(var6).invoke(var1) instanceof List var7) {
               var2 += var7.size();
            }
         }

         if (var2 == 0) {
            var0.getMethod("rebuild").invoke(var1);
            if (!loggedPoolRebuild) {
               loggedPoolRebuild = true;
               System.out.println("[CobbleBanner] Rebuilt Cobblemon species pools client-side for Pool + Rates viewer");
            }
         }
      } catch (Throwable var9) {
         if (!loggedPoolRebuild) {
            loggedPoolRebuild = true;
            System.err.println("[CobbleBanner] Client pool rebuild failed: " + var9);
         }
      }
   }

   private static double dget(Object var0, String var1) throws Exception {
      return ((Number)var0.getClass().getMethod(var1).invoke(var0)).doubleValue();
   }

   private static List<?> lget(Object var0, String var1) throws Exception {
      return var0.getClass().getMethod(var1).invoke(var0) instanceof List var2 ? var2 : Collections.emptyList();
   }

   private static double clampPct(double var0) {
      return Math.max(0.0, Math.min(100.0, var0));
   }

   private static int pageCount(List<?> var0) {
      return Math.max(1, (var0.size() + 8 - 1) / 8);
   }

   private static String formatRate(double var0) {
      if (var0 >= 1.0) {
         return String.format(Locale.ROOT, "%.2f%%", var0);
      } else {
         return var0 >= 0.01 ? String.format(Locale.ROOT, "%.3f%%", var0) : String.format(Locale.ROOT, "%.4f%%", var0);
      }
   }

   private static String pathOnly(String var0) {
      int var1 = var0.indexOf(58);
      return var1 >= 0 ? var0.substring(var1 + 1) : var0;
   }

   private static String pretty(String var0) {
      return var0 == null ? "UNKNOWN" : var0.replace('_', ' ').replace('-', ' ').toUpperCase(Locale.ROOT);
   }

   private static String truncate(String var0, int var1) {
      if (var0 == null) {
         return "";
      } else {
         return var0.length() <= var1 ? var0 : var0.substring(0, Math.max(1, var1 - 1)) + ".";
      }
   }

   private static Object resolveItemStack(String var0) {
      try {
         Class var1 = Class.forName("com.cobbleserverutils.Util");
         Object var2 = var1.getField("INSTANCE").get(null);
         Object var3 = var1.getMethod("resolveItem", String.class).invoke(var2, var0);
         return createStackFromItem(var3);
      } catch (Throwable var4) {
         return null;
      }
   }

   private static Object createStackFromItem(Object var0) {
      if (var0 == null) {
         return null;
      } else {
         try {
            Class var1 = Class.forName("net.minecraft.world.item.ItemStack");

            for (Constructor var5 : var1.getConstructors()) {
               Class[] var6 = var5.getParameterTypes();
               if (var6.length == 2 && var6[1] == int.class && var6[0].isAssignableFrom(var0.getClass())) {
                  return var5.newInstance(var0, 1);
               }
            }

            for (Constructor var11 : var1.getDeclaredConstructors()) {
               Class[] var12 = var11.getParameterTypes();
               if (var12.length == 2 && var12[1] == int.class && var12[0].isAssignableFrom(var0.getClass())) {
                  var11.setAccessible(true);
                  return var11.newInstance(var0, 1);
               }
            }
         } catch (Throwable var7) {
         }

         return null;
      }
   }

   private static Object createPokemonStackFromId(String var0) {
      return PreviewCompatHooks.createPokemonStackFromId(var0);
   }

   private static String stackDisplayName(Object var0) {
      if (var0 == null) {
         return null;
      } else {
         try {
            Class var1 = Class.forName("net.minecraft.network.chat.Component");

            for (Method var5 : var0.getClass().getMethods()) {
               if (var5.getParameterCount() == 0 && var1.isAssignableFrom(var5.getReturnType())) {
                  Object var6 = var5.invoke(var0);
                  if (var6 != null) {
                     Method var7 = var6.getClass().getMethod("getString");
                     Object var8 = var7.invoke(var6);
                     if (var8 != null) {
                        return String.valueOf(var8);
                     }
                  }
               }
            }
         } catch (Throwable var9) {
         }

         return null;
      }
   }

   private static void drawItem(GuiGraphics var0, Object var1, int var2, int var3) {
      if (!PokemonPreviewCompat.draw(var0, var1, var2, var3) && var1 != null) {
         try {
            if (var1 instanceof ItemStack var4) {
               var0.renderItem(var4, var2, var3);
               return;
            }
         } catch (Throwable var6) {
            if (!loggedDirectItemFailure) {
               loggedDirectItemFailure = true;
               System.err.println("[CobbleBanner] Direct Pokemon/item preview draw failed; trying reflection fallback: " + var6);
            }
         }

         try {
            ensureItemRenderer();
            if (drawItemMethod == null) {
               return;
            }

            switch (drawItemMode) {
               case 3:
                  drawItemMethod.invoke(var0, var1, var2, var3);
                  break;
               case 4:
                  drawItemMethod.invoke(var0, var1, var2, var3, 0);
                  break;
               case 5:
                  drawItemMethod.invoke(var0, null, var1, var2, var3, 0);
            }
         } catch (Throwable var5) {
            if (!loggedDirectItemFailure) {
               loggedDirectItemFailure = true;
               System.err.println("[CobbleBanner] Pokemon/item preview renderer failed: " + var5);
            }
         }
      }
   }

   private static synchronized void ensureItemRenderer() throws Exception {
      if (!itemRenderInit) {
         itemRenderInit = true;
         itemStackClass = Class.forName("net.minecraft.world.item.ItemStack");

         for (Method var3 : GuiGraphics.class.getMethods()) {
            if (var3.getReturnType() == void.class) {
               Class[] var4 = var3.getParameterTypes();
               if (var4.length == 3 && var4[0] == itemStackClass && var4[1] == int.class && var4[2] == int.class) {
                  drawItemMethod = var3;
                  drawItemMode = 3;
                  break;
               }

               if (var4.length == 4 && var4[0] == itemStackClass && var4[1] == int.class && var4[2] == int.class && var4[3] == int.class) {
                  drawItemMethod = var3;
                  drawItemMode = 4;
                  break;
               }

               if (var4.length == 5 && var4[1] == itemStackClass && var4[2] == int.class && var4[3] == int.class && var4[4] == int.class) {
                  drawItemMethod = var3;
                  drawItemMode = 5;
                  break;
               }
            }
         }

         if (drawItemMethod != null) {
            drawItemMethod.setAccessible(true);
         }
      }
   }

   private static long limitedRemainingNow(long var0, long var2, long var4) {
      long var6 = BannerTestRuntime.decodeLimitedRemaining(var0);
      long var8 = Math.max(0L, var4 - var2);
      return Math.max(0L, var6 - var8);
   }

   private static String shortTimer(long var0) {
      long var2 = Math.max(0L, var0 / 1000L);
      long var4 = var2 / 86400L;
      var2 %= 86400L;
      long var6 = var2 / 3600L;
      var2 %= 3600L;
      long var8 = var2 / 60L;
      long var10 = var2 % 60L;
      return var4 > 0L ? var4 + "D " + String.format(Locale.ROOT, "%02d:%02d", var6, var8) : String.format(Locale.ROOT, "%02d:%02d:%02d", var6, var8, var10);
   }

   private static void drawLabel(net.minecraft.client.gui.GuiGraphics var0, int var1, int var2, int var3, int var4, String var5, int var6) {
      var0.fill(var1, var2, var1 + var3, var2 + 13, -1342177280);
      var0.fill(var1 + 1, var2 + 1, var1 + var3 - 1, var2 + 12, var4);
      drawPixelTextCentered(var0, var5, var1 + var3 / 2, var2 + 4, var6);
   }

   private static void drawArrowButton(net.minecraft.client.gui.GuiGraphics var0, int var1, int var2, boolean var3, int var4, int var5) {
      MenuEffects.arrow(var0, var1, var2, var3, var4, var5);
   }

   private static void drawBannerTexture(GuiGraphics var0, String var1, int var2, int var3, int var4, int var5) {
      if (!BackgroundClient39.legacy(var0, var1, var2, var3, var4, var5)) {
         if (var1 != null && !var1.isBlank() && var4 > 0 && var5 > 0) {
            try {
               String var6 = "cobbleserverutils";
               String var12 = var1;
               int var8 = var1.indexOf(58);
               if (var8 >= 0) {
                  var6 = var1.substring(0, var8);
                  var12 = var1.substring(var8 + 1);
               }

               ResourceLocation var9 = ResourceLocation.fromNamespaceAndPath(var6, var12);
               var0.blit(var9, var2, var3, 0.0F, 0.0F, var4, var5, var4, var5);
            } catch (Throwable var11) {
               if (!loggedDirectTextureFailure) {
                  loggedDirectTextureFailure = true;
                  System.err.println("[CobbleBanner] Direct banner texture draw failed; trying reflection fallback: " + var11);
               }

               try {
                  ensureTextureSupport();
                  if (drawTexMethod == null || idFactory == null) {
                     return;
                  }

                  Object var7 = textureIds.get(var1);
                  if (var7 == null) {
                     var7 = createId(var1);
                     if (var7 != null) {
                        textureIds.put(var1, var7);
                     }
                  }

                  if (var7 == null) {
                     return;
                  }

                  switch (drawTexMode) {
                     case 9:
                        drawTexMethod.invoke(var0, var7, var2, var3, 0.0F, 0.0F, var4, var5, var4, var5);
                        break;
                     case 10:
                        drawTexMethod.invoke(var0, renderLayerFunction, var7, var2, var3, 0.0F, 0.0F, var4, var5, var4, var5);
                        break;
                     case 11:
                        drawTexMethod.invoke(var0, var7, var2, var3, 0.0F, 0.0F, var4, var5, var4, var5, var4, var5);
                        break;
                     case 12:
                        drawTexMethod.invoke(var0, renderLayerFunction, var7, var2, var3, 0.0F, 0.0F, var4, var5, var4, var5, var4, var5);
                  }
               } catch (Throwable var10) {
                  if (!loggedDirectTextureFailure) {
                     loggedDirectTextureFailure = true;
                     System.err.println("[CobbleBanner] Banner texture renderer failed for " + var1 + ": " + var10);
                  }
               }
            }
         }
      }
   }

   private static synchronized void ensureTextureSupport() throws Exception {
      if (!textureInit) {
         textureInit = true;
         Class var0 = Class.forName("net.minecraft.resources.ResourceLocation");
         idFactory = Arrays.stream(var0.getDeclaredMethods())
            .filter(var1 -> Modifier.isStatic(var1.getModifiers()) && var1.getReturnType() == var0)
            .filter(var0x -> {
               Class[] var1 = var0x.getParameterTypes();
               return var1.length == 2 && var1[0] == String.class && var1[1] == String.class || var1.length == 1 && var1[0] == String.class;
            })
            .findFirst()
            .orElse(null);
         if (idFactory != null) {
            idFactory.setAccessible(true);
         }

         if (idFactory != null) {
            for (Method var4 : GuiGraphics.class.getMethods()) {
               Class[] var5 = var4.getParameterTypes();
               if (var4.getReturnType() == void.class) {
                  if (var5.length == 9 && var5[0] == var0 && var5[1] == int.class && var5[2] == int.class && var5[3] == float.class && var5[4] == float.class) {
                     drawTexMethod = var4;
                     drawTexMode = 9;
                     break;
                  }

                  if (var5.length == 10
                     && var5[0] == Function.class
                     && var5[1] == var0
                     && var5[2] == int.class
                     && var5[3] == int.class
                     && var5[4] == float.class
                     && var5[5] == float.class) {
                     drawTexMethod = var4;
                     drawTexMode = 10;
                     break;
                  }

                  if (var5.length == 11 && var5[0] == var0 && var5[1] == int.class && var5[2] == int.class && var5[3] == float.class && var5[4] == float.class) {
                     drawTexMethod = var4;
                     drawTexMode = 11;
                     break;
                  }

                  if (var5.length == 12
                     && var5[0] == Function.class
                     && var5[1] == var0
                     && var5[2] == int.class
                     && var5[3] == int.class
                     && var5[4] == float.class
                     && var5[5] == float.class) {
                     drawTexMethod = var4;
                     drawTexMode = 12;
                     break;
                  }
               }
            }

            if (drawTexMethod != null) {
               drawTexMethod.setAccessible(true);
            }

            if (drawTexMode == 10 || drawTexMode == 12) {
               Class var6 = Class.forName("net.minecraft.client.renderer.RenderType");
               Method var7 = Arrays.stream(var6.getDeclaredMethods())
                  .filter(var1 -> Modifier.isStatic(var1.getModifiers()) && var1.getReturnType() == var6)
                  .filter(var1 -> {
                     Class[] var2 = var1.getParameterTypes();
                     return var2.length == 1 && var2[0] == var0;
                  })
                  .findFirst()
                  .orElse(null);
               if (var7 != null) {
                  var7.setAccessible(true);
                  renderLayerFunction = var1 -> {
                     try {
                        return var7.invoke(null, var1);
                     } catch (Throwable var3) {
                        return null;
                     }
                  };
               }
            }
         }
      }
   }

   private static Object createId(String var0) throws Exception {
      String var1 = "cobbleserverutils";
      String var2 = var0;
      int var3 = var0.indexOf(58);
      if (var3 >= 0) {
         var1 = var0.substring(0, var3);
         var2 = var0.substring(var3 + 1);
      }

      Class[] var4 = idFactory.getParameterTypes();
      return var4.length == 2 ? idFactory.invoke(null, var1, var2) : idFactory.invoke(null, var1 + ":" + var2);
   }

   private static void drawArrow(net.minecraft.client.gui.GuiGraphics var0, int var1, int var2, boolean var3, int var4) {
      if (var3) {
         var0.fill(var1 + 4, var2, var1 + 5, var2 + 1, var4);
         var0.fill(var1 + 2, var2 + 1, var1 + 5, var2 + 2, var4);
         var0.fill(var1, var2 + 2, var1 + 5, var2 + 3, var4);
         var0.fill(var1 + 2, var2 + 3, var1 + 5, var2 + 4, var4);
         var0.fill(var1 + 4, var2 + 4, var1 + 5, var2 + 5, var4);
      } else {
         var0.fill(var1, var2, var1 + 1, var2 + 1, var4);
         var0.fill(var1, var2 + 1, var1 + 3, var2 + 2, var4);
         var0.fill(var1, var2 + 2, var1 + 5, var2 + 3, var4);
         var0.fill(var1, var2 + 3, var1 + 3, var2 + 4, var4);
         var0.fill(var1, var2 + 4, var1 + 1, var2 + 5, var4);
      }
   }

   private static void drawPixelTextCentered(net.minecraft.client.gui.GuiGraphics var0, String var1, int var2, int var3, int var4) {
      MenuEffects.directText(var0, var1, var2, var3, var4);
   }

   private static void drawPixelText(GuiGraphics var0, String var1, int var2, int var3, int var4) {
      String var5 = var1 == null ? "" : var1.toUpperCase(Locale.ROOT);

      for (int var6 = 0; var6 < var5.length(); var6++) {
         drawPixelChar(var0, var5.charAt(var6), var2 + var6 * 4, var3, var4);
      }
   }

   private static void drawPixelChar(GuiGraphics var0, char var1, int var2, int var3, int var4) {
      String[] var5 = pattern(var1);

      for (int var6 = 0; var6 < 5; var6++) {
         for (int var7 = 0; var7 < 3; var7++) {
            if (var5[var6].charAt(var7) == '1') {
               var0.fill(var2 + var7, var3 + var6, var2 + var7 + 1, var3 + var6 + 1, var4);
            }
         }
      }
   }

   private static String[] pattern(char var0) {
      return switch (var0) {
         case ' ' -> new String[]{"000", "000", "000", "000", "000"};
         default -> new String[]{"000", "000", "000", "000", "000"};
         case '%' -> new String[]{"101", "001", "010", "100", "101"};
         case '+' -> new String[]{"000", "010", "111", "010", "000"};
         case '-' -> new String[]{"000", "000", "111", "000", "000"};
         case '.' -> new String[]{"000", "000", "000", "000", "010"};
         case '/' -> new String[]{"001", "001", "010", "100", "100"};
         case '0' -> new String[]{"111", "101", "101", "101", "111"};
         case '1' -> new String[]{"010", "110", "010", "010", "111"};
         case '2' -> new String[]{"110", "001", "010", "100", "111"};
         case '3' -> new String[]{"110", "001", "010", "001", "110"};
         case '4' -> new String[]{"101", "101", "111", "001", "001"};
         case '5' -> new String[]{"111", "100", "110", "001", "110"};
         case '6' -> new String[]{"011", "100", "111", "101", "111"};
         case '7' -> new String[]{"111", "001", "010", "010", "010"};
         case '8' -> new String[]{"111", "101", "111", "101", "111"};
         case '9' -> new String[]{"111", "101", "111", "001", "110"};
         case ':' -> new String[]{"000", "010", "000", "010", "000"};
         case '<' -> new String[]{"001", "010", "100", "010", "001"};
         case '>' -> new String[]{"100", "010", "001", "010", "100"};
         case 'A' -> new String[]{"010", "101", "111", "101", "101"};
         case 'B' -> new String[]{"110", "101", "110", "101", "110"};
         case 'C' -> new String[]{"011", "100", "100", "100", "011"};
         case 'D' -> new String[]{"110", "101", "101", "101", "110"};
         case 'E' -> new String[]{"111", "100", "110", "100", "111"};
         case 'F' -> new String[]{"111", "100", "110", "100", "100"};
         case 'G' -> new String[]{"011", "100", "101", "101", "011"};
         case 'H' -> new String[]{"101", "101", "111", "101", "101"};
         case 'I' -> new String[]{"111", "010", "010", "010", "111"};
         case 'J' -> new String[]{"001", "001", "001", "101", "010"};
         case 'K' -> new String[]{"101", "101", "110", "101", "101"};
         case 'L' -> new String[]{"100", "100", "100", "100", "111"};
         case 'M' -> new String[]{"101", "111", "111", "101", "101"};
         case 'N' -> new String[]{"101", "111", "111", "111", "101"};
         case 'O' -> new String[]{"010", "101", "101", "101", "010"};
         case 'P' -> new String[]{"110", "101", "110", "100", "100"};
         case 'Q' -> new String[]{"010", "101", "101", "111", "011"};
         case 'R' -> new String[]{"110", "101", "110", "101", "101"};
         case 'S' -> new String[]{"011", "100", "010", "001", "110"};
         case 'T' -> new String[]{"111", "010", "010", "010", "010"};
         case 'U' -> new String[]{"101", "101", "101", "101", "111"};
         case 'V' -> new String[]{"101", "101", "101", "101", "010"};
         case 'W' -> new String[]{"101", "101", "111", "111", "101"};
         case 'X' -> new String[]{"101", "101", "010", "101", "101"};
         case 'Y' -> new String[]{"101", "101", "010", "010", "010"};
         case 'Z' -> new String[]{"111", "001", "010", "100", "111"};
      };
   }

   public static int normalizeSelectedForClient(int var0) {
      return normalizeSelected(var0);
   }

   private static void cobbleGacha$renderGuaranteeBadge(net.minecraft.client.gui.GuiGraphics var0, BannerDirectHooks.ClientBanner var1, int var2, int var3) {
      if (var1 != null && var1.fiftyFifty && var1.guaranteed) {
         drawLabel(var0, var2 + 110, var3 + 109, 48, -866499840, "GUARANTEED", -10902);
      }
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

      static BannerDirectHooks.PoolEntry directItem(String var0, double var1, String var3, int var4, Object var5, String var6) {
         return new BannerDirectHooks.PoolEntry(var0, var1, var1, var3, var4, false, null, null, var6, var5, false);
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
